package hr.algebra.controller;

import hr.algebra.dto.ProfileRequest;
import hr.algebra.dto.ProfileResponse;
import hr.algebra.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{userId}/profile")
public class ProfileController {

    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) { this.profiles = profiles; }

    @GetMapping
    public ProfileResponse get(@PathVariable Long userId) {
        return profiles.get(userId);
    }

    @PutMapping
    public ProfileResponse save(@PathVariable Long userId, @Valid @RequestBody ProfileRequest request) {
        return profiles.save(userId, request);
    }
}
