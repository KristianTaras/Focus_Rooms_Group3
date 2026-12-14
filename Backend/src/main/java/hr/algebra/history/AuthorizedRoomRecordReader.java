package hr.algebra.history;

import hr.algebra.dto.RoomRecordResponse;
import hr.algebra.exception.NotRoomParticipantException;
import hr.algebra.exception.RoomNotFoundException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

// Design pattern: Proxy (structural) – Grga (G3FR-376).
// The record of a room (transcript) may be read only by its participants. This class has the same
// interface as the real reader and stands in front of it: it checks access and only then passes the
// call on. RoomRecordService stays focused on loading data, and the controller cannot skip the check,
// because Spring gives it this proxy (@Primary) whenever it asks for a RoomRecordReader.
@Component
@Primary
public class AuthorizedRoomRecordReader implements RoomRecordReader {

    private final RoomRecordService target;
    private final RoomRepository rooms;
    private final RoomParticipantRepository participants;
    private final UserRepository users;

    public AuthorizedRoomRecordReader(RoomRecordService target, RoomRepository rooms,
                                      RoomParticipantRepository participants, UserRepository users) {
        this.target = target;
        this.rooms = rooms;
        this.participants = participants;
        this.users = users;
    }

    @Override
    public RoomRecordResponse read(Long userId, Long roomId) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
        if (!rooms.existsById(roomId)) {
            throw new RoomNotFoundException();
        }
        if (!participants.existsByRoomIdAndUserId(roomId, userId)) {
            throw new NotRoomParticipantException();
        }
        return target.read(userId, roomId);
    }
}
