package hr.algebra.account;

import hr.algebra.dto.AccountStatusResponse;
import hr.algebra.dto.UserResponse;
import hr.algebra.exception.AccountStateException;
import hr.algebra.exception.InvalidCredentialsException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.AccountStatus;
import hr.algebra.model.User;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// #Design pattern: Facade (structural) - Tino
// Problem: deleting an account touches many parts of the system: password check, the user row,
//   friendships, profile, profile image, settings, ratings and invitations.
// Solution: the controller calls one simple method (deactivate, reactivate, delete) and this class
//   hides the subsystems behind it (PasswordVerifier, AccountClosure subclasses and, through the
//   published event, the cleanup listeners). Everything runs in one transaction, so the data is
//   either fully cleaned up or not changed at all.
@Service
public class AccountFacade {

    private final UserRepository users;
    private final PasswordVerifier passwords;
    private final DeactivationClosure deactivation;
    private final DeletionClosure deletion;

    public AccountFacade(UserRepository users, PasswordVerifier passwords,
                         DeactivationClosure deactivation, DeletionClosure deletion) {
        this.users = users;
        this.passwords = passwords;
        this.deactivation = deactivation;
        this.deletion = deletion;
    }

    @Transactional(readOnly = true)
    public AccountStatusResponse status(Long userId) {
        User user = findUsable(userId);
        return new AccountStatusResponse(user.getId(), user.getStatus());
    }

    @Transactional
    public AccountStatusResponse deactivate(Long userId, String password) {
        User user = findUsable(userId);
        passwords.verify(user, password);
        deactivation.close(user);
        return new AccountStatusResponse(user.getId(), user.getStatus());
    }

    @Transactional
    public void delete(Long userId, String password) {
        User user = findUsable(userId);
        passwords.verify(user, password);
        deletion.close(user);
    }

    // Login data is checked the same way as at login, then the account becomes active again
    @Transactional
    public UserResponse reactivate(String email, String password) {
        User user = users.findByEmail(email.trim().toLowerCase()).orElseThrow(InvalidCredentialsException::new);
        if (user.getStatus() == AccountStatus.DELETED) {
            throw new InvalidCredentialsException();
        }
        try {
            passwords.verify(user, password);
        } catch (RuntimeException e) {
            throw new InvalidCredentialsException();
        }
        try {
            user.reactivate();
        } catch (IllegalStateException e) {
            throw new AccountStateException(e.getMessage());
        }
        return UserResponse.from(user);
    }

    // A deleted account behaves as if it does not exist
    private User findUsable(Long userId) {
        User user = users.findById(userId).orElseThrow(UserNotFoundException::new);
        if (user.getStatus() == AccountStatus.DELETED) {
            throw new UserNotFoundException();
        }
        return user;
    }
}
