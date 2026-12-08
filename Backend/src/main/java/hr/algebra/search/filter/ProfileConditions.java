package hr.algebra.search.filter;

import hr.algebra.model.Profile;
import hr.algebra.model.User;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

// Helper for filters on profile data: "the user has a profile that matches the condition".
// The profile is in its own table (same id as the user), so it is checked with an EXISTS subquery.
final class ProfileConditions {

    @FunctionalInterface
    interface ProfileCondition {
        Predicate toPredicate(Root<Profile> profile, CriteriaBuilder cb);
    }

    private ProfileConditions() {}

    static Specification<User> profileMatches(ProfileCondition condition) {
        return (user, query, cb) -> {
            Subquery<Long> sub = query.subquery(Long.class);
            Root<Profile> profile = sub.from(Profile.class);
            sub.select(profile.<Long>get("id"))
                    .where(cb.equal(profile.get("id"), user.get("id")), condition.toPredicate(profile, cb));
            return cb.exists(sub);
        };
    }
}
