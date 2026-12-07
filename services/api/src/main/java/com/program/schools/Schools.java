package com.program.schools;

import com.program.web.ApiException;
import org.springframework.http.HttpStatus;

import java.util.List;

public record Schools(String name, List<SchoolConference> conferences, List<School> opponents) {

    public Schools {
        conferences = List.copyOf(conferences);
        opponents = List.copyOf(opponents);
    }

    public School require(String id) {
        return conferences.stream()
                .flatMap(conference -> conference.schools().stream())
                .filter(school -> school.id().equals(id))
                .findFirst()
                .orElseThrow(this::unknown);
    }

    public SchoolConference conferenceOf(String id) {
        return conferences.stream()
                .filter(conference -> conference.schools().stream().anyMatch(school -> school.id().equals(id)))
                .findFirst()
                .orElseThrow(this::unknown);
    }

    public School opponentAfter(String id) {
        List<School> schools = conferenceOf(id).schools();
        for (int i = 0; i < schools.size(); i++) {
            if (schools.get(i).id().equals(id)) {
                return schools.get((i + 1) % schools.size());
            }
        }
        throw unknown();
    }

    private ApiException unknown() {
        return new ApiException(HttpStatus.BAD_REQUEST, "unknown_school", "Pick a school from the list.");
    }
}
