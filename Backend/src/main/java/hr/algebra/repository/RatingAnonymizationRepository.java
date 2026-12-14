package hr.algebra.repository;

import hr.algebra.model.Rating;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

// Used only when an account is deleted (G3FR-363): scores stay for room statistics,
// the written comments (personal content) are removed
public interface RatingAnonymizationRepository extends Repository<Rating, Long> {

    @Modifying(flushAutomatically = true)
    @Query("update Rating r set r.comment = null where r.user.id = :userId")
    int removeCommentsOf(@Param("userId") Long userId);
}
