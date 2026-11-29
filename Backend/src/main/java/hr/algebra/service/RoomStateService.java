package hr.algebra.service;

import hr.algebra.dto.RoomStateMessage;
import hr.algebra.exception.RoomJoinException;
import hr.algebra.model.Room;
import hr.algebra.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class RoomStateService {

    private final RoomRepository rooms;
    private final Clock clock;

    public RoomStateService(RoomRepository rooms, Clock clock) {
        this.rooms = rooms;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RoomStateMessage state(Long roomId) {
        Room room = rooms.findById(roomId).orElseThrow(() -> new RoomJoinException("Room not found"));
        return new RoomStateMessage(RoomStateMessage.ROOM_STATE, roomId, room.getStatus().name(),
                room.getStartTime(), RoomLifecycleService.endTime(room), clock.instant());
    }
}
