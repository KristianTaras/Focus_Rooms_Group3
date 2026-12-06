package hr.algebra.controller;

import hr.algebra.dto.VisibilityRequest;
import hr.algebra.dto.VisibilityResponse;
import hr.algebra.service.VisibilityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{userId}/visibility")
public class VisibilityController {

    private final VisibilityService visibility;

    public VisibilityController(VisibilityService visibility) { this.visibility = visibility; }

    @GetMapping
    public VisibilityResponse get(@PathVariable Long userId) {
        return visibility.get(userId);
    }

    @PutMapping
    public VisibilityResponse set(@PathVariable Long userId, @Valid @RequestBody VisibilityRequest request) {
        return visibility.set(userId, request.visibility());
    }
}
