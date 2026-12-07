package simu.ui;

import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

/** A hand that sweeps across the Arena and back. A callback fires when it reaches the far side. */
public class HandWipeAnimation {

    private static final double SWEEP_SECONDS = 1.5;
    private static final double HAND_WIDTH = 200;

    private final Pane arena;
    private final Image image;
    private ImageView hand;
    private SequentialTransition animation;

    /**
     * Creates the animation, which draws over {@code arena}.
     *
     * @param arena the Arena the animation draws over
     */
    public HandWipeAnimation(Pane arena) {
        this.arena = arena;
        var resource = getClass().getResource("/simu/ui/hand.png");
        if (resource == null) {
            System.err.println("Warning: hand.png not found in /simu/ui/");
            image = null;
        } else {
            image = new Image(resource.toExternalForm());
        }
    }

    /**
     * Plays the sweep. {@code atFarSide} runs once the hand has crossed the Arena (immediately if there is no image).
     *
     * @param atFarSide called when the hand reaches the far side of the Arena, so the wipe lines up with the animation
     */
    public void play(Runnable atFarSide) {
        stop();
        if (image == null) {
            atFarSide.run();
            return;
        }

        hand = new ImageView(image);
        hand.setFitWidth(HAND_WIDTH);
        hand.setPreserveRatio(true);
        hand.setMouseTransparent(true);
        hand.setLayoutX(0);
        hand.layoutYProperty().bind(arena.heightProperty().subtract(hand.fitHeightProperty()).divide(2));
        arena.getChildren().add(hand);
        hand.toFront();

        double distance = Math.max(0, arena.getWidth() - hand.getFitWidth());

        TranslateTransition right = new TranslateTransition(Duration.seconds(SWEEP_SECONDS), hand);
        right.setFromX(0);
        right.setToX(distance);
        right.setOnFinished(event -> atFarSide.run());

        TranslateTransition left = new TranslateTransition(Duration.seconds(SWEEP_SECONDS), hand);
        left.setFromX(distance);
        left.setToX(0);

        animation = new SequentialTransition(right, left);
        animation.setOnFinished(event -> stop());
        animation.play();
    }

    /**
     * Stops the animation and removes the hand.
     */
    public void stop() {
        if (animation != null) {
            animation.stop();
            animation = null;
        }
        if (hand != null) {
            hand.layoutYProperty().unbind();
            arena.getChildren().remove(hand);
            hand = null;
        }
    }
}
