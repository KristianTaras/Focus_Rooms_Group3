package hr.algebra.export;

import hr.algebra.dto.RoomRecordResponse;
import hr.algebra.history.RoomRecordReader;
import org.springframework.stereotype.Service;

// Design pattern: Facade (structural) – Jan (G3FR-377).
@Service
public class NoteExportFacade {

    private final RoomRecordReader records;
    private final NoteExporterFactory exporters;

    public NoteExportFacade(RoomRecordReader records, NoteExporterFactory exporters) {
        this.records = records;
        this.exporters = exporters;
    }

    public ExportedNote export(Long userId, Long roomId, String format) {
        RoomRecordResponse roomRecord = records.read(userId, roomId);
        return exporters.forFormat(format).export(roomRecord);
    }
}