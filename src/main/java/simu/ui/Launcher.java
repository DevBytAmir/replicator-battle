package simu.ui;

/**
 * Entry point for the packaged application and the runnable jar.
 *
 * <p>When the main class extends {@link javafx.application.Application}, the Java launcher insists on finding
 * JavaFX as named modules and stops with "JavaFX runtime components are missing" if it only finds it on the
 * classpath, which is where it is inside the shaded jar. Starting from a class that does not extend it avoids
 * that check. Use {@link SimulatorApp#main(String[])} when running from the IDE or Maven.
 */
public final class Launcher {

    private Launcher() {
    }

    /**
     * Launches the application.
     *
     * @param args the command-line arguments, which are not used
     */
    public static void main(String[] args) {
        SimulatorApp.main(args);
    }
}
