package hr.algebra.exception;

// ?basis= is not one of the strategies (400)
public class UnknownRecommendationBasisException extends RuntimeException {
    public UnknownRecommendationBasisException() {
        super("Unknown recommendation basis");
    }
}
