package com.program.player;

import com.program.sim.Balance;
import com.program.sim.Position;
import com.program.sim.Ratings;
import com.program.sim.SeededRandom;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RosterGenerator {

    private static final Position[] POSITIONS = {
            Position.PG, Position.SG, Position.SF, Position.PF, Position.C,
            Position.PG, Position.SG, Position.SF, Position.PF, Position.C,
            Position.SG, Position.SF, Position.PF
    };

    private static final ClassYear[] YEARS = {
            ClassYear.SENIOR, ClassYear.SENIOR, ClassYear.SENIOR,
            ClassYear.JUNIOR, ClassYear.JUNIOR, ClassYear.JUNIOR, ClassYear.JUNIOR,
            ClassYear.SOPHOMORE, ClassYear.SOPHOMORE, ClassYear.SOPHOMORE,
            ClassYear.FRESHMAN, ClassYear.FRESHMAN, ClassYear.FRESHMAN
    };

    private RosterGenerator() {
    }

    public record Hometown(String city, String state) {
    }

    public record GeneratedPlayer(
            String name,
            Position position,
            ClassYear classYear,
            Ratings ratings,
            int minutes,
            Position chartPosition,
            int chartString,
            String hometown,
            String state,
            int height,
            int weight,
            int wingspan,
            Integer recruitingRank
    ) {
    }

    public static Position positionAt(int index) {
        return POSITIONS[index];
    }

    public static ClassYear classYearAt(int index) {
        return YEARS[index];
    }

    /** First time a position appears is string 1, the next is string 2, then string 3. */
    public static int chartStringAt(int index) {
        int occurrence = 0;
        Position position = POSITIONS[index];
        for (int i = 0; i <= index; i++) {
            if (POSITIONS[i] == position) {
                occurrence++;
            }
        }
        return occurrence;
    }

    /** First string plays 32, the second plays 8, and the third does not play. */
    public static int minutesForChartString(int chartString) {
        return switch (chartString) {
            case 1 -> 32;
            case 2 -> 8;
            case 3 -> 0;
            default -> throw new IllegalArgumentException("chart string");
        };
    }

    public static int minutesAt(int index) {
        return minutesForChartString(chartStringAt(index));
    }

    /**
     * Names and ratings are drawn first. Hometown, size, and rank use the rest of the same seed,
     * so a roster's talent does not move when those facts are added. Recruiting calls {@link #drawHometown}
     * for the same state-then-city draw.
     */
    public static List<GeneratedPlayer> generate(long seed, int prestige, Places places) {
        if (POSITIONS.length != Balance.ROSTER_SIZE || YEARS.length != Balance.ROSTER_SIZE) {
            throw new IllegalStateException("roster shape");
        }
        int minutes = 0;
        for (int i = 0; i < Balance.ROSTER_SIZE; i++) {
            minutes += minutesAt(i);
        }
        if (minutes != Balance.MINUTES_TOTAL) {
            throw new IllegalStateException("default minutes must sum to 200");
        }
        if (places == null || places.states().isEmpty()) {
            throw new IllegalArgumentException("nothing to draw");
        }

        SeededRandom random = new SeededRandom(seed);
        int center = Balance.ratingCenter(prestige);
        Set<String> used = new HashSet<>();
        List<String> names = new ArrayList<>();
        List<Ratings> ratingRows = new ArrayList<>();
        for (int i = 0; i < Balance.ROSTER_SIZE; i++) {
            names.add(uniqueName(random, used));
            ratingRows.add(ratings(random, center));
        }

        int heaviest = places.heaviestWeight();
        if (heaviest < 1) {
            throw new IllegalArgumentException("nothing to draw");
        }
        List<GeneratedPlayer> players = new ArrayList<>();
        for (int i = 0; i < Balance.ROSTER_SIZE; i++) {
            Hometown home = drawHometown(random, places);
            SizeBand band = sizeBand(POSITIONS[i]);
            int height = random.between(band.minHeight, band.maxHeight);
            int weight = random.between(band.minWeight, band.maxWeight);
            int wingspan = height + random.between(Balance.WINGSPAN_OFFSET_MIN, Balance.WINGSPAN_OFFSET_MAX);
            players.add(new GeneratedPlayer(
                    names.get(i),
                    POSITIONS[i],
                    YEARS[i],
                    ratingRows.get(i),
                    minutesAt(i),
                    POSITIONS[i],
                    chartStringAt(i),
                    home.city(),
                    home.state(),
                    height,
                    weight,
                    wingspan,
                    recruitingRank(random, prestige, places.weightOf(home.state()), heaviest)
            ));
        }
        return List.copyOf(players);
    }

    public static Hometown drawHometown(SeededRandom random, Places places) {
        if (places == null || places.states().isEmpty()) {
            throw new IllegalArgumentException("nothing to draw");
        }
        Places.State state = random.weighted(places.states(), Places.State::weight);
        Places.City city = random.weighted(state.cities(), Places.City::weight);
        return new Hometown(city.name(), state.code());
    }

    /**
     * Inches and pounds. The plan names the position as the range and leaves the bounds here.
     * Guards are shorter and lighter than centers.
     */
    static SizeBand sizeBand(Position position) {
        return switch (position) {
            case PG -> new SizeBand(70, 76, 165, 200);
            case SG -> new SizeBand(73, 79, 180, 215);
            case SF -> new SizeBand(76, 81, 195, 235);
            case PF -> new SizeBand(78, 84, 210, 255);
            case C -> new SizeBand(81, 87, 230, 280);
        };
    }

    private static Integer recruitingRank(SeededRandom random, int prestige, int stateWeight, int heaviest) {
        double share = stateWeight / (double) heaviest;
        double chance = (Balance.RECRUIT_RANK_CHANCE_BASE + prestige * Balance.RECRUIT_RANK_CHANCE_PER_PRESTIGE)
                * (Balance.RECRUIT_RANK_STATE_FLOOR + (1.0 - Balance.RECRUIT_RANK_STATE_FLOOR) * share);
        boolean sparse = stateWeight * Balance.RECRUIT_RANK_SPARSE_DIVISOR <= heaviest;
        if (sparse) {
            chance *= Balance.RECRUIT_RANK_SPARSE_FACTOR;
        }
        if (!random.chance(Math.min(1.0, chance))) {
            return null;
        }
        int best = sparse
                ? Balance.RECRUIT_RANK_TOP + 1
                : 1 + Math.max(0, 7 - prestige) * Balance.RECRUIT_RANK_PER_PRESTIGE_STEP;
        if (best > Balance.RECRUIT_RANK_CEILING) {
            best = Balance.RECRUIT_RANK_CEILING;
        }
        double roll = random.nextDouble();
        double shaped = sparse ? Math.sqrt(roll) : roll * roll;
        int span = Balance.RECRUIT_RANK_CEILING - best;
        int rank = best + (int) Math.floor(shaped * (span + 1));
        if (rank > Balance.RECRUIT_RANK_CEILING) {
            rank = Balance.RECRUIT_RANK_CEILING;
        }
        return rank;
    }

    record SizeBand(int minHeight, int maxHeight, int minWeight, int maxWeight) {
    }

    private static Ratings ratings(SeededRandom random, int center) {
        return new Ratings(
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center),
                roll(random, center)
        );
    }

    private static int roll(SeededRandom random, int center) {
        int value = center + random.between(-Balance.RATING_SPREAD, Balance.RATING_SPREAD);
        return Math.max(Balance.RATING_MIN, Math.min(Balance.RATING_MAX, value));
    }

    private static String uniqueName(SeededRandom random, Set<String> used) {
        for (int attempt = 0; attempt < 32; attempt++) {
            String name = NameCorpus.FIRST.get(random.between(0, NameCorpus.FIRST.size() - 1))
                    + " "
                    + NameCorpus.LAST.get(random.between(0, NameCorpus.LAST.size() - 1));
            if (used.add(name)) {
                return name;
            }
        }
        throw new IllegalStateException("could not draw a unique name");
    }
}
