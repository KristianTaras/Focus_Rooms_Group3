package hr.algebra.controller;

import hr.algebra.account.AccountFacade;
import hr.algebra.dto.AccountPasswordRequest;
import hr.algebra.dto.AccountStatusResponse;
import hr.algebra.dto.ReactivateRequest;
import hr.algebra.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Talks only to AccountFacade (Facade pattern), never to the subsystems behind it
@RestController
public class AccountController {

    private final AccountFacade accounts;

    public AccountController(AccountFacade accounts) { this.accounts = accounts; }

    @GetMapping("/api/users/{userId}/account")
    public AccountStatusResponse status(@PathVariable Long userId) {
        return accounts.status(userId);
    }

    @PostMapping("/api/users/{userId}/account/deactivate")
    public AccountStatusResponse deactivate(@PathVariable Long userId,
                                            @Valid @RequestBody AccountPasswordRequest request) {
        return accounts.deactivate(userId, request.password());
    }

    @PostMapping("/api/users/{userId}/account/delete")
    public ResponseEntity<Void> delete(@PathVariable Long userId,
                                       @Valid @RequestBody AccountPasswordRequest request) {
        accounts.delete(userId, request.password());
        return ResponseEntity.noContent().build();
    }

    // Under /api/auth because the user is not logged in yet
    @PostMapping("/api/auth/reactivate")
    public UserResponse reactivate(@Valid @RequestBody ReactivateRequest request) {
        return accounts.reactivate(request.email(), request.password());
    }
}
