package com.program.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.program.game.GameRepository;
import com.program.game.PlayerGameStatsRepository;
import com.program.player.LineupBuilder;
import com.program.player.PlacesReader;
import com.program.player.PlayerRepository;
import com.program.sim.PossessionEngine;
import com.program.team.TeamRepository;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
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
class ExhibitionApiTest {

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

    @Autowired
    private GameRepository games;

    @Autowired
    private PlayerRepository players;

    @Autowired
    private PlayerGameStatsRepository statLines;

    @Autowired
    private PlatformTransactionManager transactions;

    @Autowired
    private TeamRepository teams;

    @Autowired
    private PlacesReader places;

    @Test
    void theLeagueStartsWithTheTenPrograms() {
        JsonNode schools = get("league-" + UUID.randomUUID(), "/api/schools");
        assertThat(schools.get("name").asText()).isEqualTo("Lakes");
        JsonNode conference = schools.get("conferences").get(0);
        assertThat(conference.get("name").asText()).isEqualTo("Lakes Conference");
        JsonNode listed = conference.get("schools");
        assertThat(listed).hasSize(10);
        assertThat(listed.get(0).get("id").asText()).isEqualTo("lakehaven-state");
        assertThat(listed.get(0).get("name").asText()).isEqualTo("Lakehaven State");
        assertThat(listed.get(0).get("prestige").asInt()).isEqualTo(5);
        assertThat(listed.get(3).get("id").asText()).isEqualTo("st-brigid");
        assertThat(listed.get(3).get("prestige").asInt()).isEqualTo(6);
        assertThat(listed.get(9).get("id").asText()).isEqualTo("hearth-university");

        JsonNode hearth = createCareer("hearth-" + UUID.randomUUID(), "Nia Cole", "RECRUITER", "hearth-university");
        assertThat(hearth.get("teamName").asText()).isEqualTo("Hearth University");
        assertThat(hearth.get("nextEvent").get("summary").asText()).contains("Lakehaven State");
        UUID careerId = UUID.fromString(hearth.get("id").asText());
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var userTeam = teams.findAll().stream()
                    .filter(team -> team.career.id.equals(careerId) && team.userControlled)
                    .findFirst()
                    .orElseThrow();
            assertThat(userTeam.programId).isEqualTo("hearth-university");
            assertThat(userTeam.name).isEqualTo("Hearth University");
        });
    }

    @Test
    void creatingACareerRequiresAnAccount() {
        String user = "unsigned-" + UUID.randomUUID();
        ResponseEntity<JsonNode> response = rest.exchange(
                "/api/careers",
                HttpMethod.POST,
                new HttpEntity<>(
                        Map.of("coachName", "Ada Pell", "focus", "TACTICIAN", "programId", "red-clay"),
                        headers(user, UUID.randomUUID().toString())
                ),
                JsonNode.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void healthDoesNotRequireAUser() {
        ResponseEntity<JsonNode> response = rest.getForEntity("/api/health", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("status").asText()).isEqualTo("ok");
    }

    @Test
    void missingDevUserIsUnauthorized() {
        ResponseEntity<JsonNode> response = rest.getForEntity("/api/careers/current", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void exhibitionRefreshMatchesTheStoredSeed() {
        String user = "coach-" + UUID.randomUUID();
        JsonNode created = createCareer(user, "Casey Quinn", "TACTICIAN", "north-glass");
        UUID careerId = UUID.fromString(created.get("id").asText());
        assertThat(created.get("wins").asInt()).isZero();
        assertThat(created.get("losses").asInt()).isZero();
        assertThat(created.get("jobSecurity").asInt()).isEqualTo(70);
        assertThat(created.get("nextEvent").get("kind").asText()).isEqualTo("PREP");
        assertThat(created.get("teamName").asText()).isEqualTo("North Glass");

        JsonNode roster = get(user, "/api/careers/" + careerId + "/roster");
        assertThat(roster.get("players")).hasSize(13);
        assertThat(roster.get("minutesAssigned").asInt()).isEqualTo(200);

        JsonNode prepped = postContinue(user, careerId, created.get("version").asLong());
        assertThat(prepped.get("nextEvent").get("kind").asText()).isEqualTo("GAME");
        assertThat(prepped.get("gamePlan").get("shotProfile").asText()).isEqualTo("BALANCED");

        String gameKey = UUID.randomUUID().toString();
        JsonNode played = postContinue(user, careerId, prepped.get("version").asLong(), gameKey);
        JsonNode again = postContinue(user, careerId, prepped.get("version").asLong(), gameKey);
        assertThat(again.get("lastResult").get("homeScore").asInt())
                .isEqualTo(played.get("lastResult").get("homeScore").asInt());
        assertThat(again.get("lastResult").get("awayScore").asInt())
                .isEqualTo(played.get("lastResult").get("awayScore").asInt());
        assertThat(statLines.findByGame_Id(UUID.fromString(played.get("lastResult").get("gameId").asText()))).hasSize(13);

        JsonNode refreshed = get(user, "/api/careers/" + careerId);
        assertThat(refreshed.get("lastResult").get("homeScore").asInt())
                .isEqualTo(played.get("lastResult").get("homeScore").asInt());
        assertThat(refreshed.get("lastResult").get("awayScore").asInt())
                .isEqualTo(played.get("lastResult").get("awayScore").asInt());
        assertThat(refreshed.get("wins").asInt()).isZero();
        assertThat(refreshed.get("losses").asInt()).isZero();
        assertThat(refreshed.get("lastResult").get("countsInStandings").asBoolean()).isFalse();

        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var game = games.findById(UUID.fromString(played.get("lastResult").get("gameId").asText())).orElseThrow();
            var rosterRows = players.findByTeam_IdOrderBySlotAsc(game.homeTeam.id);
            var replay = new PossessionEngine().play(
                    LineupBuilder.fromPlayers(game.homeTeam, rosterRows, LineupBuilder.planOf(game.homeTeam), true),
                    LineupBuilder.opponent(game.awayTeam, places.builtIn()),
                    game.seed
            );
            assertThat(replay.homeScore()).isEqualTo(game.homeScore);
            assertThat(replay.awayScore()).isEqualTo(game.awayScore);
        });
    }

    @Test
    void aDifferentSubGets404() {
        String owner = "owner-" + UUID.randomUUID();
        JsonNode created = createCareer(owner, "Ari Pell", "DEVELOPER", "port-ada");
        ResponseEntity<JsonNode> response = rest.exchange(
                "/api/careers/" + created.get("id").asText(),
                HttpMethod.GET,
                new HttpEntity<>(headers("intruder-" + UUID.randomUUID(), null)),
                JsonNode.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().get("code").asText()).isEqualTo("not_found");
    }

    @Test
    void minutesThatDoNotSumTo200AreRejected() {
        String user = "minutes-" + UUID.randomUUID();
        JsonNode created = createCareer(user, "Noah Keene", "RECRUITER", "whiteoak");
        UUID careerId = UUID.fromString(created.get("id").asText());
        JsonNode roster = get(user, "/api/careers/" + careerId + "/roster");
        List<Map<String, Object>> assignments = new ArrayList<>();
        int index = 0;
        for (JsonNode player : roster.get("players")) {
            Map<String, Object> assignment = new HashMap<>();
            int minutes = player.get("minutes").asInt();
            if (index == 0) {
                minutes -= 1;
            }
            assignment.put("playerId", player.get("id").asText());
            assignment.put("minutes", minutes);
            assignments.add(assignment);
            index++;
        }
        ResponseEntity<JsonNode> rejected = putRotation(user, careerId, created.get("version").asLong(), assignments);
        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().get("code").asText()).isEqualTo("minutes_total");

        assignments.get(0).put("minutes", ((Integer) assignments.get(0).get("minutes")) + 1);
        ResponseEntity<JsonNode> saved = putRotation(user, careerId, created.get("version").asLong(), assignments);
        assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(saved.getBody().get("minutesAssigned").asInt()).isEqualTo(200);
    }

    @Test
    void theTeamPlanStaysAfterTheGame() {
        String user = "plan-" + UUID.randomUUID();
        JsonNode created = createCareer(user, "Imani Shore", "DEVELOPER", "red-clay");
        UUID careerId = UUID.fromString(created.get("id").asText());
        assertThat(created.get("gamePlan").get("shotProfile").asText()).isEqualTo("BALANCED");

        ResponseEntity<JsonNode> saved = rest.exchange(
                "/api/careers/" + careerId + "/game-plan",
                HttpMethod.PUT,
                new HttpEntity<>(
                        Map.of("version", created.get("version").asLong(), "pace", "FAST", "shotProfile", "THREE", "defense", "PRESSURE"),
                        headers(user, UUID.randomUUID().toString())
                ),
                JsonNode.class
        );
        assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(saved.getBody().get("gamePlan").get("shotProfile").asText()).isEqualTo("THREE");

        JsonNode prepped = postContinue(user, careerId, saved.getBody().get("version").asLong());
        JsonNode played = postContinue(user, careerId, prepped.get("version").asLong());
        assertThat(played.get("gamePlan").get("pace").asText()).isEqualTo("FAST");
        assertThat(played.get("gamePlan").get("defense").asText()).isEqualTo("PRESSURE");

        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var game = games.findById(UUID.fromString(played.get("lastResult").get("gameId").asText())).orElseThrow();
            var rosterRows = players.findByTeam_IdOrderBySlotAsc(game.homeTeam.id);
            var replay = new PossessionEngine().play(
                    LineupBuilder.fromPlayers(game.homeTeam, rosterRows, LineupBuilder.planOf(game.homeTeam), false),
                    LineupBuilder.opponent(game.awayTeam, places.builtIn()),
                    game.seed
            );
            assertThat(replay.homeScore()).isEqualTo(game.homeScore);
            assertThat(replay.awayScore()).isEqualTo(game.awayScore);
        });
    }

    private JsonNode createCareer(String user, String coach, String background, String team) {
        ResponseEntity<JsonNode> signedIn = rest.exchange(
                "/api/sign-in",
                HttpMethod.POST,
                new HttpEntity<>(headers(user, null)),
                JsonNode.class
        );
        assertThat(signedIn.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, String> body = Map.of("coachName", coach, "focus", background, "programId", team);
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

    private JsonNode postContinue(String user, UUID careerId, long version) {
        return postContinue(user, careerId, version, UUID.randomUUID().toString());
    }

    private JsonNode postContinue(String user, UUID careerId, long version, String key) {
        ResponseEntity<JsonNode> response = rest.exchange(
                "/api/careers/" + careerId + "/continue",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("version", version), headers(user, key)),
                JsonNode.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private ResponseEntity<JsonNode> putRotation(String user, UUID careerId, long version, List<Map<String, Object>> assignments) {
        Map<String, Object> body = new HashMap<>();
        body.put("version", version);
        body.put("players", assignments);
        return rest.exchange(
                "/api/careers/" + careerId + "/rotation",
                HttpMethod.PUT,
                new HttpEntity<>(body, headers(user, UUID.randomUUID().toString())),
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
