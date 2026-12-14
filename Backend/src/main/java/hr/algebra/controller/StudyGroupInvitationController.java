package hr.algebra.controller;

import hr.algebra.dto.SendStudyGroupInvitationRequest;
import hr.algebra.dto.StudyGroupInvitationResponse;
import hr.algebra.studygroup.StudyGroupInvitationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// {userId} is the current user (until token authentication exists) – G3FR-369
@RestController
@RequestMapping("/api/users/{userId}/study-invitations")
public class StudyGroupInvitationController {

    private final StudyGroupInvitationService invitations;

    public StudyGroupInvitationController(StudyGroupInvitationService invitations) {
        this.invitations = invitations;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudyGroupInvitationResponse send(@PathVariable Long userId,
                                             @Valid @RequestBody SendStudyGroupInvitationRequest request) {
        return invitations.send(userId, request.recipientId(), request.message());
    }

    @GetMapping
    public List<StudyGroupInvitationResponse> received(@PathVariable Long userId) {
        return invitations.received(userId);
    }

    @PostMapping("/{invitationId}/accept")
    public StudyGroupInvitationResponse accept(@PathVariable Long userId, @PathVariable Long invitationId) {
        return invitations.accept(userId, invitationId);
    }

    @PostMapping("/{invitationId}/reject")
    public StudyGroupInvitationResponse reject(@PathVariable Long userId, @PathVariable Long invitationId) {
        return invitations.reject(userId, invitationId);
    }
}
