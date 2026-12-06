package com.program.schools;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SchoolController {

    private final SchoolReader schoolReader;

    public SchoolController(SchoolReader schoolReader) {
        this.schoolReader = schoolReader;
    }

    @GetMapping("/schools")
    public SchoolsResponse schools() {
        Schools schools = schoolReader.builtIn();
        return new SchoolsResponse(
                schools.name(),
                schools.conferences().stream()
                        .map(conference -> new ConferenceResponse(
                                conference.name(),
                                conference.schools().stream()
                                        .map(school -> new SchoolResponse(school.id(), school.name(), school.prestige()))
                                        .toList()
                        ))
                        .toList()
        );
    }

    public record SchoolsResponse(String name, List<ConferenceResponse> conferences) {
    }

    public record ConferenceResponse(String name, List<SchoolResponse> schools) {
    }

    public record SchoolResponse(String id, String name, int prestige) {
    }
}
