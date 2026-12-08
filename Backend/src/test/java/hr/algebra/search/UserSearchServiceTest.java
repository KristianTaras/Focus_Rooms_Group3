package hr.algebra.search;

import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.UserRepository;
import hr.algebra.search.filter.UserSearchFilter;
import hr.algebra.search.visibility.ProfileAccessPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Unit tests (G3FR-365) without a database: because UserSearchService depends only on
// interfaces (Dependency Inversion), fake filters, policies and page source can be passed in.
class UserSearchServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final ProfileRepository profiles = mock(ProfileRepository.class);
    private final UserSearchResultMapper mapper = new UserSearchResultMapper(profiles);

    // Records which filters were asked for a specification
    private static final class RecordingFilter implements UserSearchFilter {
        private final String name;
        private final boolean applies;
        private final List<String> used;

        RecordingFilter(String name, boolean applies, List<String> used) {
            this.name = name;
            this.applies = applies;
            this.used = used;
        }

        @Override
        public boolean appliesTo(UserSearchCriteria criteria) {
            return applies;
        }

        @Override
        public Specification<User> toSpecification(UserSearchCriteria criteria) {
            used.add(name);
            return (root, query, cb) -> cb.conjunction();
        }
    }

    private static ProfileAccessPolicy policy(ProfileVisibility visibility, List<Long> askedFor) {
        return new ProfileAccessPolicy() {
            @Override
            public ProfileVisibility visibility() {
                return visibility;
            }

            @Override
            public Specification<User> visibleTo(Long viewerId) {
                askedFor.add(viewerId);
                return (root, query, cb) -> cb.conjunction();
            }
        };
    }

    private static User user(long id, String username) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        return u;
    }

    @Test
    void usesOnlyTheFiltersThatApplyAndAsksEveryPolicy() {
        when(users.existsById(1L)).thenReturn(true);
        List<String> usedFilters = new ArrayList<>();
        List<Long> askedPolicies = new ArrayList<>();
        UserPageSource pages = (spec, pageable) -> new PageImpl<>(List.of(), pageable, 0);

        UserSearchService service = new UserSearchService(
                List.of(new RecordingFilter("text", true, usedFilters),
                        new RecordingFilter("year", false, usedFilters),
                        new RecordingFilter("subject", true, usedFilters)),
                List.of(policy(ProfileVisibility.PUBLIC, askedPolicies),
                        policy(ProfileVisibility.PRIVATE, askedPolicies)),
                pages, mapper, users);

        service.search(UserSearchCriteria.of(1L, "ana", null, null, null, 0, 10));

        assertThat(usedFilters).containsExactly("text", "subject");
        assertThat(askedPolicies).containsExactly(1L, 1L);
    }

    @Test
    void passesPageAndSizeToThePageSourceAndMapsTheResult() {
        when(users.existsById(1L)).thenReturn(true);
        when(profiles.findAllById(List.of(7L))).thenReturn(List.of());
        AtomicReference<Pageable> requested = new AtomicReference<>();
        UserPageSource pages = (spec, pageable) -> {
            requested.set(pageable);
            Page<User> page = new PageImpl<>(List.of(user(7L, "ana")), pageable, 21);
            return page;
        };

        UserSearchService service = new UserSearchService(List.of(), List.of(), pages, mapper, users);
        var result = service.search(UserSearchCriteria.of(1L, null, null, null, null, 2, 10));

        assertThat(requested.get().getPageNumber()).isEqualTo(2);
        assertThat(requested.get().getPageSize()).isEqualTo(10);
        assertThat(result.results()).extracting("username").containsExactly("ana");
        assertThat(result.totalResults()).isEqualTo(21);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    void unknownViewerIsRejectedBeforeSearching() {
        when(users.existsById(99L)).thenReturn(false);
        UserPageSource pages = (spec, pageable) -> {
            throw new AssertionError("must not search");
        };

        UserSearchService service = new UserSearchService(List.of(), List.of(), pages, mapper, users);

        assertThatThrownBy(() -> service.search(UserSearchCriteria.of(99L, null, null, null, null, 0, 10)))
                .isInstanceOf(UserNotFoundException.class);
    }
}
