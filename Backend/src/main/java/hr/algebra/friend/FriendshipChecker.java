package hr.algebra.friend;

// I (Interface Segregation): code that only needs to know "are these two users friends?"
// depends on this one method, not on all friend queries and repository operations.
public interface FriendshipChecker {

    boolean areFriends(Long userA, Long userB);
}
