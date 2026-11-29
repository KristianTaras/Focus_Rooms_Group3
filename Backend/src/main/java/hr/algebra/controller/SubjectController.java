package hr.algebra.controller;

import hr.algebra.dto.SubjectResponse;
import hr.algebra.service.SubjectService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjects;

    public SubjectController(SubjectService subjects) { this.subjects = subjects; }

    @GetMapping
    public List<SubjectResponse> list() {
        return subjects.findAll();
    }
}
