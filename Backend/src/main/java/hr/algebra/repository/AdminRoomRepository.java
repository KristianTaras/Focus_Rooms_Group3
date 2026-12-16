package hr.algebra.repository;

import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminRoomRepository extends JpaRepository<Room, Long> {

    List<Room> findAllByOrderByStartTimeDesc();

    List<Room> findByStatusOrderByStartTimeDesc(RoomStatus status);
}
