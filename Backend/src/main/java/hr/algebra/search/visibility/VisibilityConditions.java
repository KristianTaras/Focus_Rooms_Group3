package hr.algebra.search.visibility;

import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

// "The user's profile has this visibility".
// Users who never changed the setting have no user_settings row – they count as PUBLIC (same as VisibilityService).
final class VisibilityConditions {

    static final ProfileVisibility DEFAULT = ProfileVisibility.PUBLIC;

    private VisibilityConditions() {}

    static Specification<User> hasVisibility(ProfileVisibility visibility) {
        return (user, query, cb) -> {
            Subquery<Long> chosen = query.subquery(Long.class);
            Root<UserSettings> settings = chosen.from(UserSettings.class);
            chosen.select(settings.<Long>get("id"))
                    .where(cb.equal(settings.get("id"), user.get("id")),
                            cb.equal(settings.get("visibility"), visibility));
            Predicate explicitlyChosen = cb.exists(chosen);

            if (visibility != DEFAULT) {
                return explicitlyChosen;
            }

            Subquery<Long> anySetting = query.subquery(Long.class);
            Root<UserSettings> any = anySetting.from(UserSettings.class);
            anySetting.select(any.<Long>get("id")).where(cb.equal(any.get("id"), user.get("id")));
            return cb.or(explicitlyChosen, cb.not(cb.exists(anySetting)));
        };
    }
}
