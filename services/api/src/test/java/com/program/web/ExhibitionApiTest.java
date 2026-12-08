package com.program.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.program.event.EventRepository;
import com.program.game.GameEntity;
import com.program.game.GameRepository;
import com.program.game.PlayerGameStatsRepository;
import com.program.player.LineupBuilder;
import com.program.player.PlacesReader;
import com.program.player.PlayerRepository;
import com.program.schools.School;
import com.program.schools.SchoolReader;
import com.program.sim.PossessionEngine;
import com.program.sim.SimTeam;
import com.program.team.RotationHandler;
import com.program.team.TeamEntity;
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
import java.util.Comparator;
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
    private RotationHandler rotationHandler;

    @Autowired
    private EventRepository events;

    @Autowired
    private SchoolReader schoolReader;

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
        assertThat(hearth.get("nextEvent").get("kind").asText()).isEqualTo("GAME");
        UUID careerId = UUID.fromString(hearth.get("id").asText());
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var userTeam = teams.findAll().stream()
                    .filter(team -> team.career.id.equals(careerId) && team.userControlled)
                    .findFirst()
                    .orElseThrow();
            assertThat(userTeam.programId).isEqualTo("hearth-university");
            assertThat(userTeam.name).isEqualTo("Hearth University");
            var prep = events.findAll().stream()
                    .filter(event -> event.career.id.equals(careerId) && "PENDING".equals(event.status))
                    .min(Comparator.comparingInt(event -> event.seq))
                    .orElseThrow();
            assertThat(prep.kind).isEqualTo("GAME");
            assertThat(prep.game.countsInStandings).isFalse();
            var opponent = opponentOf(prep.game, userTeam);
            assertThat(opponent.conference.name).isEqualTo("Lakes Conference");
            assertThat(hearth.get("nextEvent").get("summary").asText()).contains(opponent.name);
        });
    }

    @Test
    void aNewCareerCopiesTheConferenceAndTheEightOpponents() {
        JsonNode schools = get("eighteen-" + UUID.randomUUID(), "/api/schools");
        assertThat(schools.has("opponents")).isFalse();
        assertThat(schools.get("conferences")).hasSize(1);
        assertThat(schools.get("conferences").get(0).get("schools")).hasSize(10);
        List<String> opponentIds = schoolReader.builtIn().opponents().stream().map(School::id).toList();
        assertThat(opponentIds).hasSize(8);
        for (String opponentId : opponentIds) {
            assertThat(schools.toString()).doesNotContain(opponentId);
        }

        String user = "eighteen-" + UUID.randomUUID();
        JsonNode created = createCareer(user, "June Pell", "DEVELOPER", "miller-county");
        assertThat(created.get("nextEvent").get("kind").asText()).isEqualTo("GAME");
        UUID careerId = UUID.fromString(created.get("id").asText());
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var careerTeams = teams.findAll().stream()
                    .filter(team -> team.career.id.equals(careerId))
                    .toList();
            assertThat(careerTeams).hasSize(18);
            assertThat(careerTeams.stream().filter(team -> team.userControlled)).hasSize(1);
            assertThat(careerTeams).allSatisfy(team -> {
                assertThat(team.pace).isEqualTo("NEUTRAL");
                assertThat(team.shotProfile).isEqualTo("BALANCED");
                assertThat(team.defense).isEqualTo("DROP");
            });
            var lakes = careerTeams.stream()
                    .filter(team -> team.conference.name.equals("Lakes Conference"))
                    .toList();
            var opponents = careerTeams.stream()
                    .filter(team -> team.conference.name.equals("Non-conference"))
                    .toList();
            assertThat(lakes).hasSize(10);
            assertThat(opponents).hasSize(8);
            assertThat(opponents).noneMatch(team -> team.userControlled);
            assertThat(lakes.get(0).conference.id).isNotEqualTo(opponents.get(0).conference.id);
            assertThat(opponents).extracting(team -> team.programId).containsExactlyInAnyOrderElementsOf(opponentIds);
            assertThat(careerTeams).allSatisfy(team ->
                    assertThat(players.findByTeam_IdOrderBySlotAsc(team.id)).hasSize(13));

            var careerGames = games.findAll().stream()
                    .filter(game -> game.career.id.equals(careerId))
                    .toList();
            var userTeam = careerTeams.stream().filter(team -> team.userControlled).findFirst().orElseThrow();
            var userGames = careerGames.stream().filter(game -> plays(game, userTeam)).toList();
            var exhibition = userGames.stream().filter(game -> !game.countsInStandings).toList();
            assertThat(exhibition).hasSize(1);
            assertThat(opponentOf(exhibition.get(0), userTeam).conference.name).isEqualTo("Lakes Conference");
            assertThat(userGames.stream().filter(game -> game.countsInStandings
                    && "Non-conference".equals(opponentOf(game, userTeam).conference.name))).hasSize(8);
            assertThat(userGames.stream().filter(game -> game.countsInStandings
                    && "Lakes Conference".equals(opponentOf(game, userTeam).conference.name))).hasSize(18);
            assertThat(opponents).allSatisfy(team -> {
                var involved = careerGames.stream().filter(game -> plays(game, team)).toList();
                assertThat(involved.stream().filter(game -> game.countsInStandings)).hasSize(10);
                assertThat(involved.stream().filter(game -> !game.countsInStandings)).isEmpty();
            });

            var firstPending = events.findAll().stream()
                    .filter(event -> event.career.id.equals(careerId) && "PENDING".equals(event.status))
                    .min(Comparator.comparingInt(event -> event.seq))
                    .orElseThrow();
            assertThat(firstPending.kind).isEqualTo("GAME");
            assertThat(firstPending.game.countsInStandings).isFalse();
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
        assertThat(created.get("nextEvent").get("kind").asText()).isEqualTo("GAME");
        assertThat(created.get("teamName").asText()).isEqualTo("North Glass");
        assertThat(created.get("gamePlan").get("shotProfile").asText()).isEqualTo("BALANCED");

        JsonNode roster = get(user, "/api/careers/" + careerId + "/roster");
        assertThat(roster.get("players")).hasSize(13);
        assertThat(roster.get("minutesAssigned").asInt()).isEqualTo(200);

        String gameKey = UUID.randomUUID().toString();
        JsonNode played = postSim(user, careerId, created.get("version").asLong(), "DAY", gameKey);
        JsonNode again = postSim(user, careerId, created.get("version").asLong(), "DAY", gameKey);
        assertThat(again.get("currentDay").asInt()).isEqualTo(played.get("currentDay").asInt());
        assertThat(again.get("lastResult").get("homeScore").asInt())
                .isEqualTo(played.get("lastResult").get("homeScore").asInt());
        assertThat(again.get("lastResult").get("awayScore").asInt())
                .isEqualTo(played.get("lastResult").get("awayScore").asInt());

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
            boolean tactician = "TACTICIAN".equals(played.get("focus").asText());
            var replay = new PossessionEngine().play(
                    lineup(game.homeTeam, game.homeTeam.userControlled && tactician, game.homeTeam.userControlled),
                    lineup(game.awayTeam, game.awayTeam.userControlled && tactician, game.awayTeam.userControlled),
                    game.seed
            );
            assertThat(replay.homeScore()).isEqualTo(game.homeScore);
            assertThat(replay.awayScore()).isEqualTo(game.awayScore);
            assertThat(game.countsInStandings).isFalse();
            List<UUID> storedPlayers = new ArrayList<>();
            players.findByTeam_IdOrderBySlotAsc(game.homeTeam.id).forEach(player -> storedPlayers.add(player.id));
            players.findByTeam_IdOrderBySlotAsc(game.awayTeam.id).forEach(player -> storedPlayers.add(player.id));
            assertThat(statLines.findByGame_Id(game.id))
                    .extracting(line -> line.player.id)
                    .containsExactlyInAnyOrderElementsOf(storedPlayers);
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

        JsonNode played = postSim(user, careerId, saved.getBody().get("version").asLong(), "DAY");
        assertThat(played.get("gamePlan").get("pace").asText()).isEqualTo("FAST");
        assertThat(played.get("gamePlan").get("defense").asText()).isEqualTo("PRESSURE");

        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var game = games.findById(UUID.fromString(played.get("lastResult").get("gameId").asText())).orElseThrow();
            boolean tactician = "TACTICIAN".equals(played.get("focus").asText());
            var replay = new PossessionEngine().play(
                    lineup(game.homeTeam, game.homeTeam.userControlled && tactician, game.homeTeam.userControlled),
                    lineup(game.awayTeam, game.awayTeam.userControlled && tactician, game.awayTeam.userControlled),
                    game.seed
            );
            assertThat(replay.homeScore()).isEqualTo(game.homeScore);
            assertThat(replay.awayScore()).isEqualTo(game.awayScore);
            assertThat(game.countsInStandings).isFalse();
        });
    }

    @Test
    void nextGameStopsOnTheTipDayAndDayPlaysIt() {
        String user = "span-" + UUID.randomUUID();
        JsonNode created = createCareer(user, "Casey Quinn", "TACTICIAN", "north-glass");
        UUID careerId = UUID.fromString(created.get("id").asText());
        assertThat(created.get("currentDay").asInt()).isZero();
        assertThat(created.get("opensOn").asText()).isEqualTo("2026-11-03");
        assertThat(created.hasNonNull("lastResult")).isFalse();

        Integer tipDay = new TransactionTemplate(transactions).execute(status -> games.findAll().stream()
                .filter(game -> game.career.id.equals(careerId) && game.userCoached && game.homeScore == null)
                .map(game -> game.dayIndex)
                .min(Comparator.naturalOrder())
                .orElseThrow());
        assertThat(tipDay).isZero();

        JsonNode stopped = postSim(user, careerId, created.get("version").asLong(), "NEXT_GAME");
        assertThat(stopped.get("currentDay").asInt()).isZero();
        assertThat(stopped.hasNonNull("lastResult")).isFalse();
        assertThat(stopped.get("nextEvent").get("kind").asText()).isEqualTo("GAME");
        assertThat(stopped.get("version").asLong()).isEqualTo(created.get("version").asLong() + 1);
        new TransactionTemplate(transactions).executeWithoutResult(status -> assertThat(games.findAll().stream()
                .filter(game -> game.career.id.equals(careerId) && game.userCoached))
                .allSatisfy(game -> assertThat(game.homeScore).isNull()));

        JsonNode played = postSim(user, careerId, stopped.get("version").asLong(), "DAY");
        assertThat(played.get("currentDay").asInt()).isEqualTo(1);
        assertThat(played.hasNonNull("lastResult")).isTrue();
        assertThat(played.get("lastResult").get("countsInStandings").asBoolean()).isFalse();
        assertThat(played.get("version").asLong()).isEqualTo(stopped.get("version").asLong() + 1);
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

    private JsonNode postSim(String user, UUID careerId, long version, String span) {
        return postSim(user, careerId, version, span, UUID.randomUUID().toString());
    }

    private JsonNode postSim(String user, UUID careerId, long version, String span, String key) {
        ResponseEntity<JsonNode> response = rest.exchange(
                "/api/careers/" + careerId + "/sim",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("version", version, "span", span), headers(user, key)),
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

    private SimTeam lineup(TeamEntity team, boolean tactician, boolean scripted) {
        var rosterRows = players.findByTeam_IdOrderBySlotAsc(team.id);
        if (rosterRows.isEmpty()) {
            return LineupBuilder.opponent(team, places.builtIn());
        }
        var floorPlan = scripted ? rotationHandler.ensure(team, rosterRows) : null;
        return LineupBuilder.fromPlayers(team, rosterRows, LineupBuilder.planOf(team), tactician, floorPlan);
    }

    private static boolean plays(GameEntity game, TeamEntity team) {
        return game.homeTeam.id.equals(team.id) || game.awayTeam.id.equals(team.id);
    }

    private static TeamEntity opponentOf(GameEntity game, TeamEntity team) {
        return game.homeTeam.id.equals(team.id) ? game.awayTeam : game.homeTeam;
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
