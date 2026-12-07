
package simu.ui;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.scene.effect.Glow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import javafx.animation.ScaleTransition;

import java.util.concurrent.ThreadLocalRandom;

public class SoapBonus {

    private final Pane arena;
    private final Runnable onCollected;
    private final ImageView soap;
    private final Glow glow = new Glow(0.2);

    private final Timeline appearanceTimer;
    private final Timeline glowAnimation;
    private final PauseTransition disappearanceTimer;
    private final ScaleTransition pulseAnimation;

    public SoapBonus(Pane arena, Runnable onCollected) {
        this.arena = arena;
        this.onCollected = onCollected;

        var stream = getClass().getResourceAsStream("/soap.png");

        if (stream == null) {
            throw new IllegalStateException("Cannot find soap.png");
        }

        soap = new ImageView(new Image(stream));
        soap.setFitWidth(100);
        soap.setFitHeight(100);
        soap.setPreserveRatio(true);
        soap.setEffect(glow);
        soap.setVisible(false);
        pulseAnimation = new ScaleTransition(Duration.seconds(0.7), soap);
        pulseAnimation.setFromX(1.0);
        pulseAnimation.setFromY(1.0);
        pulseAnimation.setToX(1.2);
        pulseAnimation.setToY(1.2);
        pulseAnimation.setAutoReverse(true);
        pulseAnimation.setCycleCount(ScaleTransition.INDEFINITE);

        soap.layoutXProperty().bind(
            arena.widthProperty().subtract(soap.fitWidthProperty()).subtract(12)
        );

        soap.layoutYProperty().bind(
            arena.heightProperty().subtract(soap.fitHeightProperty()).subtract(12)
        );

        soap.setOnMouseClicked(event -> {
            hide();
            onCollected.run();
            event.consume();
        });

        arena.getChildren().add(soap);

        glowAnimation = new Timeline(
            new KeyFrame(
                Duration.ZERO,
                new KeyValue(glow.levelProperty(), 0.3)
            ),
            new KeyFrame(
                Duration.seconds(0.7),
                new KeyValue(glow.levelProperty(), 1.0)
            )
        );

        glowAnimation.setAutoReverse(true);
        glowAnimation.setCycleCount(Timeline.INDEFINITE);

        disappearanceTimer = new PauseTransition(Duration.seconds(15));
        disappearanceTimer.setOnFinished(event -> hide());

        appearanceTimer = new Timeline(
            new KeyFrame(Duration.minutes(1), event -> checkAppearance())
        );

        appearanceTimer.setCycleCount(Timeline.INDEFINITE);
    }

    public void start() {
        appearanceTimer.play();
    }

    private void checkAppearance() {
        if (!soap.isVisible()
            && ThreadLocalRandom.current().nextDouble() < 0.7) {  //chances of soap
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

    public void stop() {
        appearanceTimer.stop();
        hide();

        soap.layoutXProperty().unbind();
        soap.layoutYProperty().unbind();

        arena.getChildren().remove(soap);
    }
}
