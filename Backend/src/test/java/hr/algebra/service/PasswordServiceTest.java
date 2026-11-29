package hr.algebra.service;

import hr.algebra.dto.ChangePasswordRequest;
import hr.algebra.exception.SamePasswordException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.exception.WrongPasswordException;
import hr.algebra.model.User;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordServiceTest {

    @Mock private UserRepository users;
    @Mock private PasswordEncoder encoder;

    @InjectMocks private PasswordService service;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setEmail("emma.wilson@example.com");
        user.setUsername("emma_w");
        user.setPasswordHash("old-hash");
    }

    @Test
    void change_storesHashOfNewPassword() {
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(encoder.matches("Sunflower#482", "old-hash")).thenReturn(true);
        when(encoder.encode("Maple!Leaf93")).thenReturn("new-hash");

        service.change(7L, new ChangePasswordRequest("Sunflower#482", "Maple!Leaf93"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(users).save(user);
    }

    @Test
    void change_withWrongCurrentPassword_throwsAndKeepsOldHash() {
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(encoder.matches("WrongPass#1", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> service.change(7L, new ChangePasswordRequest("WrongPass#1", "Maple!Leaf93")))
                .isInstanceOf(WrongPasswordException.class);
        assertThat(user.getPasswordHash()).isEqualTo("old-hash");
        verify(users, never()).save(any());
    }

    @Test
    void change_toSamePassword_throws() {
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(encoder.matches("Sunflower#482", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> service.change(7L, new ChangePasswordRequest("Sunflower#482", "Sunflower#482")))
                .isInstanceOf(SamePasswordException.class);
        verify(users, never()).save(any());
    }

    @Test
    void change_forUnknownUser_throws() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.change(99L, new ChangePasswordRequest("Sunflower#482", "Maple!Leaf93")))
                .isInstanceOf(UserNotFoundException.class);
    }
}
