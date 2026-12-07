
package simu.ui;

import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

public class HandWipeAnimation {

    private final Pane arena;
    private final Image image;
    private ImageView hand;
    private SequentialTransition animation;

    public HandWipeAnimation(Pane arena) {
        this.arena = arena;

        var stream = getClass().getResourceAsStream("/hand.png");

        if (stream == null) {
            throw new IllegalStateException("Cannot find hand.png");
        }

        image = new Image(stream);
    }

    public void play() {
        stop();

        hand = new ImageView(image);
        hand.setFitWidth(200);
        hand.setPreserveRatio(true);
        hand.setMouseTransparent(true);

        hand.setLayoutX(0);

        hand.layoutYProperty().bind(
            arena.heightProperty().subtract(hand.fitHeightProperty()).divide(2)
        );

        arena.getChildren().add(hand);
        hand.toFront();

        double distance = Math.max(
            0,
            arena.getWidth() - hand.getFitWidth()
        );

        TranslateTransition right =
            new TranslateTransition(Duration.seconds(1.5), hand);

        right.setFromX(0);
        right.setToX(distance);

        TranslateTransition left =
            new TranslateTransition(Duration.seconds(1.5), hand);

        left.setFromX(distance);
        left.setToX(0);

        animation = new SequentialTransition(right, left);

        animation.setOnFinished(event -> stop());
        animation.play();
    }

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
