package hr.algebra.search;

import hr.algebra.dto.UserSearchPage;
import hr.algebra.dto.UserSearchResult;
import hr.algebra.model.Profile;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// S (Single Responsibility): only turns a page of users into the response the frontend gets.
// Profiles for the whole page are loaded with one query (not one query per user).
@Component
public class UserSearchResultMapper {

    private final ProfileRepository profiles;

    public UserSearchResultMapper(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    public UserSearchPage toPage(Page<User> users) {
        List<Long> ids = users.getContent().stream().map(User::getId).toList();
        Map<Long, Profile> profileById = profiles.findAllById(ids).stream()
                .collect(Collectors.toMap(Profile::getId, Function.identity()));

        List<UserSearchResult> results = users.getContent().stream()
                .map(user -> toResult(user, profileById.get(user.getId())))
                .toList();

        return new UserSearchPage(results, users.getNumber(), users.getSize(),
                users.getTotalElements(), users.getTotalPages());
    }

    private static UserSearchResult toResult(User user, Profile profile) {
        if (profile == null) {
            return new UserSearchResult(user.getId(), user.getUsername(), null, null, null, null);
        }
        return new UserSearchResult(user.getId(), user.getUsername(), profile.getFirstName(),
                profile.getLastName(), profile.getStudyProgram(), profile.getStudyYear());
    }
}
