package com.program.schools;

import java.util.List;

public record SchoolConference(String name, List<School> schools) {

    public SchoolConference {
        schools = List.copyOf(schools);
    }
}
