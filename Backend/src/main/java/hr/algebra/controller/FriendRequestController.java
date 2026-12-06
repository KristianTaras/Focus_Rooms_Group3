package hr.algebra.controller;

import hr.algebra.dto.FriendRequestResponse;
import hr.algebra.dto.SendFriendRequest;
import hr.algebra.friend.FriendQueryService;
import hr.algebra.friend.FriendRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// {userId} is the current user (until token authentication exists)
@RestController
@RequestMapping("/api/users/{userId}/friend-requests")
public class FriendRequestController {

    private final FriendRequestService requests;
    private final FriendQueryService queries;

    public FriendRequestController(FriendRequestService requests, FriendQueryService queries) {
        this.requests = requests;
        this.queries = queries;
    }

    @PostMapping
    public ResponseEntity<FriendRequestResponse> send(@PathVariable Long userId,
                                                      @Valid @RequestBody SendFriendRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requests.send(userId, body.addresseeId()));
    }

    @GetMapping("/received")
    public List<FriendRequestResponse> received(@PathVariable Long userId) {
        return queries.received(userId);
    }

    @GetMapping("/sent")
    public List<FriendRequestResponse> sent(@PathVariable Long userId) {
        return queries.sent(userId);
    }

    @PostMapping("/{requestId}/accept")
    public FriendRequestResponse accept(@PathVariable Long userId, @PathVariable Long requestId) {
        return requests.accept(userId, requestId);
    }

    @PostMapping("/{requestId}/reject")
    public FriendRequestResponse reject(@PathVariable Long userId, @PathVariable Long requestId) {
        return requests.reject(userId, requestId);
    }
}
