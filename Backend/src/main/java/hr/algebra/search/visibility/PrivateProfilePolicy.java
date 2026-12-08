package hr.algebra.search.visibility;

import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// PRIVATE: only the user's friends can find the profile, everyone else cannot
@Component
public class PrivateProfilePolicy implements ProfileAccessPolicy {

    @Override
    public ProfileVisibility visibility() {
        return ProfileVisibility.PRIVATE;
    }

    @Override
    public Specification<User> visibleTo(Long viewerId) {
        return VisibilityConditions.hasVisibility(ProfileVisibility.PRIVATE)
                .and(FriendConditions.friendsWith(viewerId));
    }
}
