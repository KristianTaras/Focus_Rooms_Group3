package hr.algebra.service;

import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.ProfileImage;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileImageRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

// Stores avatars in the profile_images table (implements both small interfaces)
@Component
public class DatabaseAvatarStorage implements AvatarReader, AvatarWriter {

    private final ProfileImageRepository images;
    private final UserRepository users;
    private final Clock clock;

    public DatabaseAvatarStorage(ProfileImageRepository images, UserRepository users, Clock clock) {
        this.images = images;
        this.users = users;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoredAvatar> find(Long userId) {
        return images.findById(userId).map(DatabaseAvatarStorage::toStored);
    }

    @Override
    @Transactional
    public StoredAvatar save(Long userId, String contentType, byte[] data) {
        User user = users.findById(userId).orElseThrow(UserNotFoundException::new);
        ProfileImage image = images.findById(userId).orElseGet(() -> {
            ProfileImage i = new ProfileImage();
            i.setUser(user);
            return i;
        });
        image.setContentType(contentType);
        image.setData(data);
        image.setUpdatedAt(clock.instant());
        return toStored(images.save(image));
    }

    @Override
    @Transactional
    public void delete(Long userId) {
        images.deleteById(userId);
    }

    private static StoredAvatar toStored(ProfileImage image) {
        return new StoredAvatar(image.getId(), image.getContentType(), image.getData(), image.getUpdatedAt());
    }
}
