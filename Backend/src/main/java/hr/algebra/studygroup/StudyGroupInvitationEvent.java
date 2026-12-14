package hr.algebra.studygroup;

import hr.algebra.dto.StudyGroupInvitationResponse;

// notifyUserId: who gets the notification (the recipient for RECEIVED, the sender for ACCEPTED)
public record StudyGroupInvitationEvent(Long notifyUserId, String type, StudyGroupInvitationResponse invitation) {}
