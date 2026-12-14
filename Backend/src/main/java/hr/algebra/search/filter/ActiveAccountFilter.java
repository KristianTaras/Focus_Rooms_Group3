package hr.algebra.search.filter;

import hr.algebra.model.AccountStatus;
import hr.algebra.model.User;
import hr.algebra.search.UserSearchCriteria;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// G3FR-363: deactivated and deleted accounts never appear in search (new filter, search service unchanged)
@Component
public class ActiveAccountFilter implements UserSearchFilter {

    @Override
    public boolean appliesTo(UserSearchCriteria criteria) {
        return true;
    }

    @Override
    public Specification<User> toSpecification(UserSearchCriteria criteria) {
        return (user, query, cb) -> cb.equal(user.get("status"), AccountStatus.ACTIVE);
    }
}
