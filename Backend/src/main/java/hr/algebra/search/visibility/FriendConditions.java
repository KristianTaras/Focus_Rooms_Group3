package hr.algebra.search.visibility;

import hr.algebra.model.Friendship;
import hr.algebra.model.FriendshipStatus;
import hr.algebra.model.User;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

// "The user is a friend of the viewer": an ACCEPTED friendship in either direction
final class FriendConditions {

    private FriendConditions() {}

    static Specification<User> friendsWith(Long viewerId) {
        return (user, query, cb) -> {
            Subquery<Long> sub = query.subquery(Long.class);
            Root<Friendship> friendship = sub.from(Friendship.class);
            sub.select(friendship.<Long>get("id")).where(
                    cb.equal(friendship.get("status"), FriendshipStatus.ACCEPTED),
                    cb.or(
                            cb.and(cb.equal(friendship.get("requester").get("id"), viewerId),
                                    cb.equal(friendship.get("addressee").get("id"), user.get("id"))),
                            cb.and(cb.equal(friendship.get("addressee").get("id"), viewerId),
                                    cb.equal(friendship.get("requester").get("id"), user.get("id")))));
            return cb.exists(sub);
        };
    }
}
