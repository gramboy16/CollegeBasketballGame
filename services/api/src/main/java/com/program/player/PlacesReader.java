package com.program.player;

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
public class PlacesReader {

    static final String BUILT_IN = "places/united-states.json";

    private static final Pattern STATE = Pattern.compile("^[A-Z]{2}$");
    private static final Pattern CITY = Pattern.compile("^[A-Za-z][A-Za-z .'-]*$");
    private static final int CITY_LIMIT = 40;

    private final ObjectMapper mapper;
    private final Places builtIn;

    public PlacesReader() {
        this.mapper = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        try {
            this.builtIn = read(load(BUILT_IN));
        } catch (ApiException exception) {
            throw new IllegalStateException("The built-in places file is invalid. " + exception.getMessage(), exception);
        }
    }

    public Places builtIn() {
        return builtIn;
    }

    public Places read(String json) {
        if (json == null || json.isBlank()) {
            throw invalid("The places file is empty.");
        }
        FileShape file;
        try {
            file = mapper.readValue(json, FileShape.class);
        } catch (JsonProcessingException exception) {
            throw invalid("The places file is not valid JSON.");
        }
        if (file.states == null || file.states.isEmpty()) {
            throw invalid("The places file needs a state.");
        }

        Set<String> codes = new HashSet<>();
        List<Places.State> states = new ArrayList<>();
        for (StateShape state : file.states) {
            states.add(state(state, codes));
        }
        return new Places(states);
    }

    private Places.State state(StateShape state, Set<String> codes) {
        if (state.code == null || !STATE.matcher(state.code).matches()) {
            throw invalid("Each state needs a two-letter code.");
        }
        if (!codes.add(state.code)) {
            throw invalid("Each state code is used once.");
        }
        if (state.weight < 1) {
            throw invalid("Each state weight is a positive number.");
        }
        if (state.cities == null || state.cities.isEmpty()) {
            throw invalid("Each state needs a city.");
        }
        Set<String> names = new HashSet<>();
        List<Places.City> cities = new ArrayList<>();
        for (CityShape city : state.cities) {
            cities.add(city(city, names));
        }
        return new Places.State(state.code, state.weight, cities);
    }

    private Places.City city(CityShape city, Set<String> names) {
        if (city.name == null || city.name.isBlank() || city.name.trim().length() > CITY_LIMIT) {
            throw invalid("Each city needs a name of at most 40 characters.");
        }
        String name = city.name.trim();
        if (!CITY.matcher(name).matches()) {
            throw invalid("Each city name uses letters, spaces, periods, hyphens, and apostrophes.");
        }
        if (!names.add(name)) {
            throw invalid("Each city name is used once in its state.");
        }
        if (city.weight < 1) {
            throw invalid("Each city weight is a positive number.");
        }
        return new Places.City(name, city.weight);
    }

    private static String load(String path) {
        try (InputStream in = PlacesReader.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read " + path, exception);
        }
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "places_invalid", message);
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private record FileShape(List<StateShape> states) {
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private record StateShape(String code, int weight, List<CityShape> cities) {
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private record CityShape(String name, int weight) {
    }
}
