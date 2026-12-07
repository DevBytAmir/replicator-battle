package simu.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import simu.model.SimulationEvent;

class CsvExportTest {

    @TempDir
    Path dir;

    @Test
    void samplesAreWrittenWithAHeaderAndOneRowEach() throws IOException {
        Path file = dir.resolve("run.csv");

        CsvExport.writeSamples(file, List.of(new PopulationSample(1.5, 0, 10), new PopulationSample(4.0, 3, 0)), 2.0);

        assertEquals(List.of("tick,time,species_id,live_count", "1,1.5000,0,10", "2,4.0000,3,0"), Files.readAllLines(file));
    }

    @Test
    void eventsAreWrittenWithTheirTypeAndBothSpecies() throws IOException {
        Path file = dir.resolve("events.csv");

        CsvExport.writeEvents(file, List.of(
            new SimulationEvent(3.0, SimulationEvent.Type.KILL, 2, 5),
            new SimulationEvent(4.0, SimulationEvent.Type.EXTINCTION, 5, -1)), 1.0);

        assertEquals(List.of("tick,time,event,species,other_species", "3,3.0000,KILL,2,5", "4,4.0000,EXTINCTION,5,-1"),
            Files.readAllLines(file));
    }

    @Test
    void anEmptyExportIsJustTheHeader() throws IOException {
        Path file = dir.resolve("empty.csv");

        CsvExport.writeSamples(file, List.of(), 1.0);

        assertEquals(List.of("tick,time,species_id,live_count"), Files.readAllLines(file));
    }
}
