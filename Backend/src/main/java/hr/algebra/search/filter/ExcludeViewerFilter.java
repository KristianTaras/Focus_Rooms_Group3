package hr.algebra.search.filter;

import hr.algebra.model.User;
import hr.algebra.search.UserSearchCriteria;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// The person who is searching never sees themselves in the results
@Component
public class ExcludeViewerFilter implements UserSearchFilter {

    @Override
    public boolean appliesTo(UserSearchCriteria criteria) {
        return criteria.viewerId() != null;
    }

    @Override
    public Specification<User> toSpecification(UserSearchCriteria criteria) {
        Long viewerId = criteria.viewerId();
        return (user, query, cb) -> cb.notEqual(user.get("id"), viewerId);
    }
}
