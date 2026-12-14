package hr.algebra.studygroup;

import hr.algebra.dto.StudyGroupInvitationResponse;
import hr.algebra.dto.StudyGroupNotification;
import hr.algebra.exception.InvitationConflictException;
import hr.algebra.exception.InvitationNotFoundException;
import hr.algebra.exception.NotInvitationRecipientException;
import hr.algebra.exception.StudyGroupInvitationException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.friend.FriendshipChecker;
import hr.algebra.model.InvitationStatus;
import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.StudyGroupInvitation;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import hr.algebra.repository.StudyGroupInvitationRepository;
import hr.algebra.repository.UserRepository;
import hr.algebra.repository.UserSettingsRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

// Study group invitations (G3FR-369): send, list received, accept, reject.
// Accepting only notifies the sender.
@Service
public class StudyGroupInvitationService {

    private final StudyGroupInvitationRepository invitations;
    private final UserRepository users;
    private final UserSettingsRepository settings;
    private final FriendshipChecker friendships;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public StudyGroupInvitationService(StudyGroupInvitationRepository invitations, UserRepository users,
                                       UserSettingsRepository settings, FriendshipChecker friendships,
                                       ApplicationEventPublisher events, Clock clock) {
        this.invitations = invitations;
        this.users = users;
        this.settings = settings;
        this.friendships = friendships;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public StudyGroupInvitationResponse send(Long senderId, Long recipientId, String message) {
        User sender = users.findById(senderId).orElseThrow(UserNotFoundException::new);
        User recipient = users.findById(recipientId)
                .orElseThrow(() -> new StudyGroupInvitationException("Invited user not found"));

        if (!recipient.isActive()) {
            throw new StudyGroupInvitationException("This user is not available");
        }
        // US-12: a private profile can be invited only by a friend
        if (isPrivate(recipientId) && !friendships.areFriends(senderId, recipientId)) {
            throw new StudyGroupInvitationException("This user's profile is private");
        }
        if (invitations.existsPendingBetween(senderId, recipientId)) {
            throw new InvitationConflictException("Invitation already sent");
        }

        StudyGroupInvitation invitation;
        try {
            invitation = StudyGroupInvitation.builder()
                    .from(sender)
                    .to(recipient)
                    .message(message)
                    .sentAt(clock.instant())
                    .build();
        } catch (IllegalArgumentException e) {
            throw new StudyGroupInvitationException(e.getMessage());
        }

        StudyGroupInvitationResponse response = StudyGroupInvitationResponse.from(invitations.save(invitation));
        events.publishEvent(new StudyGroupInvitationEvent(recipientId, StudyGroupNotification.RECEIVED, response));
        return response;
    }

    @Transactional(readOnly = true)
    public List<StudyGroupInvitationResponse> received(Long userId) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
        return invitations.findByRecipientIdAndStatusOrderByCreatedAtDesc(userId, InvitationStatus.PENDING)
                .stream().map(StudyGroupInvitationResponse::from).toList();
    }

    @Transactional
    public StudyGroupInvitationResponse accept(Long userId, Long invitationId) {
        StudyGroupInvitation invitation = ownInvitation(userId, invitationId);
        try {
            invitation.accept(clock.instant());
        } catch (IllegalStateException e) {
            throw new InvitationConflictException(e.getMessage());
        }
        StudyGroupInvitationResponse response = StudyGroupInvitationResponse.from(invitation);
        events.publishEvent(new StudyGroupInvitationEvent(
                invitation.getSender().getId(), StudyGroupNotification.ACCEPTED, response));
        return response;
    }

    @Transactional
    public StudyGroupInvitationResponse reject(Long userId, Long invitationId) {
        StudyGroupInvitation invitation = ownInvitation(userId, invitationId);
        try {
            invitation.reject(clock.instant());
        } catch (IllegalStateException e) {
            throw new InvitationConflictException(e.getMessage());
        }
        return StudyGroupInvitationResponse.from(invitation);
    }

    private StudyGroupInvitation ownInvitation(Long userId, Long invitationId) {
        StudyGroupInvitation invitation = invitations.findById(invitationId)
                .orElseThrow(InvitationNotFoundException::new);
        if (!Objects.equals(invitation.getRecipient().getId(), userId)) {
            throw new NotInvitationRecipientException();
        }
        return invitation;
    }

    private boolean isPrivate(Long userId) {
        return settings.findById(userId)
                .map(UserSettings::getVisibility)
                .orElse(ProfileVisibility.PUBLIC) == ProfileVisibility.PRIVATE;
    }
}
