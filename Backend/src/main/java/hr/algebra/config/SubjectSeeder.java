package hr.algebra.config;

import hr.algebra.model.Subject;
import hr.algebra.repository.SubjectRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

// Inserts the initial list of subjects on startup (only the ones that are missing)
@Component
public class SubjectSeeder implements ApplicationRunner {

    // Same order as the frontend list (ids 1-12 on an empty table)
    static final List<String> INITIAL_SUBJECTS = List.of(
            "Matematika 1", "Matematika 2", "Programiranje", "Objektno orijentirano programiranje",
            "Strukture podataka i algoritmi", "Baze podataka", "Web tehnologije", "Operacijski sustavi",
            "Računalne mreže", "Programsko inženjerstvo", "Statistika", "Engleski jezik");

    private final SubjectRepository subjects;

    public SubjectSeeder(SubjectRepository subjects) { this.subjects = subjects; }

    @Override
    public void run(ApplicationArguments args) {
        for (String name : INITIAL_SUBJECTS) {
            if (!subjects.existsByName(name)) {
                Subject s = new Subject();
                s.setName(name);
                subjects.save(s);
            }
        }
    }
}
