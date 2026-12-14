package hr.algebra.history;

import hr.algebra.dto.ParticipantResponse;
import hr.algebra.dto.RoomRecordResponse;
import hr.algebra.dto.TranscriptLine;
import hr.algebra.exception.RoomNotFoundException;
import hr.algebra.model.Room;
import hr.algebra.repository.MessageRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

// The real reader: loads the room, participants and transcript. It does NOT check access –
// that is done by AuthorizedRoomRecordReader, which is the bean the controller gets.
@Service
@Transactional(readOnly = true)
public class RoomRecordService implements RoomRecordReader {

    private final RoomRepository rooms;
    private final RoomParticipantRepository participants;
    private final MessageRepository messages;

    public RoomRecordService(RoomRepository rooms, RoomParticipantRepository participants,
                             MessageRepository messages) {
        this.rooms = rooms;
        this.participants = participants;
        this.messages = messages;
    }

    @Override
    public RoomRecordResponse read(Long userId, Long roomId) {
        Room room = rooms.findById(roomId).orElseThrow(RoomNotFoundException::new);

        List<ParticipantResponse> people = participants.findByRoomId(roomId).stream()
                .map(p -> new ParticipantResponse(p.getUser().getId(), p.getUser().getUsername()))
                .sorted(Comparator.comparing(ParticipantResponse::username, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<TranscriptLine> transcript = messages.findByRoomIdOrderBySentAtAsc(roomId).stream()
                .map(m -> new TranscriptLine(m.getId(), m.getSender().getId(), m.getSender().getUsername(),
                        m.getContent(), m.getSentAt()))
                .toList();

        return new RoomRecordResponse(room.getId(), room.getStartTime(), room.getDurationMinutes(),
                room.getStartTime().plusSeconds(room.getDurationMinutes() * 60L), room.getStatus(),
                room.getSubject() == null ? null : room.getSubject().getName(),
                room.isPrivate(), room.getHost().getUsername(), people, transcript);
    }
}
