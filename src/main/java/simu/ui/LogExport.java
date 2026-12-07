package simu.ui;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import javafx.scene.control.Alert;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** The "pick a file, write it, report failure" flow shared by every CSV export. */
final class LogExport {

    /** Writes to the chosen file. */
    interface Writer {
        void write(Path path) throws IOException;
    }

    private LogExport() {
    }

    static void chooseAndWrite(Window window, String suggestedName, Writer writer) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export CSV");
        chooser.setInitialFileName(suggestedName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File file = chooser.showSaveDialog(window);
        if (file == null) {
            return;
        }
        try {
            writer.write(file.toPath());
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not write " + file + ": " + e.getMessage()).showAndWait();
        }
    }
}
