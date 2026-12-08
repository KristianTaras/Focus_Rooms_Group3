package hr.algebra.search;

import hr.algebra.dto.UserSearchPage;

// D (Dependency Inversion): the controller depends on this abstraction, not on UserSearchService
public interface UserSearch {

    UserSearchPage search(UserSearchCriteria criteria);
}
