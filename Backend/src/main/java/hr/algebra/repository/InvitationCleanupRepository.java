package hr.algebra.repository;

import hr.algebra.model.RoomInvitation;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

// Used only when an account is deleted (G3FR-363); answered invitations stay as history
public interface InvitationCleanupRepository extends Repository<RoomInvitation, Long> {

    @Modifying(flushAutomatically = true)
    @Query("delete from RoomInvitation i where i.recipient.id = :userId "
            + "and i.status = hr.algebra.model.InvitationStatus.PENDING")
    int deletePendingFor(@Param("userId") Long userId);
}
