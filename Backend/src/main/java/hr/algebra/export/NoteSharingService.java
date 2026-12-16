package hr.algebra.export;

import hr.algebra.dto.SharedNoteResponse;
import hr.algebra.exception.RoomNotFoundException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.history.RoomRecordReader;
import hr.algebra.model.Room;
import hr.algebra.model.SharedNote;
import hr.algebra.model.User;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.SharedNoteRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NoteSharingService {

    private final RoomRecordReader records;
    private final NoteExporterFactory exporters;
    private final SharedNoteRepository sharedNotes;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final RoomParticipantRepository participants;

    public NoteSharingService(RoomRecordReader records, NoteExporterFactory exporters,
                              SharedNoteRepository sharedNotes, RoomRepository rooms,
                              UserRepository users, RoomParticipantRepository participants) {
        this.records = records;
        this.exporters = exporters;
        this.sharedNotes = sharedNotes;
        this.rooms = rooms;
        this.users = users;
        this.participants = participants;
    }

    @Transactional
    public int share(Long userId, Long roomId, List<Long> recipientIds, String format) {
        records.read(userId, roomId);
        String wanted = exporters.forFormat(format).extension();

        Room room = rooms.findById(roomId).orElseThrow(RoomNotFoundException::new);
        User sender = users.findById(userId).orElseThrow(UserNotFoundException::new);

        int shared = 0;
        for (Long recipientId : recipientIds) {
            if (recipientId.equals(userId)) {
                continue;
            }
            User recipient = users.findById(recipientId).orElseThrow(UserNotFoundException::new);
            if (!participants.existsByRoomIdAndUserId(roomId, recipientId)) {
                throw new NoteSharingException("Note can be shared only with room participants");
            }
            if (sharedNotes.existsByRoomIdAndSharedWithId(roomId, recipientId)) {
                continue;
            }
            sharedNotes.save(new SharedNote(room, sender, recipient, wanted, Instant.now()));
            shared++;
        }
        return shared;
    }

    @Transactional(readOnly = true)
    public List<SharedNoteResponse> sharedWith(Long userId) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
        return sharedNotes.findBySharedWithIdOrderBySharedAtDesc(userId).stream()
                .map(note -> new SharedNoteResponse(
                        note.getRoom().getId(),
                        note.getRoom().getSubject() == null ? null : note.getRoom().getSubject().getName(),
                        note.getSharedBy().getUsername(),
                        note.getFormat(),
                        note.getSharedAt()))
                .toList();
    }
}
