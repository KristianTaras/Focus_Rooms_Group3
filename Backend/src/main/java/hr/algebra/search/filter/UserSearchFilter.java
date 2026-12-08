package hr.algebra.search.filter;

import hr.algebra.model.User;
import hr.algebra.search.UserSearchCriteria;
import org.springframework.data.jpa.domain.Specification;

// O (Open/Closed): every filter is its own class. Spring collects all of them into a list,
// so a new filter is added by writing a new @Component – UserSearchService does not change.
public interface UserSearchFilter {

    // Whether the user asked for this filter (e.g. the year filter applies only when a year is given)
    boolean appliesTo(UserSearchCriteria criteria);

    Specification<User> toSpecification(UserSearchCriteria criteria);
}
