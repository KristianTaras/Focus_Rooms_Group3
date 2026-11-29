package hr.algebra.config;

import java.security.Principal;

// Authenticated WebSocket user; the name is the user id
public class StompPrincipal implements Principal {

    private final Long userId;

    public StompPrincipal(Long userId) { this.userId = userId; }

    public Long getUserId() { return userId; }

    @Override
    public String getName() { return String.valueOf(userId); }
}
