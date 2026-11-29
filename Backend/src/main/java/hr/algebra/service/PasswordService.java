package hr.algebra.service;

import hr.algebra.dto.ChangePasswordRequest;
import hr.algebra.exception.SamePasswordException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.exception.WrongPasswordException;
import hr.algebra.model.User;
import hr.algebra.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public PasswordService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    // Checks the current password, then stores the hash of the new one
    @Transactional
    public void change(Long userId, ChangePasswordRequest r) {
        User user = users.findById(userId).orElseThrow(UserNotFoundException::new);

        if (!encoder.matches(r.currentPassword(), user.getPasswordHash())) {
            throw new WrongPasswordException();
        }
        if (r.currentPassword().equals(r.newPassword())) {
            throw new SamePasswordException();
        }

        user.setPasswordHash(encoder.encode(r.newPassword()));
        users.save(user);
    }
}
