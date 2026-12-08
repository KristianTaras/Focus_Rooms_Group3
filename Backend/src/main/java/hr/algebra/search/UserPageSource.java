package hr.algebra.search;

import hr.algebra.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

// I (Interface Segregation): search needs exactly one operation – "give me one page of users".
// It does not depend on a whole repository with save, delete, count...
// D (Dependency Inversion): UserSearchService depends on this interface; the JPA implementation is injected.
@FunctionalInterface
public interface UserPageSource {

    Page<User> findPage(Specification<User> specification, Pageable pageable);
}
