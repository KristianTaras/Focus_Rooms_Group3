package hr.algebra.account;

import hr.algebra.exception.WrongPasswordException;
import hr.algebra.model.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Confirms that the user typed their own password before a dangerous action
@Component
public class PasswordVerifier {

    private final PasswordEncoder encoder;

    public PasswordVerifier(PasswordEncoder encoder) { this.encoder = encoder; }

    public void verify(User user, String rawPassword) {
        if (rawPassword == null || !encoder.matches(rawPassword, user.getPasswordHash())) {
            throw new WrongPasswordException();
        }
    }
}
