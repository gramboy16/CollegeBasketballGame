package com.program.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Testcontainers
class RotationMatrixApiTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private TestRestTemplate rest;

    @Test
    void aSegmentCanHoldTwoPointGuardsAndAShortSegmentIsRejected() {
        String user = "matrix-" + UUID.randomUUID();
        JsonNode created = createCareer(user, "Lena Brooks", "TACTICIAN", "north-glass");
        UUID careerId = UUID.fromString(created.get("id").asText());
        long version = created.get("version").asLong();
        JsonNode matrix = get(user, "/api/careers/" + careerId + "/rotation-matrix");
        assertThat(matrix.get("regulation")).hasSize(20);
        JsonNode roster = get(user, "/api/careers/" + careerId + "/roster");
        assertThat(sumMinutes(roster)).isEqualTo(200);

        List<String> guards = pointGuards(roster);
        assertThat(guards).hasSizeGreaterThanOrEqualTo(2);
        Map<String, Object> body = body(matrix, version);
        @SuppressWarnings("unchecked")
        List<List<String>> regulation = (List<List<String>>) body.get("regulation");
        List<String> segment = new ArrayList<>(regulation.get(0));
        segment.set(0, guards.get(0));
        segment.set(1, guards.get(1));
        regulation.set(0, segment);

        String key = UUID.randomUUID().toString();
        ResponseEntity<JsonNode> saved = put(user, careerId, body, key);
        assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(saved.getBody().get("regulation").get(0).get(0).asText()).isEqualTo(guards.get(0));
        assertThat(saved.getBody().get("regulation").get(0).get(1).asText()).isEqualTo(guards.get(1));
        JsonNode after = get(user, "/api/careers/" + careerId + "/roster");
        assertThat(sumMinutes(after)).isEqualTo(200);
        assertThat(minutesOf(after, guards.get(0)) % 2).isZero();

        body.put("regulation", shortFirstSegment(regulation));
        ResponseEntity<JsonNode> replay = put(user, careerId, body, key);
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(replay.getBody()).isEqualTo(saved.getBody());

        ResponseEntity<JsonNode> rejected = put(user, careerId, body, UUID.randomUUID().toString());
        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().get("code").asText()).isEqualTo("rotation_matrix");
    }

    private static List<List<String>> shortFirstSegment(List<List<String>> regulation) {
        List<List<String>> copy = new ArrayList<>();
        for (List<String> segment : regulation) {
            copy.add(new ArrayList<>(segment));
        }
        copy.set(0, List.of(copy.get(0).get(0), copy.get(0).get(1), copy.get(0).get(2), copy.get(0).get(3)));
        return copy;
    }

    private static Map<String, Object> body(JsonNode matrix, long version) {
        Map<String, Object> body = new HashMap<>();
        body.put("version", version);
        body.put("regulation", ids(matrix.get("regulation")));
        body.put("overtime", ids(matrix.get("overtime")));
        body.put("garbage", ids(matrix.get("garbage")));
        return body;
    }

    private static Object ids(JsonNode node) {
        if (node.isArray() && node.size() > 0 && node.get(0).isArray()) {
            List<List<String>> segments = new ArrayList<>();
            for (JsonNode segment : node) {
                segments.add(line(segment));
            }
            return segments;
        }
        return line(node);
    }

    private static List<String> line(JsonNode node) {
        List<String> ids = new ArrayList<>();
        for (JsonNode id : node) {
            ids.add(id.asText());
        }
        return ids;
    }

    private static List<String> pointGuards(JsonNode roster) {
        List<String> guards = new ArrayList<>();
        for (JsonNode player : roster.get("players")) {
            if ("PG".equals(player.get("position").asText())) {
                guards.add(player.get("id").asText());
            }
        }
        return guards;
    }

    private static int sumMinutes(JsonNode roster) {
        int sum = 0;
        for (JsonNode player : roster.get("players")) {
            sum += player.get("minutes").asInt();
        }
        return sum;
    }

    private static int minutesOf(JsonNode roster, String playerId) {
        for (JsonNode player : roster.get("players")) {
            if (playerId.equals(player.get("id").asText())) {
                return player.get("minutes").asInt();
            }
        }
        throw new IllegalStateException(playerId);
    }

    private JsonNode createCareer(String user, String coach, String focus, String team) {
        ResponseEntity<JsonNode> signedIn = rest.exchange(
                "/api/sign-in", HttpMethod.POST, new HttpEntity<>(headers(user, null)), JsonNode.class);
        assertThat(signedIn.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, String> body = Map.of("coachName", coach, "focus", focus, "programId", team);
        ResponseEntity<JsonNode> response = rest.exchange(
                "/api/careers",
                HttpMethod.POST,
                new HttpEntity<>(body, headers(user, UUID.randomUUID().toString())),
                JsonNode.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private JsonNode get(String user, String path) {
        ResponseEntity<JsonNode> response = rest.exchange(path, HttpMethod.GET, new HttpEntity<>(headers(user, null)), JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private ResponseEntity<JsonNode> put(String user, UUID careerId, Map<String, Object> body, String key) {
        return rest.exchange(
                "/api/careers/" + careerId + "/rotation-matrix",
                HttpMethod.PUT,
                new HttpEntity<>(body, headers(user, key)),
                JsonNode.class
        );
    }

    private static HttpHeaders headers(String user, String key) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Dev-User", user);
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (key != null) {
            headers.set("Idempotency-Key", key);
        }
        return headers;
    }
}
