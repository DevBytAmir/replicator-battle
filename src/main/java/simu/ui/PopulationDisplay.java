
package simu.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

public class PopulationDisplay extends Pane implements SimulationListener {

    private static final int MAX_DOTS = 100;
    private static final double DOT_RADIUS = 5;
    private boolean explosionsEnabled = true;
    private static final double EXPLOSION_SIZE = 40;
    private static final double EXPLOSION_DURATION = 700;

    private static final Color[] SPECIES_COLORS = {
        Color.DODGERBLUE,
        Color.ORANGE,
        Color.MEDIUMPURPLE,
        Color.MEDIUMSEAGREEN,
        Color.CRIMSON,
        Color.GOLD,
        Color.TEAL
    };

    // Latest populations received from the simulation
    private final Map<Integer, Integer> pendingPopulations =
        new ConcurrentHashMap<>();

    private final Map<Integer, Integer> populations =
        new HashMap<>();

    private final AtomicBoolean populationsDirty =
        new AtomicBoolean(false);

    private final List<Dot> dots = new ArrayList<>();

    private final Random random = new Random();

    private final AnimationTimer animationTimer;

    private final Image explosionImage;

    public PopulationDisplay() {

        setMinSize(200, 200);
        setPrefSize(600, 400);

        setStyle("-fx-background-color: white;");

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

                // Process latest population data
                if (populationsDirty.getAndSet(false)) {

                    populations.clear();
                    populations.putAll(pendingPopulations);

                    updateDots();
                }

                // Animate dots
                moveDots();
            }
        };

        animationTimer.start();
    }

    //toggle
    public void setExplosionsEnabled(boolean enabled) {
        this.explosionsEnabled = enabled;
        System.out.println("PopulationDisplay explosions: " + enabled);
    }

    private static class Dot {

        Circle circle;

        double dx;
        double dy;

        int speciesId;

        Dot(Circle circle, double dx, double dy, int speciesId) {

            this.circle = circle;
            this.dx = dx;
            this.dy = dy;
            this.speciesId = speciesId;
        }
    }

    // Receive simulation updates
    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {

        pendingPopulations.put(
            snapshot.getSpeciesId(),
            Math.max(0, snapshot.getLiveCount())
        );

        populationsDirty.set(true);
    }

    // Update dots to match actual populations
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
            currentCounts.merge(dot.speciesId, 1, Integer::sum);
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
        for (int i = dots.size() - 1; i >= 0; i--) {

            Dot dot = dots.get(i);

            if (!targetCounts.containsKey(dot.speciesId)) {

                showExplosion(
                    dot.circle.getCenterX(),
                    dot.circle.getCenterY()
                );

                getChildren().remove(dot.circle);

                dots.remove(i);
            }
        }
    }

    // Create a new dot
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
        double speed = 1 + random.nextDouble() * 2;

        Dot dot = new Dot(
            circle,
            Math.cos(angle) * speed,
            Math.sin(angle) * speed,
            speciesId
        );

        dots.add(dot);

        getChildren().add(circle);

        // Explosion when a new dot appears
        showExplosion(
            circle.getCenterX(),
            circle.getCenterY()
        );
    }

    // Remove one dot of a particular species
    private void removeDot(int speciesId) {

        for (int i = 0; i < dots.size(); i++) {

            Dot dot = dots.get(i);

            if (dot.speciesId == speciesId) {

                // Explosion at the dot's last position
                showExplosion(
                    dot.circle.getCenterX(),
                    dot.circle.getCenterY()
                );

                getChildren().remove(dot.circle);

                dots.remove(i);

                return;
            }
        }
    }

    // explode
    private void showExplosion(double x, double y) {
        if (!explosionsEnabled || explosionImage == null) {
            return;
        }
        if (explosionImage == null || explosionImage.isError()) {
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

    // Consistent colours with VoidView
    private Color getSpeciesColor(int speciesId) {

        return SPECIES_COLORS[
            Math.floorMod(speciesId, SPECIES_COLORS.length)
            ];
    }

    // Move all dots
    private void moveDots() {

        double width = getWidth();
        double height = getHeight();

        if (width <= DOT_RADIUS * 2 ||
            height <= DOT_RADIUS * 2) {
            return;
        }

        for (Dot dot : dots) {

            Circle circle = dot.circle;

            double x = circle.getCenterX() + dot.dx;
            double y = circle.getCenterY() + dot.dy;

            // Horizontal collision
            if (x <= DOT_RADIUS ||
                x >= width - DOT_RADIUS) {
                dot.dx *= -1;
            }

            // Vertical collision
            if (y <= DOT_RADIUS ||
                y >= height - DOT_RADIUS) {
                dot.dy *= -1;
            }

            // Keep dots inside the display
            x = Math.max(
                DOT_RADIUS,
                Math.min(width - DOT_RADIUS, x)
            );

            y = Math.max(
                DOT_RADIUS,
                Math.min(height - DOT_RADIUS, y)
            );

            circle.setCenterX(x);
            circle.setCenterY(y);
        }
    }

    // Stop animation when application closes
    public void stopAnimation() {
        animationTimer.stop();
    }
}
