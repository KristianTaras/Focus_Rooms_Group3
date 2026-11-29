package hr.algebra.service;

import hr.algebra.dto.SubjectResponse;
import hr.algebra.repository.SubjectRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository subjects;

    public SubjectService(SubjectRepository subjects) { this.subjects = subjects; }

    public List<SubjectResponse> findAll() {
        return subjects.findAll().stream()
                .sorted(Comparator.comparing(s -> s.getId()))
                .map(SubjectResponse::from)
                .toList();
    }
}
