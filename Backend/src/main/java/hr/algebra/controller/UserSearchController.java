package hr.algebra.controller;

import hr.algebra.dto.UserSearchPage;
import hr.algebra.search.UserSearch;
import hr.algebra.search.UserSearchCriteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// GET /api/users/{userId}/search?q=ana&studyProgram=...&studyYear=2&subjectId=3&page=0&size=10
// userId is the person who is searching (like the friends endpoints, until token authentication exists).
// S (Single Responsibility): only reads HTTP parameters; the search itself is behind the UserSearch interface.
@RestController
@RequestMapping("/api/users/{userId}/search")
public class UserSearchController {

    private final UserSearch search;

    public UserSearchController(UserSearch search) {
        this.search = search;
    }

    @GetMapping
    public UserSearchPage search(@PathVariable Long userId,
                                 @RequestParam(required = false) String q,
                                 @RequestParam(required = false) String studyProgram,
                                 @RequestParam(required = false) Integer studyYear,
                                 @RequestParam(required = false) Long subjectId,
                                 @RequestParam(required = false) Integer page,
                                 @RequestParam(required = false) Integer size) {
        return search.search(UserSearchCriteria.of(userId, q, studyProgram, studyYear, subjectId, page, size));
    }
}
