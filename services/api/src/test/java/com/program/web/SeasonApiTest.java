package com.program.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.program.event.EventRepository;
import com.program.game.GameRepository;
import com.program.game.PlayerGameStatsRepository;
import com.program.player.PlayerRepository;
import com.program.team.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Testcontainers
class SeasonApiTest {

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
    private EventRepository events;

    @Autowired
    private TeamRepository teams;

    @Autowired
    private PlatformTransactionManager transactions;

    @Test
    @Timeout(value = 6, unit = TimeUnit.MINUTES)
    void continuePlaysTheSlateAndTheRecordMatchesCountingGames() {
        String user = "season-" + UUID.randomUUID();
        JsonNode created = createCareer(user, "June Pell", "DEVELOPER", "calumet-college");
        UUID careerId = UUID.fromString(created.get("id").asText());
        assertThat(created.get("nextEvent").get("kind").asText()).isEqualTo("PREP");
        Opening opening = openingGame(careerId);

        JsonNode afterPrep = postContinue(user, careerId, created.get("version").asLong());
        assertThat(afterPrep.get("nextEvent").get("kind").asText()).isEqualTo("GAME");

        JsonNode office = postContinue(user, careerId, afterPrep.get("version").asLong());
        assertThat(office.get("nextEvent").get("kind").asText()).isEqualTo("SLATE");

        int slateSteps = 0;
        do {
            assertThat(slateSteps).as("slate continues").isLessThan(30);
            office = postContinue(user, careerId, office.get("version").asLong());
            slateSteps++;
        } while (!dayIsFinal(careerId, opening.dayIndex()));
        assertThat(slateSteps).isPositive();
        assertSlate(careerId, opening);

        int steps = 0;
        while (office.hasNonNull("nextEvent")) {
            assertThat(steps).as("season continues").isLessThan(500);
            office = postContinue(user, careerId, office.get("version").asLong());
            steps++;
        }
        assertThat(office.hasNonNull("nextEvent")).isFalse();
        assertRecord(careerId, office);
    }

    private Opening openingGame(UUID careerId) {
        return new TransactionTemplate(transactions).execute(status -> {
            var prep = events.findAll().stream()
                    .filter(event -> event.career.id.equals(careerId) && "PENDING".equals(event.status))
                    .min(Comparator.comparingInt(event -> event.seq))
                    .orElseThrow();
            assertThat(prep.kind).isEqualTo("PREP");
            assertThat(prep.game).isNotNull();
            assertThat(prep.game.countsInStandings).isFalse();
            return new Opening(prep.game.id, prep.game.dayIndex);
        });
    }

    private boolean dayIsFinal(UUID careerId, int dayIndex) {
        Boolean finalDay = new TransactionTemplate(transactions).execute(status -> {
            var dayGames = games.findAll().stream()
                    .filter(game -> game.career.id.equals(careerId) && game.dayIndex == dayIndex)
                    .toList();
            return !dayGames.isEmpty()
                    && dayGames.stream().allMatch(game -> game.homeScore != null && game.awayScore != null);
        });
        return Boolean.TRUE.equals(finalDay);
    }

    private void assertSlate(UUID careerId, Opening opening) {
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var dayGames = games.findAll().stream()
                    .filter(game -> game.career.id.equals(careerId) && game.dayIndex == opening.dayIndex())
                    .toList();
            var userGame = dayGames.stream().filter(game -> game.id.equals(opening.gameId())).findFirst().orElseThrow();
            assertThat(userGame.homeScore).isNotNull();
            assertThat(userGame.awayScore).isNotNull();
            assertThat(userGame.countsInStandings).isFalse();

            var others = dayGames.stream().filter(game -> !game.id.equals(opening.gameId())).toList();
            assertThat(others).isNotEmpty();
            assertThat(others).allSatisfy(game -> {
                assertThat(game.homeScore).isNotNull();
                assertThat(game.awayScore).isNotNull();
                assertThat(game.engine).isEqualTo("POSSESSION");
                assertThat(game.opponentBox == null || game.opponentBox.isBlank()).isTrue();
                var homeIds = players.findByTeam_IdOrderBySlotAsc(game.homeTeam.id).stream().map(player -> player.id).toList();
                var awayIds = players.findByTeam_IdOrderBySlotAsc(game.awayTeam.id).stream().map(player -> player.id).toList();
                assertThat(homeIds).hasSize(13);
                assertThat(awayIds).hasSize(13);
                List<UUID> both = new ArrayList<>(homeIds);
                both.addAll(awayIds);
                var lines = statLines.findByGame_Id(game.id);
                assertThat(lines).extracting(line -> line.player.id).containsExactlyInAnyOrderElementsOf(both);
                assertThat(lines).allSatisfy(line ->
                        assertThat(line.player.team.id).isIn(game.homeTeam.id, game.awayTeam.id));
            });
        });
    }

    private void assertRecord(UUID careerId, JsonNode office) {
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            var userTeam = teams.findAll().stream()
                    .filter(team -> team.career.id.equals(careerId) && team.userControlled)
                    .findFirst()
                    .orElseThrow();
            int wins = 0;
            int losses = 0;
            int counting = 0;
            for (var game : games.findAll()) {
                if (!game.career.id.equals(careerId)) {
                    continue;
                }
                boolean home = game.homeTeam.id.equals(userTeam.id);
                boolean away = game.awayTeam.id.equals(userTeam.id);
                if ((!home && !away) || !game.countsInStandings) {
                    continue;
                }
                assertThat(game.homeScore).isNotNull();
                assertThat(game.awayScore).isNotNull();
                counting++;
                int userScore = home ? game.homeScore : game.awayScore;
                int opponentScore = home ? game.awayScore : game.homeScore;
                if (userScore > opponentScore) {
                    wins++;
                } else if (opponentScore > userScore) {
                    losses++;
                }
            }
            assertThat(counting).isEqualTo(26);
            assertThat(office.get("wins").asInt()).as("office wins").isEqualTo(wins);
            assertThat(office.get("losses").asInt()).as("office losses").isEqualTo(losses);
            assertThat(events.findAll().stream()
                    .filter(event -> event.career.id.equals(careerId))
                    .noneMatch(event -> "PENDING".equals(event.status))).isTrue();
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

    private JsonNode postContinue(String user, UUID careerId, long version) {
        ResponseEntity<JsonNode> response = rest.exchange(
                "/api/careers/" + careerId + "/continue",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("version", version), headers(user, UUID.randomUUID().toString())),
                JsonNode.class
        );
        assertThat(response.getStatusCode())
                .withFailMessage("continue -> %s %s", response.getStatusCode(), response.getBody())
                .isEqualTo(HttpStatus.OK);
        return response.getBody();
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

    private record Opening(UUID gameId, int dayIndex) {
    }
}
