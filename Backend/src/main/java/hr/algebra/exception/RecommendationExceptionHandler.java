package hr.algebra.exception;

import hr.algebra.controller.RecommendationController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = RecommendationController.class)
public class RecommendationExceptionHandler {

    @ExceptionHandler(UnknownRecommendationBasisException.class)
    public ResponseEntity<Map<String, String>> unknownBasis(UnknownRecommendationBasisException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }
}
