package hr.algebra.service;

import hr.algebra.dto.AvatarResponse;
import hr.algebra.exception.AvatarNotFoundException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.image.ImageValidator;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class AvatarService {

    private final AvatarReader reader;
    private final AvatarWriter writer;
    private final ImageValidator validator;
    private final UserRepository users;

    // #Primjena D - Dependency inversion principle
    // The service depends on the AvatarReader/AvatarWriter abstractions, not on the database class.
    // Spring injects DatabaseAvatarStorage; tests (or later e.g. file/cloud storage) can pass another
    // implementation without changing this class.
    public AvatarService(AvatarReader reader, AvatarWriter writer, ImageValidator validator, UserRepository users) {
        this.reader = reader;
        this.writer = writer;
        this.validator = validator;
        this.users = users;
    }

    public AvatarResponse upload(Long userId, byte[] bytes) {
        requireUser(userId);
        String contentType = validator.validate(bytes);
        return AvatarResponse.from(writer.save(userId, contentType, bytes));
    }

    public StoredAvatar get(Long userId) {
        return reader.find(userId).orElseThrow(AvatarNotFoundException::new);
    }

    public void delete(Long userId) {
        requireUser(userId);
        if (reader.find(userId).isEmpty()) {
            throw new AvatarNotFoundException();
        }
        writer.delete(userId);
    }

    private void requireUser(Long userId) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
    }
}
