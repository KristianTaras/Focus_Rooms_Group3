package hr.algebra.repository;

import hr.algebra.model.Room;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

// Read-only repository for the room history list (G3FR-376): only "find a page by filters"
public interface RoomHistoryRepository extends Repository<Room, Long>, JpaSpecificationExecutor<Room> {
}
