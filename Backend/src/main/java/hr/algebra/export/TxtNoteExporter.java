package hr.algebra.export;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

// Izvoz u običnu tekstualnu datoteku
@Component
public class TxtNoteExporter extends NoteExporter {

    @Override
    protected String contentType() {
        return "text/plain; charset=UTF-8";
    }

    @Override
    protected String extension() {
        return "txt";
    }

    @Override
    protected byte[] render(List<String> lines) {
        return String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
    }
}