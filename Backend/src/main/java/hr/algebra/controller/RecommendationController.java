package hr.algebra.controller;

import hr.algebra.dto.RecommendationResponse;
import hr.algebra.recommendation.RecommendationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// GET /api/users/{userId}/recommendations?basis=subjects|program|friends&limit=5 (G3FR-369)
@RestController
@RequestMapping("/api/users/{userId}/recommendations")
public class RecommendationController {

    private final RecommendationService recommendations;

    public RecommendationController(RecommendationService recommendations) {
        this.recommendations = recommendations;
    }

    @GetMapping
    public List<RecommendationResponse> recommend(@PathVariable Long userId,
                                                  @RequestParam(defaultValue = "subjects") String basis,
                                                  @RequestParam(required = false) Integer limit) {
        return recommendations.recommend(userId, basis, limit);
    }
}
