package hr.algebra.exception;

// The account is not in a state that allows this action, e.g. reactivating an active account (409)
public class AccountStateException extends RuntimeException {
    public AccountStateException(String message) {
        super(message);
    }
}
