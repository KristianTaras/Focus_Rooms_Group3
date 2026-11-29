package hr.algebra.dto;

import hr.algebra.model.Subject;

public record SubjectResponse(Long id, String name) {
    public static SubjectResponse from(Subject s) {
        return new SubjectResponse(s.getId(), s.getName());
    }
}
