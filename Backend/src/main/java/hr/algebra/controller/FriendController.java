package hr.algebra.controller;

import hr.algebra.dto.FriendRelationResponse;
import hr.algebra.dto.FriendResponse;
import hr.algebra.friend.FriendQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users/{userId}/friends")
public class FriendController {

    private final FriendQueryService queries;

    public FriendController(FriendQueryService queries) { this.queries = queries; }

    @GetMapping
    public List<FriendResponse> friends(@PathVariable Long userId) {
        return queries.friends(userId);
    }

    @GetMapping("/{otherUserId}/relation")
    public FriendRelationResponse relation(@PathVariable Long userId, @PathVariable Long otherUserId) {
        return queries.relation(userId, otherUserId);
    }
}
