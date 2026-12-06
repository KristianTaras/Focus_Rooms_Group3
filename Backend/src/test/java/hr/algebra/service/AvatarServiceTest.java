package hr.algebra.service;

import hr.algebra.dto.AvatarResponse;
import hr.algebra.exception.AvatarNotFoundException;
import hr.algebra.exception.InvalidImageException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.image.GifFormat;
import hr.algebra.image.ImageValidator;
import hr.algebra.image.JpegFormat;
import hr.algebra.image.PngFormat;
import hr.algebra.image.TestImages;
import hr.algebra.image.WebpFormat;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Uses an in-memory storage instead of the database: possible because AvatarService
// depends on the AvatarReader/AvatarWriter interfaces (dependency inversion)
class AvatarServiceTest {

    static class InMemoryAvatarStorage implements AvatarReader, AvatarWriter {
        final Map<Long, StoredAvatar> avatars = new HashMap<>();

        @Override
        public Optional<StoredAvatar> find(Long userId) { return Optional.ofNullable(avatars.get(userId)); }

        @Override
        public StoredAvatar save(Long userId, String contentType, byte[] data) {
            StoredAvatar avatar = new StoredAvatar(userId, contentType, data, Instant.parse("2026-12-06T18:00:00Z"));
            avatars.put(userId, avatar);
            return avatar;
        }

        @Override
        public void delete(Long userId) { avatars.remove(userId); }
    }

    private final InMemoryAvatarStorage storage = new InMemoryAvatarStorage();
    private final UserRepository users = mock(UserRepository.class);
    private final ImageValidator validator = new ImageValidator(
            List.of(new PngFormat(), new JpegFormat(), new GifFormat(), new WebpFormat()));
    private final AvatarService service = new AvatarService(storage, storage, validator, users);

    @BeforeEach
    void setUp() {
        when(users.existsById(7L)).thenReturn(true);
    }

    @Test
    void upload_storesImageWithDetectedType() {
        AvatarResponse response = service.upload(7L, TestImages.jpeg());

        assertThat(response.contentType()).isEqualTo("image/jpeg");
        assertThat(response.url()).startsWith("/api/users/7/avatar?v=");
        assertThat(service.get(7L).data()).isEqualTo(TestImages.jpeg());
    }

    @Test
    void upload_invalidFile_storesNothing() {
        assertThatThrownBy(() -> service.upload(7L, TestImages.text())).isInstanceOf(InvalidImageException.class);
        assertThat(storage.avatars).isEmpty();
    }

    @Test
    void upload_forUnknownUser_isRejected() {
        assertThatThrownBy(() -> service.upload(99L, TestImages.png())).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void delete_removesAvatar() {
        service.upload(7L, TestImages.png());

        service.delete(7L);

        assertThatThrownBy(() -> service.get(7L)).isInstanceOf(AvatarNotFoundException.class);
    }

    @Test
    void delete_withoutAvatar_isRejected() {
        assertThatThrownBy(() -> service.delete(7L)).isInstanceOf(AvatarNotFoundException.class);
    }
}
