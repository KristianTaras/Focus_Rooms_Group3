package hr.algebra.service;

import hr.algebra.dto.CreateRoomRequest;
import hr.algebra.dto.RoomResponse;
import hr.algebra.exception.InvalidRoomException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Room;
import hr.algebra.model.Subject;
import hr.algebra.model.User;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.SubjectRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class RoomService {

    private final RoomRepository rooms;
    private final UserRepository users;
    private final SubjectRepository subjects;

    public RoomService(RoomRepository rooms, UserRepository users, SubjectRepository subjects) {
        this.rooms = rooms;
        this.users = users;
        this.subjects = subjects;
    }

    public RoomResponse create(CreateRoomRequest r) {
        if (r.durationMinutes() % 15 != 0) {
            throw new InvalidRoomException("Duration must be a multiple of 15 minutes");
        }
        User host = users.findById(r.hostId()).orElseThrow(UserNotFoundException::new);

        Room room = new Room();
        room.setHost(host);
        room.setStartTime(r.startTime());
        room.setDurationMinutes(r.durationMinutes());
        room.setSubject(findSubject(r.subjectId()));
        room.setPrivate(Boolean.TRUE.equals(r.isPrivate()));
        return RoomResponse.from(rooms.save(room));
    }

    // Tema nije obavezna, ali ako je poslana mora postojati u katalogu predmeta
    private Subject findSubject(Long subjectId) {
        if (subjectId == null) {
            return null;
        }
        return subjects.findById(subjectId).orElseThrow(() -> new InvalidRoomException("Subject not found"));
    }
}
