package simu.data;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import simu.model.SimulationEvent;

/** Writes run history and event logs as CSV with a header row. */
public final class CsvExport {

    private CsvExport() {
    }

    /**
     * Writes the population samples to a CSV file, one row per sample.
     *
     * @param path the file to write
     * @param samples the samples to write
     * @param tickInterval the simulated time per tick, used to give each row its tick number
     * @throws IOException if it cannot be written
     */
    public static void writeSamples(Path path, List<PopulationSample> samples, double tickInterval)
            throws IOException {
        try (PrintWriter out = writer(path)) {
            out.println("tick,time,species_id,live_count");
            for (PopulationSample s : samples) {
                out.println(String.format(Locale.ROOT, "%d,%.4f,%d,%d",
                    Math.round(s.getTime() / tickInterval), s.getTime(), s.getSpeciesId(), s.getLiveCount()));
            }
        }
    }

    /**
     * Writes the event log to a CSV file, one row per event.
     *
     * @param path the file to write
     * @param events the events to write
     * @param tickInterval the simulated time per tick, used to give each row its tick number
     * @throws IOException if it cannot be written
     */
    public static void writeEvents(Path path, List<SimulationEvent> events, double tickInterval) throws IOException {
        try (PrintWriter out = writer(path)) {
            out.println("tick,time,event,species,other_species");
            for (SimulationEvent e : events) {
                out.println(String.format(Locale.ROOT, "%d,%.4f,%s,%d,%d",
                    Math.round(e.time() / tickInterval), e.time(), e.type(), e.speciesId(), e.otherSpeciesId()));
            }
        }
    }

    private static PrintWriter writer(Path path) throws IOException {
        return new PrintWriter(Files.newBufferedWriter(path, StandardCharsets.UTF_8));
    }
}
