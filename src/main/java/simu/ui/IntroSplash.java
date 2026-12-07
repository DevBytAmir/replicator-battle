package simu.ui;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * A poster with music shown for a few seconds at startup. A click or any key skips it. If the poster is missing, or
 * {@code -Dreplicator.skipSplash=true} is set, it is skipped; missing or unplayable music just means a silent splash.
 */
public class IntroSplash {

    /** Creates a splash that is shown with {@link #show(double, Runnable)}. */
    public IntroSplash() {
    }

    private static final double MAX_POSTER_WIDTH = 960;
    private static final double SCREEN_SHARE = 0.8;
    private static final double FADE_OUT_SECONDS = 0.6;
    private static final double VOLUME = 0.8;

    private MediaPlayer player;
    private Stage splash;
    private PauseTransition wait;
    private Timeline fade;
    private boolean finished;

    /**
     * Shows the splash for {@code seconds}, then calls {@code onFinished} exactly once.
     *
     * @param seconds how long the splash stays up before it closes by itself
     * @param onFinished called once the splash has closed, however it closed
     */
    public void show(double seconds, Runnable onFinished) {
        var posterUrl = getClass().getResource("/simu/ui/poster.png");
        if (posterUrl == null || Boolean.getBoolean("replicator.skipSplash")) {
            onFinished.run();
            return;
        }

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        ImageView poster = new ImageView(new Image(posterUrl.toExternalForm()));
        poster.setFitWidth(Math.min(MAX_POSTER_WIDTH, screen.getWidth() * SCREEN_SHARE));
        poster.setPreserveRatio(true);

        Scene scene = new Scene(new StackPane(poster));
        Runnable finish = () -> finish(onFinished);
        scene.setOnMouseClicked(event -> finish.run());
        scene.setOnKeyPressed(event -> finish.run());

        splash = new Stage(StageStyle.UNDECORATED);
        splash.setScene(scene);
        splash.centerOnScreen();
        splash.show();

        startMusic(seconds);

        wait = new PauseTransition(Duration.seconds(seconds));
        wait.setOnFinished(event -> finish.run());
        wait.play();
    }

    private void startMusic(double seconds) {
        // A WAV rather than an MP3: JavaFX plays WAV everywhere, but its MP3 support needs codecs many Linux systems lack.
        var musicUrl = getClass().getResource("/simu/ui/battle.wav");
        if (musicUrl == null) {
            System.err.println("Warning: battle.wav not found in /simu/ui/; the splash is silent");
            return;
        }
        try {
            player = new MediaPlayer(new Media(musicUrl.toExternalForm()));
            player.setVolume(VOLUME);
            // Playback problems are reported asynchronously, so a try/catch alone would never see them.
            player.setOnError(() -> System.err.println("Warning: splash music failed: " + player.getError()));
            player.play();

            fade = new Timeline(
                new KeyFrame(Duration.seconds(Math.max(0, seconds - FADE_OUT_SECONDS)), new KeyValue(player.volumeProperty(), VOLUME)),
                new KeyFrame(Duration.seconds(seconds), new KeyValue(player.volumeProperty(), 0)));
            fade.play();
        } catch (RuntimeException e) {
            System.err.println("Warning: splash music unavailable: " + e.getMessage());
            player = null;
        }
    }

    private void finish(Runnable onFinished) {
        if (finished) {
            return;
        }
        finished = true;
        if (wait != null) {
            wait.stop();
        }
        if (fade != null) {
            fade.stop();
        }
        if (player != null) {
            player.stop();
            player.dispose();
        }
        splash.close();
        onFinished.run();
    }
}
