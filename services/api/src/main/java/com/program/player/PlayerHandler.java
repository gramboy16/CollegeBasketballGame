package com.program.player;

import com.program.career.CareerEntity;
import com.program.sim.Balance;
import com.program.sim.Ratings;
import com.program.team.TeamEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PlayerHandler {

    private final PlayerRepository players;
    private final EntityManager em;
    private final PlacesReader places;

    public PlayerHandler(PlayerRepository players, EntityManager em, PlacesReader places) {
        this.players = players;
        this.em = em;
        this.places = places;
    }

    public void stock(CareerEntity career, TeamEntity team) {
        var generated = RosterGenerator.generate(team.id.getMostSignificantBits(), team.prestige, places.builtIn());
        for (int i = 0; i < generated.size(); i++) {
            em.persist(player(career, team, generated.get(i), i));
        }
    }

    public void stockAll(CareerEntity career, List<TeamEntity> teams) {
        for (TeamEntity team : teams) {
            stock(career, team);
        }
    }

    public List<PlayerEntity> roster(UUID teamId) {
        return players.findByTeam_IdOrderBySlotAsc(teamId);
    }

    public void assignMinutes(PlayerEntity player, int minutes) {
        player.minutes = minutes;
    }

    public void assignChart(PlayerEntity player, String chartPosition, Integer chartString, int minutes) {
        player.chartPosition = chartPosition;
        player.chartString = chartString;
        player.minutes = minutes;
    }

    private PlayerEntity player(CareerEntity career, TeamEntity team, RosterGenerator.GeneratedPlayer source, int slot) {
        PlayerEntity player = new PlayerEntity();
        player.id = UUID.randomUUID();
        player.career = career;
        player.team = team;
        player.slot = slot;
        player.name = source.name();
        player.position = source.position().name();
        player.classYear = source.classYear().name();
        player.hometown = source.hometown();
        player.state = source.state();
        player.height = source.height();
        player.weight = source.weight();
        player.wingspan = source.wingspan();
        player.recruitingRank = source.recruitingRank();
        Ratings ratings = source.ratings();
        player.finishing = ratings.finishing();
        player.midrange = ratings.midrange();
        player.threeRating = ratings.three();
        player.playmaking = ratings.playmaking();
        player.handle = ratings.handle();
        player.rebound = ratings.rebound();
        player.perimeterDefense = ratings.perimeterDefense();
        player.interiorDefense = ratings.interiorDefense();
        player.stamina = ratings.stamina();
        player.iq = ratings.iq();
        player.potential = ratings.potential();
        player.morale = Balance.MORALE_START;
        player.minutes = source.minutes();
        player.chartPosition = source.chartPosition().name();
        player.chartString = source.chartString();
        player.origin = "INITIAL";
        return player;
    }
}
