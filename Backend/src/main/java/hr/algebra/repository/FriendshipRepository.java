package hr.algebra.repository;

import hr.algebra.model.Friendship;
import hr.algebra.model.FriendshipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    Optional<Friendship> findByRequesterIdAndAddresseeId(Long requesterId, Long addresseeId);

    List<Friendship> findByAddresseeIdAndStatusOrderByCreatedAtDesc(Long addresseeId, FriendshipStatus status);

    List<Friendship> findByRequesterIdAndStatusOrderByCreatedAtDesc(Long requesterId, FriendshipStatus status);

    @Query("select f from Friendship f where f.status = hr.algebra.model.FriendshipStatus.ACCEPTED "
            + "and (f.requester.id = :userId or f.addressee.id = :userId)")
    List<Friendship> findAcceptedFor(@Param("userId") Long userId);

    @Query("select f from Friendship f where (f.requester.id = :a and f.addressee.id = :b) "
            + "or (f.requester.id = :b and f.addressee.id = :a)")
    List<Friendship> findBetween(@Param("a") Long userA, @Param("b") Long userB);

    // G3FR-363: removes every friendship and request of a deleted user (both directions)
    @Modifying(flushAutomatically = true)
    @Query("delete from Friendship f where f.requester.id = :userId or f.addressee.id = :userId")
    int deleteAllInvolving(@Param("userId") Long userId);
}
