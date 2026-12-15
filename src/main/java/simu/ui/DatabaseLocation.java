package simu.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Decides where the database file is kept.
 *
 * <p>An installed copy can be started from a folder it may not write to (macOS starts apps in {@code /}), so it
 * keeps the file in a folder of its own in the user's home. Run from the source or the jar, the program uses the
 * folder it was started from.
 */
final class DatabaseLocation {

    /** Set by jpackage in every installed copy. */
    static final String INSTALLED_PROPERTY = "jpackage.app-version";
    static final String FOLDER = ".replicator-battle";

    private DatabaseLocation() {
    }

    static String resolve(String fileName) {
        if (System.getProperty(INSTALLED_PROPERTY) == null) {
            return fileName;
        }
        Path folder = Path.of(System.getProperty("user.home"), FOLDER);
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + folder, e);
        }
        return folder.resolve(fileName).toString();
    }
}
