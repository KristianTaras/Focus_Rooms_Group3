package hr.algebra.export;

import hr.algebra.dto.ParticipantResponse;
import hr.algebra.dto.RoomRecordResponse;
import hr.algebra.dto.TranscriptLine;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// Design pattern: Template Method (behavioral) – Jan (G3FR-377).
public abstract class NoteExporter {

    protected static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm").withZone(ZoneId.systemDefault());

    protected static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    // Kostur. Namjerno je final: redoslijed koraka se ne smije mijenjati.
    public final ExportedNote export(RoomRecordResponse roomRecord) {
        List<String> lines = new ArrayList<>();
        lines.addAll(header(roomRecord));
        lines.addAll(body(roomRecord));
        lines.addAll(footer(roomRecord));
        return new ExportedNote(fileName(roomRecord), contentType(), render(lines));
    }

    // --- ove korake mora napraviti svaka podklasa ---

    protected abstract String contentType();

    protected abstract String extension();

    protected abstract byte[] render(List<String> lines);

    // --- zajednički sadržaj; podklasa ga smije promijeniti ako treba ---

    protected List<String> header(RoomRecordResponse roomRecord) {
        List<String> lines = new ArrayList<>();
        lines.add("Focus Rooms - bilješke sobe #" + roomRecord.roomId());
        lines.add("Tema: " + (roomRecord.subjectName() == null ? "bez teme" : roomRecord.subjectName()));
        lines.add("Domaćin: " + roomRecord.hostUsername());
        lines.add("Početak: " + DATE_TIME.format(roomRecord.startTime())
                + " (" + roomRecord.durationMinutes() + " min)");
        lines.add("Sudionici: " + roomRecord.participants().stream()
                .map(ParticipantResponse::username)
                .collect(Collectors.joining(", ")));
        lines.add("");
        return lines;
    }

    protected List<String> body(RoomRecordResponse roomRecord) {
        if (roomRecord.transcript().isEmpty()) {
            return List.of("U ovoj sobi nije bilo poruka.");
        }
        List<String> lines = new ArrayList<>();
        for (TranscriptLine line : roomRecord.transcript()) {
            lines.add("[" + TIME.format(line.sentAt()) + "] "
                    + line.senderUsername() + ": " + line.content());
        }
        return lines;
    }

    protected List<String> footer(RoomRecordResponse roomRecord) {
        return List.of("", "Izvezeno: " + DATE_TIME.format(Instant.now()));
    }

    protected String fileName(RoomRecordResponse roomRecord) {
        return "biljeske-soba-" + roomRecord.roomId() + "." + extension();
    }
}

//TEMPLATE METHOD
//metoda export je kostur i final je,
//  znači nitko je ne smije mijenjati.
//  Ona uvijek radi isto: zaglavlje, pa poruke, pa podnožje.
//  Ono što se razlikuje po formatu (render, contentType, extension) 
// prepušteno je podklasama.