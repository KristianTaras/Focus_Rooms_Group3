package hr.algebra.repository;

import hr.algebra.model.RoomParticipant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomParticipantRepository extends JpaRepository<RoomParticipant, Long> {

    boolean existsByRoomIdAndUserId(Long roomId, Long userId);

    List<RoomParticipant> findByRoomId(Long roomId);
}
