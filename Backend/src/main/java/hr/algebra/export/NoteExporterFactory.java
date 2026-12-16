package hr.algebra.export;

import org.springframework.stereotype.Component;

import java.util.List;

// Design pattern: Factory Method (creational) – Jan (G3FR-377).
@Component
public class NoteExporterFactory {

    private final List<NoteExporter> exporters;

    public NoteExporterFactory(List<NoteExporter> exporters) {
        this.exporters = exporters;
    }

    public NoteExporter forFormat(String format) {
        String wanted = format == null || format.isBlank() ? "txt" : format.trim().toLowerCase();
        return exporters.stream()
                .filter(exporter -> exporter.extension().equals(wanted))
                .findFirst()
                .orElseThrow(() -> new InvalidNoteFormatException(wanted));
    }
}