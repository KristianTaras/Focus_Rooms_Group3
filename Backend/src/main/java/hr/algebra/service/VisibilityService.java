package hr.algebra.service;

import hr.algebra.dto.VisibilityResponse;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import hr.algebra.repository.UserRepository;
import hr.algebra.repository.UserSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VisibilityService {

    private final UserSettingsRepository settings;
    private final UserRepository users;

    public VisibilityService(UserSettingsRepository settings, UserRepository users) {
        this.settings = settings;
        this.users = users;
    }

    // Users who never changed the setting are PUBLIC
    @Transactional(readOnly = true)
    public VisibilityResponse get(Long userId) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
        ProfileVisibility visibility = settings.findById(userId)
                .map(UserSettings::getVisibility)
                .orElse(ProfileVisibility.PUBLIC);
        return new VisibilityResponse(userId, visibility);
    }

    @Transactional
    public VisibilityResponse set(Long userId, ProfileVisibility visibility) {
        User user = users.findById(userId).orElseThrow(UserNotFoundException::new);
        UserSettings s = settings.findById(userId).orElseGet(() -> {
            UserSettings created = new UserSettings();
            created.setUser(user);
            return created;
        });
        s.setVisibility(visibility);
        settings.save(s);
        return new VisibilityResponse(userId, visibility);
    }
}
