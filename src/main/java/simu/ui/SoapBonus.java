package simu.ui;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.scene.effect.Glow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

/**
 * A pulsing bar of soap that now and then appears in a corner of the Arena for a few seconds; clicking it uses it.
 * It only appears while enabled and while the simulation is running.
 */
public class SoapBonus {

    private static final double CHECK_EVERY_SECONDS = 60;
    private static final double CHANCE_PER_CHECK = 0.7;
    private static final double VISIBLE_SECONDS = 15;
    private static final double SIZE = 100;
    private static final double MARGIN = 12;

    private final Pane arena;
    private final BooleanSupplier simulationRunning;
    private final ImageView soap;
    private final Glow glow = new Glow(0.2);
    private final Timeline appearanceTimer;
    private final Timeline glowAnimation;
    private final PauseTransition disappearanceTimer;
    private final ScaleTransition pulseAnimation;
    private boolean enabled = false;

    /**
     * Creates the bonus, which appears over {@code arena} while the simulation is running.
     *
     * @param arena the Arena the animation draws over
     * @param onCollected called when the bar of soap is clicked
     * @param simulationRunning tells whether the simulation is running; the bonus only appears while it is
     */
    public SoapBonus(Pane arena, Runnable onCollected, BooleanSupplier simulationRunning) {
        this.arena = arena;
        this.simulationRunning = simulationRunning;

        var resource = getClass().getResource("/simu/ui/soap.png");
        if (resource == null) {
            System.err.println("Warning: soap.png not found in /simu/ui/; the soap bonus is disabled");
        }
        soap = resource == null ? new ImageView() : new ImageView(new Image(resource.toExternalForm()));
        soap.setFitWidth(SIZE);
        soap.setFitHeight(SIZE);
        soap.setPreserveRatio(true);
        soap.setEffect(glow);
        soap.setVisible(false);
        soap.layoutXProperty().bind(arena.widthProperty().subtract(soap.fitWidthProperty()).subtract(MARGIN));
        soap.layoutYProperty().bind(arena.heightProperty().subtract(soap.fitHeightProperty()).subtract(MARGIN));
        soap.setOnMouseClicked(event -> {
            hide();
            onCollected.run();
            event.consume();
        });
        arena.getChildren().add(soap);

        pulseAnimation = new ScaleTransition(Duration.seconds(0.7), soap);
        pulseAnimation.setFromX(1.0);
        pulseAnimation.setFromY(1.0);
        pulseAnimation.setToX(1.2);
        pulseAnimation.setToY(1.2);
        pulseAnimation.setAutoReverse(true);
        pulseAnimation.setCycleCount(ScaleTransition.INDEFINITE);

        glowAnimation = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(glow.levelProperty(), 0.3)),
            new KeyFrame(Duration.seconds(0.7), new KeyValue(glow.levelProperty(), 1.0)));
        glowAnimation.setAutoReverse(true);
        glowAnimation.setCycleCount(Timeline.INDEFINITE);

        disappearanceTimer = new PauseTransition(Duration.seconds(VISIBLE_SECONDS));
        disappearanceTimer.setOnFinished(event -> hide());

        appearanceTimer = new Timeline(new KeyFrame(Duration.seconds(CHECK_EVERY_SECONDS), event -> checkAppearance()));
        appearanceTimer.setCycleCount(Timeline.INDEFINITE);
        if (resource != null) {
            appearanceTimer.play();
        }
    }

    /**
     * Returns whether the bonus may appear.
     *
     * @return true if it may appear
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Turning it off also takes away any soap that is showing.
     *
     * @param enabled true to let it appear
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            hide();
        }
    }

    private void checkAppearance() {
        if (enabled && simulationRunning.getAsBoolean() && !soap.isVisible()
            && ThreadLocalRandom.current().nextDouble() < CHANCE_PER_CHECK) {
            show();
        }
    }

    private void show() {
        soap.setVisible(true);
        soap.toFront();
        glowAnimation.playFromStart();
        pulseAnimation.playFromStart();
        disappearanceTimer.playFromStart();
    }

    private void hide() {
        disappearanceTimer.stop();
        glowAnimation.stop();
        pulseAnimation.stop();
        soap.setVisible(false);
        soap.setScaleX(1.0);
        soap.setScaleY(1.0);
    }

    /**
     * Stops the timers and removes any bar of soap on screen.
     */
    public void stop() {
        appearanceTimer.stop();
        hide();
        soap.layoutXProperty().unbind();
        soap.layoutYProperty().unbind();
        arena.getChildren().remove(soap);
    }
}
