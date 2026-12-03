package simu.ui;

import javafx.animation.PauseTransition;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

public class IntroSplash {

    private MediaPlayer player;

    public void show(double seconds, Runnable onFinished) {
        Stage splash = new Stage(StageStyle.UNDECORATED);

        ImageView poster = new ImageView(new Image("poster.png"));
        poster.setFitWidth(960);
        poster.setPreserveRatio(true);

        splash.setScene(new Scene(new StackPane(poster)));
        splash.centerOnScreen();
        splash.show();

        try {
            Media media = new Media(getClass().getResource("/battlehahanotreally.mp3").toExternalForm()); //wrong name to remove for now
            player = new MediaPlayer(media);
            player.play();
        } catch (Exception e) {
            e.printStackTrace(); //no music is oki, the poster still shows
        }

        PauseTransition wait = new PauseTransition(Duration.seconds(seconds));
        wait.setOnFinished(event -> {
            if (player != null) {
                player.stop();
            }
            splash.close();
            onFinished.run();
        });
        wait.play();
    }
}
