package hr.algebra.search.filter;

import hr.algebra.model.User;
import hr.algebra.search.UserSearchCriteria;
import jakarta.persistence.criteria.Expression;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.Locale;

// Text from the search field: matches username, first name, last name or "first last" (case-insensitive)
@Component
public class TextQueryFilter implements UserSearchFilter {

    private static final char ESCAPE = '\\';

    @Override
    public boolean appliesTo(UserSearchCriteria criteria) {
        return criteria.query() != null;
    }

    @Override
    public Specification<User> toSpecification(UserSearchCriteria criteria) {
        String pattern = "%" + escape(criteria.query().toLowerCase(Locale.ROOT)) + "%";

        Specification<User> byUsername = (user, query, cb) ->
                cb.like(cb.lower(user.<String>get("username")), pattern, ESCAPE);

        Specification<User> byName = ProfileConditions.profileMatches((profile, cb) -> {
            Expression<String> first = cb.lower(profile.<String>get("firstName"));
            Expression<String> last = cb.lower(profile.<String>get("lastName"));
            Expression<String> full = cb.concat(cb.concat(first, " "), last);
            return cb.or(
                    cb.like(first, pattern, ESCAPE),
                    cb.like(last, pattern, ESCAPE),
                    cb.like(full, pattern, ESCAPE));
        });

        return byUsername.or(byName);
    }

    // % and _ typed by the user are searched literally, not as wildcards
    static String escape(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
