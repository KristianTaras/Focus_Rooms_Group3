package hr.algebra.repository;

import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

// Queries used only by the room scheduler, so RoomRepository stays untouched
public interface RoomSchedulingRepository extends JpaRepository<Room, Long> {

    List<Room> findByStatusAndStartTimeLessThanEqual(RoomStatus status, Instant time);

    List<Room> findByStatus(RoomStatus status);
}
