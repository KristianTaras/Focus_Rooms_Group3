package hr.algebra.search.visibility;

import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import org.springframework.data.jpa.domain.Specification;

// One rule per visibility level (US-12).
// L (Liskov Substitution): every implementation keeps the same contract –
//   it returns ONLY users of its own visibility level that the viewer is allowed to find,
//   it never throws and never returns null. UserSearchService can therefore use any policy
//   the same way, without if/instanceof checks.
// O (Open/Closed): a new level (e.g. FRIENDS_ONLY) is a new class, nothing else changes.
public interface ProfileAccessPolicy {

    ProfileVisibility visibility();

    Specification<User> visibleTo(Long viewerId);
}
