package hr.algebra.controller;

import hr.algebra.dto.FriendRelationResponse;
import hr.algebra.dto.FriendResponse;
import hr.algebra.friend.FriendQueryService;
import hr.algebra.friend.FriendRemovalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users/{userId}/friends")
public class FriendController {

    private final FriendQueryService queries;
    private final FriendRemovalService removals;

    public FriendController(FriendQueryService queries, FriendRemovalService removals) {
        this.queries = queries;
        this.removals = removals;
    }

    @GetMapping
    public List<FriendResponse> friends(@PathVariable Long userId) {
        return queries.friends(userId);
    }

    @GetMapping("/{otherUserId}/relation")
    public FriendRelationResponse relation(@PathVariable Long userId, @PathVariable Long otherUserId) {
        return queries.relation(userId, otherUserId);
    }

    // Removes the friendship for both users (G3FR-366)
    @DeleteMapping("/{friendId}")
    public ResponseEntity<Void> remove(@PathVariable Long userId, @PathVariable Long friendId) {
        removals.remove(userId, friendId);
        return ResponseEntity.noContent().build();
    }
}
