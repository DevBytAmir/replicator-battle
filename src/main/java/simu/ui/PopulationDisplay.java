package simu.ui;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import simu.model.ReplicatorInfo;
import simu.model.SimulationEvent;

/**
 * The Arena: one shape per living replicator. A species has its own shape and color, and a replicator's
 * size shows its strength relative to the rest. Dots drift around and bounce off the walls; newcomers grow
 * in, the dead shrink away (with an optional explosion), and a fight draws a line from the killer to its
 * victim for a moment, with rings around the pair (a few per update, so a mass cull doesn't bury the arena); a
 * culled replicator flashes a ring. Each of these can be switched off (see {@link ArenaEffect}). A newborn appears beside its parent with a line between them, and a replicator that
 * mutates changes to its new species' shape and color with a pulse.
 *
 * Everything is painted on a single canvas. Giving each replicator its own scene-graph node made every birth
 * and death trigger a CSS pass over the whole stylesheet, which stalled the UI once populations reached the
 * hundreds. Animation runs on elapsed time, so speed doesn't depend on the monitor's refresh rate.
 */
public class PopulationDisplay extends Pane implements SimulationListener {

    private static final double BASE_RADIUS = 6;
    private static final double MIN_SIZE = 0.55;
    private static final double SIZE_RANGE = 1.0;
    private static final double FADE_SECONDS = 0.35;
    private static final double FIGHT_SECONDS = 0.8;
    private static final double FLASH_SECONDS = 0.5;
    private static final double BIRTH_SECONDS = 0.8;
    private static final double MUTATION_SECONDS = 0.7;
    private static final int MAX_LINKS = 12;
    private static final int LINKS_PER_UPDATE = 4;
    private static final double BIRTH_DISTANCE = 22;
    // Newborns shoot out from the parent at up to this many times normal speed, easing off over a second.
    private static final double BIRTH_BOOST = 2.5;
    private static final double WANDER = 1.6;
    private static final Color WINNER_RING = Color.LIMEGREEN;
    private static final Color LOSER_RING = Color.TOMATO;
    private static final int MAX_FIGHT_LINES = 20;
    private static final int FIGHTS_PER_UPDATE = 5;
    private static final double EXPLOSION_SIZE = 40;
    private static final double EXPLOSION_DURATION = 700;

    private final Map<Integer, Dot> dots = new HashMap<>();
    private final List<Fight> fights = new ArrayList<>();
    private final List<Link> links = new ArrayList<>();
    private final Map<ReplicatorLook.Shape, double[]> cornerCache = new HashMap<>();
    private final Random random = new Random();
    private final Canvas canvas = new Canvas();
    private final GraphicsContext gc = canvas.getGraphicsContext2D();
    private final Label sampleNote = new Label();
    private final AnimationTimer animationTimer;
    private final Image explosionImage;
    private final EnumSet<ArenaEffect> effects = ArenaEffect.defaults();
    private boolean moving = true;
    private long lastFrameNanos = 0;
    private int fightsThisUpdate = 0;
    private int linksThisUpdate = 0;

