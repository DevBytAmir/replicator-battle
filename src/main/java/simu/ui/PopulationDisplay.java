
package simu.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import simu.model.LineageRegistry;

public class PopulationDisplay extends Pane implements SimulationListener {

    private static final int MAX_DOTS = 100;
    private static final double DOT_RADIUS = 5;
    private boolean explosionsEnabled = false;
    private volatile boolean moving = true;
    private static final double EXPLOSION_SIZE = 40;
    private static final double EXPLOSION_DURATION = 700;
    private static final double FADE_SECONDS = 0.35;

    private final Map<Integer, Integer> populations = new HashMap<>();
    private boolean populationsDirty = false;

    private final List<Dot> dots = new ArrayList<>();

    private final Random random = new Random();

    private final AnimationTimer animationTimer;
    private long lastFrameNanos = 0;

    private final Image explosionImage;

    public PopulationDisplay() {

        setMinSize(200, 200);
        setPrefSize(600, 400);

        getStyleClass().add("arena-canvas");

        // Load GIF once
        var resource = getClass().getResource(
            "/simu/ui/explosion.gif"
        );

        if (resource != null) {
            explosionImage = new Image(
                resource.toExternalForm(),
                false
            );
        } else {
            explosionImage = null;
            System.err.println(
                "Warning: explosion.gif not found in /simu/ui/"
            );
        }

        animationTimer = new AnimationTimer() {

            @Override
            public void handle(long now) {

                double dt = lastFrameNanos == 0
                    ? 0
                    : Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0);
                lastFrameNanos = now;

                if (populationsDirty) {
                    populationsDirty = false;
                    updateDots();
                }

                animateDots(dt);
            }
        };

