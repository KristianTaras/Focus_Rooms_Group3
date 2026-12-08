package hr.algebra.search;

import hr.algebra.model.User;
import hr.algebra.repository.UserSearchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// The only class that knows search results come from the database (JPA)
@Component
public class JpaUserPageSource implements UserPageSource {

    private final UserSearchRepository repository;

    public JpaUserPageSource(UserSearchRepository repository) {
        this.repository = repository;
    }

    @Override
    public Page<User> findPage(Specification<User> specification, Pageable pageable) {
        return repository.findAll(specification, pageable);
    }
}
