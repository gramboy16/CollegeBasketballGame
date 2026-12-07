package com.program.schools;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class SchoolReader {

    static final String BUILT_IN = "schools/lakes.json";

    private static final Pattern ID = Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");
    private static final int ID_LIMIT = 40;
    private static final int NAME_LIMIT = 60;
    private static final int SCHOOLS_NAME_LIMIT = 40;

    private final ObjectMapper mapper;
    private final Schools builtIn;

    public SchoolReader() {
        this.mapper = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        try {
            this.builtIn = read(load(BUILT_IN));
        } catch (ApiException exception) {
            throw new IllegalStateException("The built-in schools file is invalid. " + exception.getMessage(), exception);
        }
    }

    public Schools builtIn() {
        return builtIn;
    }

    public Schools read(String json) {
        if (json == null || json.isBlank()) {
            throw invalid("The schools file is empty.");
        }
        FileShape file;
        try {
            file = mapper.readValue(json, FileShape.class);
        } catch (JsonProcessingException exception) {
            throw invalid("The schools file is not valid JSON.");
        }
        if (file.name == null || file.name.isBlank() || file.name.trim().length() > SCHOOLS_NAME_LIMIT) {
            throw invalid("The schools file needs a name of at most 40 characters.");
        }
        if (file.conferences == null || file.conferences.isEmpty()) {
            throw invalid("The schools file needs a conference.");
        }

        Set<String> ids = new HashSet<>();
        Set<String> schoolNames = new HashSet<>();
        Set<String> conferenceNames = new HashSet<>();
        List<SchoolConference> conferences = new ArrayList<>();
        for (ConferenceShape conference : file.conferences) {
            if (conference.name == null || conference.name.isBlank() || conference.name.trim().length() > NAME_LIMIT) {
                throw invalid("Each conference needs a name of at most 60 characters.");
            }
            String conferenceName = conference.name.trim();
            if (!conferenceNames.add(conferenceName)) {
                throw invalid("Each conference name is used once.");
            }
            if (conference.schools == null || conference.schools.size() < 2) {
                throw invalid("Each conference needs two schools so a game has an opponent.");
            }
            List<School> schools = new ArrayList<>();
            for (SchoolShape school : conference.schools) {
                schools.add(school(school, ids, schoolNames));
            }
            conferences.add(new SchoolConference(conferenceName, schools));
        }
        List<School> opponents = new ArrayList<>();
        if (file.opponents != null) {
            for (SchoolShape opponent : file.opponents) {
                opponents.add(school(opponent, ids, schoolNames));
            }
        }
        return new Schools(file.name.trim(), conferences, opponents);
    }

    private School school(SchoolShape school, Set<String> ids, Set<String> schoolNames) {
        if (school.id == null || !ID.matcher(school.id).matches() || school.id.length() > ID_LIMIT) {
            throw invalid("Each school needs an id of lowercase letters, numbers, and hyphens.");
        }
        if (!ids.add(school.id)) {
            throw invalid("Each school id is used once.");
        }
        if (school.name == null || school.name.isBlank() || school.name.trim().length() > NAME_LIMIT) {
            throw invalid("Each school needs a name of at most 60 characters.");
        }
        String name = school.name.trim();
        if (!schoolNames.add(name)) {
            throw invalid("Each school name is used once.");
        }
        if (school.prestige < 1 || school.prestige > 7) {
            throw invalid("Prestige runs from 1 to 7.");
        }
        return new School(school.id, name, school.prestige);
    }

    private static String load(String path) {
        try (InputStream in = SchoolReader.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read " + path, exception);
        }
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "schools_invalid", message);
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private record FileShape(String name, List<ConferenceShape> conferences, List<SchoolShape> opponents) {
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private record ConferenceShape(String name, List<SchoolShape> schools) {
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private record SchoolShape(String id, String name, int prestige) {
    }
}
