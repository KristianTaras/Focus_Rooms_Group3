package hr.algebra.repository;

import hr.algebra.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByRoomIdOrderBySentAtAsc(Long roomId);

    // G3FR-376: number of messages shown on a room card in the history
    long countByRoomId(Long roomId);
}
