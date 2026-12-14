package hr.algebra.account.cleanup;

import hr.algebra.account.AccountDeletedEvent;
import hr.algebra.repository.ProfileImageRepository;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.UserSettingsRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Observer - Tino (see FriendshipCleanupListener): removes profile, chosen subjects, profile image and settings
@Component
public class ProfileDataCleanupListener {

    private final ProfileRepository profiles;
    private final ProfileImageRepository images;
    private final UserSettingsRepository settings;

    public ProfileDataCleanupListener(ProfileRepository profiles, ProfileImageRepository images,
                                      UserSettingsRepository settings) {
        this.profiles = profiles;
        this.images = images;
        this.settings = settings;
    }

    @EventListener
    public void onAccountDeleted(AccountDeletedEvent event) {
        Long userId = event.userId();
        profiles.findById(userId).ifPresent(profiles::delete);
        images.findById(userId).ifPresent(images::delete);
        settings.findById(userId).ifPresent(settings::delete);
    }
}
