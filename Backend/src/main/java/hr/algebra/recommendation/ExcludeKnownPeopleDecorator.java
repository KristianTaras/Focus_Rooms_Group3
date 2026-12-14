package hr.algebra.recommendation;

import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.StudyGroupInvitationRepository;

// Leaves out yourself, people you are already connected with (friends or a friend request in any
// state) and people you have already exchanged a study group invitation with (pending, accepted
// or rejected) – they are no longer "people you may know
public class ExcludeKnownPeopleDecorator extends RecommendationDecorator {

    private final FriendshipRepository friendships;
    private final StudyGroupInvitationRepository invitations;

    public ExcludeKnownPeopleDecorator(RecommendationStrategy inner, FriendshipRepository friendships,
                                       StudyGroupInvitationRepository invitations) {
        super(inner);
        this.friendships = friendships;
        this.invitations = invitations;
    }

    @Override
    protected boolean keep(Long userId, Long candidateId) {
        return !candidateId.equals(userId)
                && friendships.findBetween(userId, candidateId).isEmpty()
                && !invitations.existsBetween(userId, candidateId);
    }
}
