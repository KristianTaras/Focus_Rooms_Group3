package hr.algebra.repository;

import hr.algebra.model.SharedNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SharedNoteRepository extends JpaRepository<SharedNote, Long> {

    boolean existsByRoomIdAndSharedWithId(Long roomId, Long sharedWithId);

    List<SharedNote> findBySharedWithIdOrderBySharedAtDesc(Long sharedWithId);
}
