package simu.ui;

import java.util.ArrayList;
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
 * victim for a moment (a few per update, so a mass cull doesn't bury the arena).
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
    private static final double FIGHT_SECONDS = 0.4;
    private static final int MAX_FIGHT_LINES = 20;
    private static final int FIGHTS_PER_UPDATE = 5;
    private static final double EXPLOSION_SIZE = 40;
    private static final double EXPLOSION_DURATION = 700;

    private final Map<Integer, Dot> dots = new HashMap<>();
    private final List<Fight> fights = new ArrayList<>();
    private final Map<ReplicatorLook.Shape, double[]> cornerCache = new HashMap<>();
    private final Random random = new Random();
    private final Canvas canvas = new Canvas();
    private final GraphicsContext gc = canvas.getGraphicsContext2D();
    private final Label sampleNote = new Label();
    private final AnimationTimer animationTimer;
    private final Image explosionImage;
    private boolean explosionsEnabled = false;
    private boolean moving = true;
    private long lastFrameNanos = 0;
    private int fightsThisUpdate = 0;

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

    public void setExplosionsEnabled(boolean enabled) {
        this.explosionsEnabled = enabled;
    }

    /** Freezes or resumes drifting; fades and fight lines still finish. */
    public void setMoving(boolean moving) {
        this.moving = moving;
    }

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
        sampleNote.setVisible(false);
        render();
    }

    @Override
    public void onEvent(SimulationEvent event) {
        if (event.type() != SimulationEvent.Type.KILL || fights.size() >= MAX_FIGHT_LINES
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
        double[] sizes = ReplicatorLook.sizeFractions(replicators.stream().mapToDouble(ReplicatorInfo::strength).toArray());
        Set<Integer> present = new HashSet<>();
        for (int i = 0; i < replicators.size(); i++) {
            ReplicatorInfo info = replicators.get(i);
            present.add(info.id());
            Dot dot = dots.computeIfAbsent(info.id(), id -> spawn(info));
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

    private Dot spawn(ReplicatorInfo info) {
        double width = Math.max(getWidth(), 200);
        double height = Math.max(getHeight(), 200);
        double angle = random.nextDouble() * Math.PI * 2;
        double speed = 40 + random.nextDouble() * 70;
        ReplicatorLook.Shape look = ReplicatorLook.shapeFor(info.speciesId());
        double[] corners = cornerCache.computeIfAbsent(look, l -> ReplicatorLook.corners(l, BASE_RADIUS * 1.2));
        Color color = UiHelpers.speciesColor(info.speciesId());

        return new Dot(info.id(), info.speciesId(), look, corners, color,
            BASE_RADIUS + random.nextDouble() * (width - 2 * BASE_RADIUS),
            BASE_RADIUS + random.nextDouble() * (height - 2 * BASE_RADIUS), Math.cos(angle) * speed, Math.sin(angle) * speed);
    }

    private void startDying(Dot dot) {
        dot.dying = true;
        if (explosionsEnabled && explosionImage != null && !explosionImage.isError()) {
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
                dot.x += dot.vx * dt;
                dot.y += dot.vy * dt;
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
    }

    private void render() {
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

        gc.setLineWidth(1.5);
        for (Fight fight : fights) {
            gc.setGlobalAlpha(0.8 * (1 - fight.age / FIGHT_SECONDS));
            gc.setStroke(fight.winner.color);
            gc.strokeLine(fight.winner.x, fight.winner.y, fight.loser.x, fight.loser.y);
        }

        gc.setLineWidth(0.8);
        for (Dot dot : dots.values()) {
            double ease = dot.presence * dot.presence * (3 - 2 * dot.presence);
            double scale = (MIN_SIZE + SIZE_RANGE * dot.sizeFraction) * (0.3 + 0.7 * ease);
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
        gc.setGlobalAlpha(1);
    }

    private static final class Dot {
        private final int id;
        private final ReplicatorLook.Shape look;
        private final double[] corners;
        private final Color color;
        private final Color stroke;
        private double x;
        private double y;
        // Pixels per second, so speed doesn't depend on the monitor's refresh rate.
        private double vx;
        private double vy;
        // 0 to 1 while growing in; 1 down to 0 while a dying dot fades out.
        private double presence = 0;
        private double sizeFraction = 0.5;
        private boolean dying = false;

        Dot(int id, int speciesId, ReplicatorLook.Shape look, double[] corners, Color color,
                double x, double y, double vx, double vy) {
            this.id = id;
            this.look = look;
            this.corners = corners;
            this.color = color;
            this.stroke = color.darker();
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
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
