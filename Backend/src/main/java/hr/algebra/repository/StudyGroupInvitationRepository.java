package hr.algebra.repository;

import hr.algebra.model.InvitationStatus;
import hr.algebra.model.StudyGroupInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StudyGroupInvitationRepository extends JpaRepository<StudyGroupInvitation, Long> {

    List<StudyGroupInvitation> findByRecipientIdAndStatusOrderByCreatedAtDesc(Long recipientId, InvitationStatus status);

    // A pending invitation in either direction between two users
    @Query("select count(i) > 0 from StudyGroupInvitation i where i.status = hr.algebra.model.InvitationStatus.PENDING "
            + "and ((i.sender.id = :a and i.recipient.id = :b) or (i.sender.id = :b and i.recipient.id = :a))")
    boolean existsPendingBetween(@Param("a") Long userA, @Param("b") Long userB);

    // Any invitation (pending, accepted or rejected) in either direction between two users
    @Query("select count(i) > 0 from StudyGroupInvitation i "
            + "where (i.sender.id = :a and i.recipient.id = :b) or (i.sender.id = :b and i.recipient.id = :a)")
    boolean existsBetween(@Param("a") Long userA, @Param("b") Long userB);

    // G3FR-363: a deleted account can no longer send or answer study group invitations
    @Modifying(flushAutomatically = true)
    @Query("delete from StudyGroupInvitation i where i.status = hr.algebra.model.InvitationStatus.PENDING "
            + "and (i.sender.id = :userId or i.recipient.id = :userId)")
    int deletePendingInvolving(@Param("userId") Long userId);
}
