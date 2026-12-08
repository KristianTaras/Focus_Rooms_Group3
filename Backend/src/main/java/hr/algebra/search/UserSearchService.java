package hr.algebra.search;

import hr.algebra.dto.UserSearchPage;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.User;
import hr.algebra.repository.UserRepository;
import hr.algebra.search.filter.UserSearchFilter;
import hr.algebra.search.visibility.ProfileAccessPolicy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// User search with filters and pagination (G3FR-365).
// S (Single Responsibility): only puts a search together – it does not know how any single
//   filter, visibility rule, database query or response mapping works.
// D (Dependency Inversion): everything is received through the constructor as abstractions
//   (lists of interfaces, UserPageSource); Spring injects the implementations.
@Service
@Transactional(readOnly = true)
public class UserSearchService implements UserSearch {

    private static final Sort ORDER = Sort.by(Sort.Order.asc("username").ignoreCase(), Sort.Order.asc("id"));

    private final List<UserSearchFilter> filters;
    private final List<ProfileAccessPolicy> policies;
    private final UserPageSource pages;
    private final UserSearchResultMapper mapper;
    private final UserRepository users;

    public UserSearchService(List<UserSearchFilter> filters,
                             List<ProfileAccessPolicy> policies,
                             UserPageSource pages,
                             UserSearchResultMapper mapper,
                             UserRepository users) {
        this.filters = filters;
        this.policies = policies;
        this.pages = pages;
        this.mapper = mapper;
        this.users = users;
    }

    @Override
    public UserSearchPage search(UserSearchCriteria criteria) {
        if (criteria.viewerId() == null || !users.existsById(criteria.viewerId())) {
            throw new UserNotFoundException();
        }

        Specification<User> specification = visibleTo(criteria.viewerId());
        for (UserSearchFilter filter : filters) {
            if (filter.appliesTo(criteria)) {
                specification = specification.and(filter.toSpecification(criteria));
            }
        }

        Pageable pageable = PageRequest.of(criteria.page(), criteria.size(), ORDER);
        Page<User> page = pages.findPage(specification, pageable);
        return mapper.toPage(page);
    }

    // A user is visible if at least one visibility rule allows it
    private Specification<User> visibleTo(Long viewerId) {
        Specification<User> visible = (user, query, cb) -> cb.disjunction();
        for (ProfileAccessPolicy policy : policies) {
            visible = visible.or(policy.visibleTo(viewerId));
        }
        return visible;
    }
}
