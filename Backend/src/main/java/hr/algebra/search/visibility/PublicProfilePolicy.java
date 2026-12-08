package hr.algebra.search.visibility;

import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// PUBLIC: "Drugi korisnici te mogu pronaći" – everyone can find these users
@Component
public class PublicProfilePolicy implements ProfileAccessPolicy {

    @Override
    public ProfileVisibility visibility() {
        return ProfileVisibility.PUBLIC;
    }

    @Override
    public Specification<User> visibleTo(Long viewerId) {
        return VisibilityConditions.hasVisibility(ProfileVisibility.PUBLIC);
    }
}
