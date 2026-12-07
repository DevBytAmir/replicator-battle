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
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;
import javafx.util.Duration;
import simu.model.ReplicatorInfo;
import simu.model.SimulationEvent;

/**
 * The Arena: one shape per living replicator. A species has its own shape and color, and a replicator's
 * size shows its strength relative to the rest. Dots drift around and bounce off the walls; newcomers grow
 * in, the dead shrink away (with an optional explosion), and a fight draws a line from the killer to its
 * victim for a moment (a few per update, so a mass cull doesn't bury the arena).
 *
 * Animation runs on elapsed time, so speed doesn't depend on the monitor's refresh rate.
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
    private final Random random = new Random();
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

        sampleNote.getStyleClass().add("field-label");
        sampleNote.setMouseTransparent(true);
        sampleNote.setLayoutX(8);
        sampleNote.setLayoutY(6);
        sampleNote.setVisible(false);
        getChildren().add(sampleNote);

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
            }
        };
        animationTimer.start();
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
        for (Dot dot : dots.values()) {
            getChildren().remove(dot.shape);
        }
        dots.clear();
        for (Fight fight : fights) {
            getChildren().remove(fight.line);
        }
        fights.clear();
        sampleNote.setVisible(false);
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
        Line line = new Line();
        line.setStroke(UiHelpers.speciesColor(winner.speciesId));
        line.setStrokeWidth(1.5);
        line.setMouseTransparent(true);
        getChildren().add(0, line);
        fights.add(new Fight(line, winner, loser));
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
        Shape shape = shapeFor(info);
        shape.setMouseTransparent(true);
        shape.setOpacity(0);
        double width = Math.max(getWidth(), 200);
        double height = Math.max(getHeight(), 200);
        double angle = random.nextDouble() * Math.PI * 2;
        double speed = 40 + random.nextDouble() * 70;

        Dot dot = new Dot(info.id(), info.speciesId(), shape, BASE_RADIUS + random.nextDouble() * (width - 2 * BASE_RADIUS),
            BASE_RADIUS + random.nextDouble() * (height - 2 * BASE_RADIUS), Math.cos(angle) * speed, Math.sin(angle) * speed);
        getChildren().add(shape);
        return dot;
    }

    private static Shape shapeFor(ReplicatorInfo info) {
        ReplicatorLook.Shape look = ReplicatorLook.shapeFor(info.speciesId());
        Shape shape;
        if (look.sides() == 0) {
            shape = new Circle(BASE_RADIUS);
        } else {
            Polygon polygon = new Polygon();
            for (double coordinate : ReplicatorLook.corners(look, BASE_RADIUS * 1.2)) {
                polygon.getPoints().add(coordinate);
            }
            shape = polygon;
        }
        Color color = UiHelpers.speciesColor(info.speciesId());
        shape.setFill(color);
        shape.setStroke(color.darker());
        shape.setStrokeWidth(0.8);
        return shape;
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
                    getChildren().remove(dot.shape);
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
            double ease = dot.presence * dot.presence * (3 - 2 * dot.presence);
            double scale = (MIN_SIZE + SIZE_RANGE * dot.sizeFraction) * (0.3 + 0.7 * ease);
            dot.shape.setOpacity(ease);
            dot.shape.setScaleX(scale);
            dot.shape.setScaleY(scale);
            dot.shape.setTranslateX(dot.x);
            dot.shape.setTranslateY(dot.y);
            return false;
        });

        fights.removeIf(fight -> {
            fight.age += dt;
            if (fight.age >= FIGHT_SECONDS) {
                getChildren().remove(fight.line);
                return true;
            }
            fight.line.setStartX(fight.winner.x);
            fight.line.setStartY(fight.winner.y);
            fight.line.setEndX(fight.loser.x);
            fight.line.setEndY(fight.loser.y);
            fight.line.setOpacity(0.8 * (1 - fight.age / FIGHT_SECONDS));
            return false;
        });
    }

    private static final class Dot {
        private final int id;
        private final int speciesId;
        private final Shape shape;
        private double x;
        private double y;
        // Pixels per second, so speed doesn't depend on the monitor's refresh rate.
        private double vx;
        private double vy;
        // 0 to 1 while growing in; 1 down to 0 while a dying dot fades out.
        private double presence = 0;
        private double sizeFraction = 0.5;
        private boolean dying = false;

        Dot(int id, int speciesId, Shape shape, double x, double y, double vx, double vy) {
            this.id = id;
            this.speciesId = speciesId;
            this.shape = shape;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
        }
    }

    private static final class Fight {
        private final Line line;
        private final Dot winner;
        private final Dot loser;
        private double age = 0;

        Fight(Line line, Dot winner, Dot loser) {
            this.line = line;
            this.winner = winner;
            this.loser = loser;
        }
    }
}
