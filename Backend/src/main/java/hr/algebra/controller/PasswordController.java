package hr.algebra.controller;

import hr.algebra.dto.ChangePasswordRequest;
import hr.algebra.service.PasswordService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{userId}/password")
public class PasswordController {

    private final PasswordService passwords;

    public PasswordController(PasswordService passwords) { this.passwords = passwords; }

    @PutMapping
    public ResponseEntity<Void> change(@PathVariable Long userId,
                                       @Valid @RequestBody ChangePasswordRequest request) {
        passwords.change(userId, request);
        return ResponseEntity.noContent().build();
    }
}