    /**
     * Creates the Arena with the default effects on.
     */
    public PopulationDisplay() {
        setMinSize(200, 200);
        setPrefSize(600, 400);
        getStyleClass().add("arena-canvas");

        canvas.setMouseTransparent(true);
        sampleNote.getStyleClass().add("field-label");
        sampleNote.setMouseTransparent(true);
        sampleNote.setLayoutX(8);
        sampleNote.setLayoutY(6);
        sampleNote.setVisible(false);
        getChildren().addAll(canvas, sampleNote);

        var resource = getClass().getResource("/simu/ui/explosion.gif");
        if (resource != null) {
            explosionImage = new Image(resource.toExternalForm(), false);
        } else {
            explosionImage = null;
            System.err.println("Warning: explosion.gif not found in /simu/ui/");
        }

        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                double dt = lastFrameNanos == 0 ? 0 : Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0);
                lastFrameNanos = now;
                animate(dt);
                render();
            }
        };
        animationTimer.start();
    }

    @Override
    protected void layoutChildren() {
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());
        super.layoutChildren();
    }

    /**
     * Turns an effect on or off.
     *
     * @param effect the effect
     * @param enabled whether it is on
     */
    public void setEffect(ArenaEffect effect, boolean enabled) {
        if (enabled) {
            effects.add(effect);
        } else {
            effects.remove(effect);
        }
    }

    /**
     * Returns whether an effect is currently shown.
     *
     * @param effect the effect
     * @return true if it is on
     */
    public boolean isEffect(ArenaEffect effect) {
        return effects.contains(effect);
    }

    /**
     * Freezes or resumes drifting; fades and fight lines still finish.
     *
     * @param moving whether the replicators should move
     */
    public void setMoving(boolean moving) {
        this.moving = moving;
    }

    /**
     * Stops the animation timer. Call when the application closes.
     */
    public void stopAnimation() {
        animationTimer.stop();
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
    }

    @Override
    public void onReset() {
        dots.clear();
        fights.clear();
        links.clear();
        sampleNote.setVisible(false);
        render();
    }

    @Override
    public void onEvent(SimulationEvent event) {
        if (event.type() == SimulationEvent.Type.CULL || event.type() == SimulationEvent.Type.WIPE) {
            Dot culled = dots.get(event.replicatorId());
            if (culled != null && effects.contains(ArenaEffect.CULLS)) {
                culled.flash = FLASH_SECONDS;
            }
            return;
        }
        if (event.type() != SimulationEvent.Type.KILL || !effects.contains(ArenaEffect.FIGHTS)
            || fights.size() >= MAX_FIGHT_LINES
            || fightsThisUpdate >= FIGHTS_PER_UPDATE) {
            return;
        }
        Dot winner = dots.get(event.replicatorId());
        Dot loser = dots.get(event.otherReplicatorId());
        if (winner == null || loser == null) {
            return;
        }
        fights.add(new Fight(winner, loser));
        fightsThisUpdate++;
    }

    @Override
    public void onReplicators(List<ReplicatorInfo> replicators, int total) {
        fightsThisUpdate = 0;
        linksThisUpdate = 0;
        double[] sizes = ReplicatorLook.sizeFractions(replicators.stream().mapToDouble(ReplicatorInfo::strength).toArray());
        Set<Integer> present = new HashSet<>();
        for (int i = 0; i < replicators.size(); i++) {
            ReplicatorInfo info = replicators.get(i);
            present.add(info.id());
            Dot dot = dots.get(info.id());
            if (dot == null) {
                dot = spawn(info);
                dots.put(info.id(), dot);
            } else if (dot.speciesId != info.speciesId()) {
                dot.changeSpecies(info.speciesId(), cornerCache, effects.contains(ArenaEffect.MUTATIONS));
            }
            dot.sizeFraction = sizes[i];
        }
        for (Dot dot : dots.values()) {
            if (!dot.dying && !present.contains(dot.id)) {
                startDying(dot);
            }
        }
        sampleNote.setVisible(total > replicators.size());
        sampleNote.setText(String.format(Locale.ROOT, "Showing %d of %d replicators", replicators.size(), total));
    }

    // A newborn appears beside its parent when the parent is on screen, with a line linking the two for a moment.
    private Dot spawn(ReplicatorInfo info) {
        double width = Math.max(getWidth(), 200);
        double height = Math.max(getHeight(), 200);
        double angle = random.nextDouble() * Math.PI * 2;
        double speed = 40 + random.nextDouble() * 70;
        boolean birthEffect = effects.contains(ArenaEffect.BIRTHS);
        Dot parent = birthEffect ? dots.get(info.parentId()) : null;
        double x = BASE_RADIUS + random.nextDouble() * (width - 2 * BASE_RADIUS);
        double y = BASE_RADIUS + random.nextDouble() * (height - 2 * BASE_RADIUS);
        if (parent != null) {
            x = Math.max(BASE_RADIUS, Math.min(width - BASE_RADIUS, parent.x + Math.cos(angle) * BIRTH_DISTANCE));
            y = Math.max(BASE_RADIUS, Math.min(height - BASE_RADIUS, parent.y + Math.sin(angle) * BIRTH_DISTANCE));
        }

        Dot dot = new Dot(info.id(), info.speciesId(), x, y, Math.cos(angle) * speed, Math.sin(angle) * speed, cornerCache);
        if (birthEffect) {
            dot.born = BIRTH_SECONDS;
        }
        if (parent != null && links.size() < MAX_LINKS && linksThisUpdate < LINKS_PER_UPDATE) {
            links.add(new Link(parent, dot));
            linksThisUpdate++;
        }
        return dot;
    }

    private void startDying(Dot dot) {
        dot.dying = true;
        if (effects.contains(ArenaEffect.EXPLOSIONS) && explosionImage != null && !explosionImage.isError()) {
            explode(dot.x, dot.y);
        }
    }

    private void explode(double x, double y) {
        ImageView explosion = new ImageView(explosionImage);
        explosion.setFitWidth(EXPLOSION_SIZE);
        explosion.setFitHeight(EXPLOSION_SIZE);
        explosion.setPreserveRatio(true);
        explosion.setMouseTransparent(true);
        explosion.setX(x - EXPLOSION_SIZE / 2);
        explosion.setY(y - EXPLOSION_SIZE / 2);
        getChildren().add(explosion);

        PauseTransition removal = new PauseTransition(Duration.millis(EXPLOSION_DURATION));
        removal.setOnFinished(e -> getChildren().remove((Node) explosion));
        removal.play();
    }

    private void animate(double dt) {
        double width = getWidth();
        double height = getHeight();
        boolean room = width > 2 * BASE_RADIUS && height > 2 * BASE_RADIUS;

        dots.values().removeIf(dot -> {
            if (dot.dying) {
                dot.presence -= dt / FADE_SECONDS;
                if (dot.presence <= 0) {
                    return true;
                }
            } else if (dot.presence < 1) {
                dot.presence = Math.min(1, dot.presence + dt / FADE_SECONDS);
            }
            if (moving && room) {
                double turn = (random.nextDouble() - 0.5) * 2 * WANDER * dt;
                double cos = Math.cos(turn);
                double sin = Math.sin(turn);
                double vx = dot.vx * cos - dot.vy * sin;
                dot.vy = dot.vx * sin + dot.vy * cos;
                dot.vx = vx;
                double boost = 1 + BIRTH_BOOST * Math.min(1, dot.born / BIRTH_SECONDS);
                dot.x += dot.vx * boost * dt;
                dot.y += dot.vy * boost * dt;
                if (dot.x <= BASE_RADIUS || dot.x >= width - BASE_RADIUS) {
                    dot.vx *= -1;
                }
                if (dot.y <= BASE_RADIUS || dot.y >= height - BASE_RADIUS) {
                    dot.vy *= -1;
                }
                dot.x = Math.max(BASE_RADIUS, Math.min(width - BASE_RADIUS, dot.x));
                dot.y = Math.max(BASE_RADIUS, Math.min(height - BASE_RADIUS, dot.y));
            }
            return false;
        });
        fights.removeIf(fight -> (fight.age += dt) >= FIGHT_SECONDS);
        links.removeIf(link -> (link.age += dt) >= BIRTH_SECONDS);
        for (Dot dot : dots.values()) {
            dot.flash = Math.max(0, dot.flash - dt);
            dot.born = Math.max(0, dot.born - dt);
            dot.mutated = Math.max(0, dot.mutated - dt);
        }
    }

    private void render() {
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

        for (Fight fight : fights) {
            double fade = 1 - fight.age / FIGHT_SECONDS;
            gc.setGlobalAlpha(fade);
            gc.setLineWidth(2.5);
            gc.setStroke(fight.winner.color);
            gc.strokeLine(fight.winner.x, fight.winner.y, fight.loser.x, fight.loser.y);
            gc.setLineWidth(2);
            ring(fight.winner, WINNER_RING, 11);
            ring(fight.loser, LOSER_RING, 11);
        }

        gc.setLineWidth(1.5);
        for (Link link : links) {
            gc.setGlobalAlpha(0.9 * (1 - link.age / BIRTH_SECONDS));
            gc.setStroke(link.child.color);
            gc.strokeLine(link.parent.x, link.parent.y, link.child.x, link.child.y);
        }

        gc.setLineWidth(0.8);
        for (Dot dot : dots.values()) {
            double ease = dot.presence * dot.presence * (3 - 2 * dot.presence);
            double pulse = dot.mutated > 0 ? 1 + 0.5 * Math.sin(Math.PI * (1 - dot.mutated / MUTATION_SECONDS)) : 1;
            double scale = (MIN_SIZE + SIZE_RANGE * dot.sizeFraction) * (0.3 + 0.7 * ease) * pulse;
            gc.setGlobalAlpha(ease);
            gc.setFill(dot.color);
            gc.setStroke(dot.stroke);
            if (dot.look.sides() == 0) {
                double r = BASE_RADIUS * scale;
                gc.fillOval(dot.x - r, dot.y - r, 2 * r, 2 * r);
                gc.strokeOval(dot.x - r, dot.y - r, 2 * r, 2 * r);
            } else {
                int n = dot.look.sides();
                double[] xs = new double[n];
                double[] ys = new double[n];
                for (int i = 0; i < n; i++) {
                    xs[i] = dot.x + dot.corners[2 * i] * scale;
                    ys[i] = dot.y + dot.corners[2 * i + 1] * scale;
                }
                gc.fillPolygon(xs, ys, n);
                gc.strokePolygon(xs, ys, n);
            }
        }
        gc.setLineWidth(2);
        for (Dot dot : dots.values()) {
            if (dot.born > 0) {
                double progress = 1 - dot.born / BIRTH_SECONDS;
                gc.setGlobalAlpha(1 - progress);
                ring(dot, dot.color, 4 + 12 * progress);
            }
            if (dot.mutated > 0) {
                double progress = 1 - dot.mutated / MUTATION_SECONDS;
                gc.setGlobalAlpha(1 - progress);
                gc.setLineWidth(3);
                ring(dot, dot.color, 8 + 18 * progress);
                ring(dot, Color.WHITE, 5 + 10 * progress);
                gc.setLineWidth(2);
            }
            if (dot.flash > 0) {
                double progress = 1 - dot.flash / FLASH_SECONDS;
                gc.setGlobalAlpha(1 - progress);
                ring(dot, LOSER_RING, 6 + 14 * progress);
            }
        }
        gc.setGlobalAlpha(1);
    }

    private void ring(Dot dot, Color color, double radius) {
        gc.setStroke(color);
        gc.strokeOval(dot.x - radius, dot.y - radius, 2 * radius, 2 * radius);
    }

    private static final class Dot {
        private final int id;
        private int speciesId;
        private ReplicatorLook.Shape look;
        private double[] corners;
        private Color color;
        private Color stroke;
        private double x;
        private double y;
        // Pixels per second, so speed doesn't depend on the monitor's refresh rate.
        private double vx;
        private double vy;
        // 0 to 1 while growing in; 1 down to 0 while a dying dot fades out.
        private double presence = 0;
        private double sizeFraction = 0.5;
        private boolean dying = false;
        // Seconds left of each effect: the ring that marks a cull, a birth, and a mutation.
        private double flash = 0;
        private double born = 0;
        private double mutated = 0;

        Dot(int id, int speciesId, double x, double y, double vx, double vy, Map<ReplicatorLook.Shape, double[]> cache) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            apply(speciesId, cache);
        }

        // A mutation makes a new species, so the dot takes on its shape and color and pulses.
        void changeSpecies(int newSpeciesId, Map<ReplicatorLook.Shape, double[]> cache, boolean pulse) {
            apply(newSpeciesId, cache);
            if (pulse) {
                mutated = MUTATION_SECONDS;
            }
        }

        private void apply(int newSpeciesId, Map<ReplicatorLook.Shape, double[]> cache) {
            speciesId = newSpeciesId;
            look = ReplicatorLook.shapeFor(newSpeciesId);
            corners = cache.computeIfAbsent(look, l -> ReplicatorLook.corners(l, BASE_RADIUS * 1.2));
            color = UiHelpers.speciesColor(newSpeciesId);
            stroke = color.darker();
        }
    }

    private static final class Link {
        private final Dot parent;
        private final Dot child;
        private double age = 0;

        Link(Dot parent, Dot child) {
            this.parent = parent;
            this.child = child;
        }
    }

    private static final class Fight {
        private final Dot winner;
        private final Dot loser;
        private double age = 0;

        Fight(Dot winner, Dot loser) {
            this.winner = winner;
            this.loser = loser;
        }
    }
}