        animationTimer.start();
    }

    public void setExplosionsEnabled(boolean enabled) {
        this.explosionsEnabled = enabled;
    }

    /** Freezes/resumes dot movement; doesn't stop the timer (snapshots may still arrive while paused). */
    public void setMoving(boolean moving) {
        this.moving = moving;
    }

    @Override
    public void onReset() {
        populations.clear();
        for (Dot dot : dots) {
            getChildren().remove(dot.circle);
        }
        dots.clear();
    }

    private static class Dot {

        Circle circle;

        // Velocity in pixels per second, so speed doesn't depend on the monitor's refresh rate.
        double vx;
        double vy;

        int speciesId;

        // 0 -> 1 while the dot grows in; 1 -> 0 while a dying dot fades out.
        double presence = 0;
        boolean dying = false;

        Dot(Circle circle, double vx, double vy, int speciesId) {

            this.circle = circle;
            this.vx = vx;
            this.vy = vy;
            this.speciesId = speciesId;
        }
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {

        if (snapshot.getLiveCount() > 0) {
            populations.put(snapshot.getSpeciesId(), snapshot.getLiveCount());
        } else {
            populations.remove(snapshot.getSpeciesId());
        }
        populationsDirty = true;
    }

    private void updateDots() {

        Map<Integer, Integer> sorted = new TreeMap<>(populations);

        int totalPopulation = 0;

        for (int population : sorted.values()) {
            totalPopulation += Math.max(0, population);
        }

        int totalDots = Math.min(totalPopulation, MAX_DOTS);

        Map<Integer, Integer> targetCounts = new HashMap<>();
        Map<Integer, Double> remainders = new HashMap<>();

        int allocated = 0;

        if (totalPopulation > 0) {

            for (Map.Entry<Integer, Integer> entry : sorted.entrySet()) {

                int speciesId = entry.getKey();
                int population = Math.max(0, entry.getValue());

                double exact =
                    (double) population / totalPopulation * totalDots;

                int count = (int) exact;

                targetCounts.put(speciesId, count);

                remainders.put(speciesId, exact - count);

                allocated += count;
            }

            while (allocated < totalDots) {

                int bestId = -1;
                double bestRemainder = -1;

                for (Map.Entry<Integer, Double> entry
                    : remainders.entrySet()) {

                    if (entry.getValue() > bestRemainder) {
                        bestRemainder = entry.getValue();
                        bestId = entry.getKey();
                    }
                }

                if (bestId == -1) {
                    break;
                }

                targetCounts.merge(bestId, 1, Integer::sum);

                remainders.put(bestId, -1.0);

                allocated++;
            }
        }

        Map<Integer, Integer> currentCounts = new HashMap<>();

        for (Dot dot : dots) {
            if (!dot.dying) {
                currentCounts.merge(dot.speciesId, 1, Integer::sum);
            }
        }

        // Add or remove dots to match target populations
        for (Map.Entry<Integer, Integer> entry : targetCounts.entrySet()) {

            int speciesId = entry.getKey();
            int target = entry.getValue();

            int current = currentCounts.getOrDefault(speciesId, 0);

            while (current < target) {
                addDot(speciesId);
                current++;
            }

            while (current > target) {
                removeDot(speciesId);
                current--;
            }
        }

        // Remove dots belonging to species no longer present
        for (Dot dot : dots) {
            if (!dot.dying && !targetCounts.containsKey(dot.speciesId)) {
                startDying(dot);
            }
        }
    }

    private void addDot(int speciesId) {

        Circle circle = new Circle(
            DOT_RADIUS,
            getSpeciesColor(speciesId)
        );

        double width = Math.max(getWidth(), 200);
        double height = Math.max(getHeight(), 200);

        circle.setCenterX(
            DOT_RADIUS + random.nextDouble()
                * Math.max(1, width - DOT_RADIUS * 2)
        );

        circle.setCenterY(
            DOT_RADIUS + random.nextDouble()
                * Math.max(1, height - DOT_RADIUS * 2)
        );

        double angle = random.nextDouble() * Math.PI * 2;
        double speed = 40 + random.nextDouble() * 70;

        Dot dot = new Dot(
            circle,
            Math.cos(angle) * speed,
            Math.sin(angle) * speed,
            speciesId
        );

        // Starts invisible and grows in (see animateDots) instead of popping into existence.
        circle.setOpacity(0);
        circle.setScaleX(0.3);
        circle.setScaleY(0.3);

        dots.add(dot);

        getChildren().add(circle);
    }

    private void removeDot(int speciesId) {

        for (Dot dot : dots) {
            if (dot.speciesId == speciesId && !dot.dying) {
                startDying(dot);
                return;
            }
        }
    }

    private void startDying(Dot dot) {
        dot.dying = true;
        showExplosion(dot.circle.getCenterX(), dot.circle.getCenterY());
    }

    private void showExplosion(double x, double y) {
        if (!explosionsEnabled || explosionImage == null || explosionImage.isError()) {
            return;
        }

        ImageView explosion = new ImageView(explosionImage);

        explosion.setFitWidth(EXPLOSION_SIZE);
        explosion.setFitHeight(EXPLOSION_SIZE);
        explosion.setPreserveRatio(true);
        explosion.setMouseTransparent(true);

        explosion.setX(x - EXPLOSION_SIZE / 2);
        explosion.setY(y - EXPLOSION_SIZE / 2);

        getChildren().add(explosion);

        PauseTransition removalTimer =
            new PauseTransition(
                Duration.millis(EXPLOSION_DURATION)
            );

        removalTimer.setOnFinished(event -> {
            getChildren().remove(explosion);
        });

        removalTimer.play();
    }

    private Color getSpeciesColor(int speciesId) {
        return Color.web(LineageRegistry.getInstance().getColor(speciesId));
    }

    // Advance every dot by the elapsed time: movement (unless frozen) and grow-in / fade-out.
    private void animateDots(double dt) {

        double width = getWidth();
        double height = getHeight();
        boolean room = width > DOT_RADIUS * 2 && height > DOT_RADIUS * 2;

        for (int i = dots.size() - 1; i >= 0; i--) {

            Dot dot = dots.get(i);
            Circle circle = dot.circle;

            if (dot.dying) {
                dot.presence -= dt / FADE_SECONDS;
                if (dot.presence <= 0) {
                    getChildren().remove(circle);
                    dots.remove(i);
                    continue;
                }
            } else if (dot.presence < 1) {
                dot.presence = Math.min(1, dot.presence + dt / FADE_SECONDS);
            }
            double ease = dot.presence * dot.presence * (3 - 2 * dot.presence);
            circle.setOpacity(ease);
            double scale = 0.3 + 0.7 * ease;
            circle.setScaleX(scale);
            circle.setScaleY(scale);

            if (!moving || !room) {
                continue;
            }

            double x = circle.getCenterX() + dot.vx * dt;
            double y = circle.getCenterY() + dot.vy * dt;

            if (x <= DOT_RADIUS || x >= width - DOT_RADIUS) {
                dot.vx *= -1;
            }
            if (y <= DOT_RADIUS || y >= height - DOT_RADIUS) {
                dot.vy *= -1;
            }

            circle.setCenterX(Math.max(DOT_RADIUS, Math.min(width - DOT_RADIUS, x)));
            circle.setCenterY(Math.max(DOT_RADIUS, Math.min(height - DOT_RADIUS, y)));
        }
    }

    // Stop animation when application closes
    public void stopAnimation() {
        animationTimer.stop();
    }
}
