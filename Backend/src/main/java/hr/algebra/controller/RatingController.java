package hr.algebra.controller;

import hr.algebra.dto.CreateRatingRequest;
import hr.algebra.dto.RatingResponse;
import hr.algebra.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms/{roomId}/ratings")
public class RatingController {

    private final RatingService ratings;

    public RatingController(RatingService ratings) { this.ratings = ratings; }

    @PostMapping
    public ResponseEntity<RatingResponse> rate(@PathVariable Long roomId, @Valid @RequestBody CreateRatingRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ratings.rate(roomId, r));
    }
}
