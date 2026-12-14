package hr.algebra.recommendation;

import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import hr.algebra.repository.UserRepository;
import hr.algebra.repository.UserSettingsRepository;

// Leaves out deactivated or deleted accounts (G3FR-363) and private profiles (US-12)
public class VisibleActiveUsersDecorator extends RecommendationDecorator {

    private final UserRepository users;
    private final UserSettingsRepository settings;

    public VisibleActiveUsersDecorator(RecommendationStrategy inner, UserRepository users,
                                       UserSettingsRepository settings) {
        super(inner);
        this.users = users;
        this.settings = settings;
    }

    @Override
    protected boolean keep(Long userId, Long candidateId) {
        boolean active = users.findById(candidateId).map(User::isActive).orElse(false);
        boolean isPrivate = settings.findById(candidateId)
                .map(UserSettings::getVisibility)
                .orElse(ProfileVisibility.PUBLIC) == ProfileVisibility.PRIVATE;
        return active && !isPrivate;
    }
}
