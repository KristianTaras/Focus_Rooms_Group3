package hr.algebra.controller;

import hr.algebra.dto.RoomInvitationResponse;
import hr.algebra.invitation.InvitationQueryService;
import hr.algebra.invitation.RoomInvitationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// {userId} is the current user (until token authentication exists). Invitations are sent
// automatically when a room is created (POST /api/rooms with inviteeIds).
@RestController
@RequestMapping("/api/users/{userId}/invitations")
public class RoomInvitationController {

    private final RoomInvitationService invitations;
    private final InvitationQueryService queries;

    public RoomInvitationController(RoomInvitationService invitations, InvitationQueryService queries) {
        this.invitations = invitations;
        this.queries = queries;
    }

    @GetMapping
    public List<RoomInvitationResponse> received(@PathVariable Long userId) {
        return queries.received(userId);
    }

    @PostMapping("/{invitationId}/accept")
    public RoomInvitationResponse accept(@PathVariable Long userId, @PathVariable Long invitationId) {
        return invitations.accept(userId, invitationId);
    }

    @PostMapping("/{invitationId}/reject")
    public RoomInvitationResponse reject(@PathVariable Long userId, @PathVariable Long invitationId) {
        return invitations.reject(userId, invitationId);
    }
}
