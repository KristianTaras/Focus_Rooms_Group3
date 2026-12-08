package hr.algebra.repository;

import hr.algebra.model.User;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

// Read-only repository used only by user search (G3FR-365).
// Extends the minimal Repository instead of JpaRepository, so search code cannot save or delete users.
public interface UserSearchRepository extends Repository<User, Long>, JpaSpecificationExecutor<User> {
}
