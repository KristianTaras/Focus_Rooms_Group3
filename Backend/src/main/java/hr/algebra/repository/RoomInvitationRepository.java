package hr.algebra.repository;

import hr.algebra.model.InvitationStatus;
import hr.algebra.model.RoomInvitation;
import hr.algebra.model.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RoomInvitationRepository extends JpaRepository<RoomInvitation, Long> {

    // Invitations of one user with the given statuses, for rooms that are not closed, earliest room first
    @Query("select i from RoomInvitation i where i.recipient.id = :userId and i.status in :statuses "
            + "and i.room.status <> :excluded order by i.room.startTime asc, i.id asc")
    List<RoomInvitation> findForRecipient(@Param("userId") Long userId,
                                          @Param("statuses") Collection<InvitationStatus> statuses,
                                          @Param("excluded") RoomStatus excluded);

    List<RoomInvitation> findByRoomId(Long roomId);
}
