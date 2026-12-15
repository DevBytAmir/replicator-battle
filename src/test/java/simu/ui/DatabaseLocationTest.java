package simu.ui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseLocationTest {

    private final String home = System.getProperty("user.home");

    @AfterEach
    void restoreProperties() {
        System.setProperty("user.home", home);
        System.clearProperty(DatabaseLocation.INSTALLED_PROPERTY);
    }

    @Test
    void usesTheStartFolderWhenNotInstalled() {
        System.clearProperty(DatabaseLocation.INSTALLED_PROPERTY);

        assertEquals("runs.db", DatabaseLocation.resolve("runs.db"));
    }

    @Test
    void usesAFolderInTheUsersHomeWhenInstalled(@TempDir Path temp) {
        System.setProperty("user.home", temp.toString());
        System.setProperty(DatabaseLocation.INSTALLED_PROPERTY, "1.0.0");

        Path folder = temp.resolve(DatabaseLocation.FOLDER);
        assertEquals(folder.resolve("runs.db").toString(), DatabaseLocation.resolve("runs.db"));
        assertTrue(Files.isDirectory(folder));
    }
}
