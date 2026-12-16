package hr.algebra.admin;

import hr.algebra.dto.AdminRoomItem;
import hr.algebra.exception.InvalidRoomStatusException;
import hr.algebra.exception.NotAdminException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import hr.algebra.model.User;
import hr.algebra.model.UserRole;
import hr.algebra.repository.AdminRoomRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminRoomService {

    private final AdminRoomRepository rooms;
    private final RoomParticipantRepository participants;
    private final UserRepository users;

    public AdminRoomService(AdminRoomRepository rooms, RoomParticipantRepository participants,
                            UserRepository users) {
        this.rooms = rooms;
        this.participants = participants;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AdminRoomItem> rooms(Long userId, String status) {
        User admin = users.findById(userId).orElseThrow(UserNotFoundException::new);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new NotAdminException();
        }

        List<Room> found = status == null || status.isBlank()
                ? rooms.findAllByOrderByStartTimeDesc()
                : rooms.findByStatusOrderByStartTimeDesc(toStatus(status));

        return found.stream().map(this::toItem).toList();
    }

    private RoomStatus toStatus(String status) {
        try {
            return RoomStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidRoomStatusException(status);
        }
    }

    private AdminRoomItem toItem(Room room) {
        return new AdminRoomItem(
                room.getId(),
                room.getStartTime(),
                room.getDurationMinutes(),
                room.getStatus(),
                room.getSubject() == null ? null : room.getSubject().getName(),
                room.getHost().getUsername(),
                participants.findByRoomId(room.getId()).size());
    }
}
