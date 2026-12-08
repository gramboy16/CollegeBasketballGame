package com.program.sim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Possession simulator for the user's game. The seed fixes every roll, including the highlights.
 * Each team gets {@code round(68 * shared pace)} possessions. Home starts, and the teams alternate.
 * The home team also gets {@link Balance#HOME_COURT} on the shot margin, split across the two ends.
 */
public final class PossessionEngine {

    private enum Zone {
        RIM, MID, THREE
    }

    public GameResult play(SimTeam home, SimTeam away, long seed) {
        SeededRandom random = new SeededRandom(seed);
        Side homeSide = new Side(home);
        Side awaySide = new Side(away);
        double sharedPace = (Balance.paceFactor(home.plan().pace()) + Balance.paceFactor(away.plan().pace())) / 2.0;
        int perTeam = Math.max(1, (int) Math.round(Balance.POSSESSIONS_PER_TEAM * sharedPace));
        int trips = perTeam * 2;
        int[] lengths = possessionLengths(trips);
        Scoreboard board = new Scoreboard();

        int clock = Balance.GAME_SECONDS;
        for (int trip = 0; trip < trips; trip++) {
            int length = lengths[trip];
            clock = Math.max(0, clock - length);
            boolean homeBall = trip % 2 == 0;
            engage(homeSide, clock, false, board, length);
            engage(awaySide, clock, false, board, length);
            playPossession(
                    random,
                    homeBall ? homeSide : awaySide,
                    homeBall ? awaySide : homeSide,
                    homeBall,
                    clock,
                    board
            );
        }
        playOvertimes(random, homeSide, awaySide, perTeam, board);

        List<BoxLine> box = new ArrayList<>();
        addBox(box, homeSide);
        addBox(box, awaySide);
        int homePoints = points(homeSide);
        int awayPoints = points(awaySide);
        if (homePoints != board.home || awayPoints != board.away) {
            throw new IllegalStateException("box score does not match the possession log");
        }
        List<String> highlights = HighlightPicker.choose(board.events, home.name(), away.name());
        return new GameResult(homePoints, awayPoints, box, highlights, seed, homeSide.together(), awaySide.together());
    }

    private void playPossession(
            SeededRandom random,
            Side offense,
            Side defense,
            boolean offenseIsHome,
            int clock,
            Scoreboard board
    ) {
        SimPlayer handler = random.weighted(offense.playing(), player -> usage(offense, player));
        if (random.chance(turnoverRate(offense, defense))) {
            offense.line(handler).turnovers++;
            if (random.chance(Balance.STEAL_ON_TURNOVER + defense.chemistry * Balance.CHEMISTRY_STEAL_PER_POINT)) {
                SimPlayer stealer = random.weighted(defense.playing(), player -> weight(defense, player) * player.ratings().perimeterDefense());
                defense.line(stealer).steals++;
            }
            return;
        }
        if (random.chance(freeThrowRate(defense))) {
            shootFreeThrows(random, offense, handler, offenseIsHome, clock, board);
            return;
        }
        shootFieldGoal(random, offense, defense, offenseIsHome, clock, board, false);
    }

    private void shootFreeThrows(
            SeededRandom random,
            Side offense,
            SimPlayer shooter,
            boolean offenseIsHome,
            int clock,
            Scoreboard board
    ) {
        Line line = offense.line(shooter);
        double skill = (shooter.ratings().finishing() + shooter.ratings().iq()) / 2.0;
        double percent = clamp(
                Balance.FT_PERCENT_AT_ANCHOR + (skill - Balance.FT_ANCHOR) * Balance.FT_PERCENT_PER_POINT,
                0.45,
                0.95
        );
        percent *= Effectiveness.factor(shooter.ratings().stamina(), shooter.minutes());
        int made = 0;
        for (int shot = 0; shot < Balance.FREE_THROWS_PER_TRIP; shot++) {
            line.freeThrowsAttempted++;
            if (random.chance(percent)) {
                line.freeThrowsMade++;
                made++;
            }
        }
        if (made > 0) {
            board.score(offenseIsHome, offense.team, shooter, made, clock);
        }
    }

    private void shootFieldGoal(
            SeededRandom random,
            Side offense,
            Side defense,
            boolean offenseIsHome,
            int clock,
            Scoreboard board,
            boolean secondChance
    ) {
        Zone zone = drawZone(random, offense);
        SimPlayer shooter = random.weighted(offense.playing(), player -> usage(offense, player));
        Line line = offense.line(shooter);
        line.fieldGoalsAttempted++;
        if (zone == Zone.THREE) {
            line.threesAttempted++;
        }
        double offenseRating = zoneOffense(shooter, zone) + offense.chemistry + homeCourt(offenseIsHome);
        double defenseRating = zoneDefense(defense, zone) + homeCourt(!offenseIsHome);
        double make = clamp(
                zoneBase(zone) + (offenseRating - defenseRating) * Balance.MAKE_PER_POINT,
                Balance.MAKE_MIN,
                Balance.MAKE_MAX
        );
        make *= Effectiveness.factor(shooter.ratings().stamina(), shooter.minutes());
        if (random.chance(make)) {
            line.fieldGoalsMade++;
            int points = 2;
            if (zone == Zone.THREE) {
                line.threesMade++;
                points = 3;
            }
            board.score(offenseIsHome, offense.team, shooter, points, clock);
            maybeAssist(random, offense, shooter);
            return;
        }
        if (random.chance(Balance.BLOCK_ON_MISS)) {
            ToIntFunction<SimPlayer> blockSkill = zone == Zone.THREE
                    ? player -> player.ratings().perimeterDefense()
                    : player -> player.ratings().interiorDefense();
            SimPlayer blocker = random.weighted(defense.playing(), player -> weight(defense, player) * blockSkill.applyAsInt(player));
            defense.line(blocker).blocks++;
        }
        if (!secondChance && random.chance(offensiveReboundRate(offense, defense))) {
            SimPlayer rebounder = random.weighted(offense.playing(), player -> weight(offense, player) * player.ratings().rebound());
            offense.line(rebounder).rebounds++;
            shootFieldGoal(random, offense, defense, offenseIsHome, clock, board, true);
            return;
        }
        SimPlayer rebounder = random.weighted(defense.playing(), player -> weight(defense, player) * player.ratings().rebound());
        defense.line(rebounder).rebounds++;
    }

    private void maybeAssist(SeededRandom random, Side offense, SimPlayer shooter) {
        List<SimPlayer> passers = new ArrayList<>();
        for (SimPlayer player : offense.playing()) {
            if (!player.id().equals(shooter.id())) {
                passers.add(player);
            }
        }
        if (passers.isEmpty()) {
            return;
        }
        double chance = clamp(
                Balance.ASSIST_AT_ANCHOR + (offense.playmaking - Balance.ASSIST_ANCHOR) * Balance.ASSIST_PER_POINT,
                Balance.ASSIST_MIN,
                Balance.ASSIST_MAX
        );
        if (random.chance(chance)) {
            SimPlayer passer = random.weighted(passers, player -> weight(offense, player) * player.ratings().playmaking());
            offense.line(passer).assists++;
        }
    }

    private Zone drawZone(SeededRandom random, Side offense) {
        double roll = random.nextDouble();
        if (roll < offense.rimWeight) {
            return Zone.RIM;
        }
        if (roll < offense.rimWeight + offense.midWeight) {
            return Zone.MID;
        }
        return Zone.THREE;
    }

    private double usage(Side side, SimPlayer player) {
        double role = Balance.roleWeight(player.position());
        return side.scripted() ? role : player.minutes() * role;
    }

    private static double weight(Side side, SimPlayer player) {
        return side.scripted() ? 1 : player.minutes();
    }

    private void playOvertimes(SeededRandom random, Side homeSide, Side awaySide, int perTeam, Scoreboard board) {
        if (homeSide.team.floorPlan() == null && awaySide.team.floorPlan() == null) {
            return;
        }
        int overtime = 0;
        while (board.home == board.away && overtime < FloorPlan.MAX_OVERTIMES) {
            overtime++;
            int otPerTeam = Math.max(1, (int) Math.round(perTeam * (FloorPlan.OVERTIME_SECONDS / (double) Balance.GAME_SECONDS)));
            int trips = otPerTeam * 2;
            int[] lengths = possessionLengths(trips, FloorPlan.OVERTIME_SECONDS);
            int clock = FloorPlan.OVERTIME_SECONDS;
            for (int trip = 0; trip < trips; trip++) {
                int length = lengths[trip];
                clock = Math.max(0, clock - length);
                boolean homeBall = trip % 2 == 0;
                engage(homeSide, clock, true, board, length);
                engage(awaySide, clock, true, board, length);
                playPossession(
                        random,
                        homeBall ? homeSide : awaySide,
                        homeBall ? awaySide : homeSide,
                        homeBall,
                        clock,
                        board
                );
            }
        }
    }

    private void engage(Side side, int clock, boolean overtime, Scoreboard board, int length) {
        if (side.team.floorPlan() == null) {
            return;
        }
        side.engage(onFloor(side, clock, overtime, board), length);
    }

    private List<SimPlayer> onFloor(Side side, int clock, boolean overtime, Scoreboard board) {
        FloorPlan plan = side.team.floorPlan();
        List<String> ids;
        if (overtime) {
            ids = plan.overtime();
        } else if (clock <= FloorPlan.GARBAGE_SECONDS && Math.abs(board.home - board.away) >= FloorPlan.GARBAGE_MARGIN) {
            ids = plan.garbage();
        } else {
            int elapsed = Balance.GAME_SECONDS - clock;
            int segment = Math.min(FloorPlan.SEGMENTS - 1, Math.max(0, elapsed / (FloorPlan.SEGMENT_MINUTES * 60)));
            ids = plan.regulation().get(segment);
        }
        return side.resolve(ids);
    }

    private static double turnoverRate(Side offense, Side defense) {
        double pace = (Balance.paceFactor(offense.team.plan().pace()) + Balance.paceFactor(defense.team.plan().pace())) / 2.0;
        double rate = Balance.TURNOVER_BASE
                + (defense.perimeter - offense.handle) * Balance.TURNOVER_PER_POINT
                + (pace - 1.0) * Balance.TURNOVER_PACE
                + Balance.defenseTurnoverModifier(defense.team.plan().defense())
                - offense.chemistry * Balance.TURNOVER_PER_POINT;
        return clamp(rate, Balance.TURNOVER_MIN, Balance.TURNOVER_MAX);
    }

    private static double freeThrowRate(Side defense) {
        double rate = Balance.FT_RATE_BASE + Balance.defenseFreeThrowModifier(defense.team.plan().defense());
        return clamp(rate, Balance.FT_RATE_MIN, Balance.FT_RATE_MAX);
    }

    private static double offensiveReboundRate(Side offense, Side defense) {
        double rate = Balance.ORB_BASE + (offense.rebound - defense.rebound) * Balance.ORB_PER_POINT;
        return clamp(rate, Balance.ORB_MIN, Balance.ORB_MAX);
    }

    /** Half of the home-court margin, so the two ends together match {@link Balance#HOME_COURT}. */
    private static double homeCourt(boolean home) {
        return home ? Balance.HOME_COURT / 2.0 : 0;
    }

    private static double zoneOffense(SimPlayer shooter, Zone zone) {
        return switch (zone) {
            case RIM -> shooter.ratings().finishing();
            case MID -> shooter.ratings().midrange();
            case THREE -> shooter.ratings().three();
        };
    }

    private static double zoneDefense(Side defense, Zone zone) {
        double perimeter = defense.perimeter + defense.chemistry;
        double interior = defense.interior + defense.chemistry;
        return switch (zone) {
            case RIM -> interior;
            case MID -> (interior + perimeter) / 2.0;
            case THREE -> perimeter;
        };
    }

    private static double zoneBase(Zone zone) {
        return switch (zone) {
            case RIM -> Balance.MAKE_RIM;
            case MID -> Balance.MAKE_MID;
            case THREE -> Balance.MAKE_THREE;
        };
    }

    private static int[] possessionLengths(int trips) {
        return possessionLengths(trips, Balance.GAME_SECONDS);
    }

    private static int[] possessionLengths(int trips, int seconds) {
        int[] lengths = new int[trips];
        int base = seconds / trips;
        int extra = seconds % trips;
        for (int i = 0; i < trips; i++) {
            lengths[i] = base + (i < extra ? 1 : 0);
        }
        return lengths;
    }

    private static void addBox(List<BoxLine> box, Side side) {
        for (SimPlayer player : side.team.players()) {
            box.add(side.line(player).toBox(side.minutes(player)));
        }
    }

    private static int points(Side side) {
        int total = 0;
        for (SimPlayer player : side.team.players()) {
            total += side.line(player).points();
        }
        return total;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class Scoreboard {
        private int home;
        private int away;
        private final List<HighlightPicker.ScoringEvent> events = new ArrayList<>();

        private void score(boolean homeTeam, SimTeam team, SimPlayer player, int points, int clock) {
            if (homeTeam) {
                home += points;
            } else {
                away += points;
            }
            events.add(new HighlightPicker.ScoringEvent(
                    clock,
                    team.id(),
                    team.name(),
                    player.id(),
                    player.name(),
                    points,
                    home,
                    away
            ));
        }
    }

    private static final class Side {
        private final SimTeam team;
        private final List<SimPlayer> rotation;
        private final Map<String, Line> lines = new LinkedHashMap<>();
        private final Map<String, Integer> playedSeconds = new LinkedHashMap<>();
        private List<SimPlayer> playing;
        private double finishing;
        private double midrange;
        private double three;
        private double playmaking;
        private double handle;
        private double rebound;
        private double perimeter;
        private double interior;
        private double rimWeight;
        private double midWeight;
        private double chemistry;
        private final Map<String, Integer> together = new LinkedHashMap<>();

        private Side(SimTeam team) {
            this.team = team;
            List<SimPlayer> available = new ArrayList<>();
            for (SimPlayer player : team.players()) {
                lines.put(player.id(), new Line(player));
                if (player.minutes() > 0) {
                    available.add(player);
                }
            }
            if (available.isEmpty()) {
                throw new IllegalArgumentException(team.name() + " has an empty rotation");
            }
            this.rotation = List.copyOf(available);
            this.playing = this.rotation;
            rate(this.playing);
        }

        private List<SimPlayer> playing() {
            return playing;
        }

        private boolean scripted() {
            return team.floorPlan() != null;
        }

        private void engage(List<SimPlayer> onFloor, int seconds) {
            if (!scripted()) {
                return;
            }
            this.playing = List.copyOf(onFloor);
            for (SimPlayer player : onFloor) {
                playedSeconds.merge(player.id(), seconds, Integer::sum);
            }
            for (int i = 0; i < onFloor.size(); i++) {
                for (int j = i + 1; j < onFloor.size(); j++) {
                    together.merge(SharedMinutes.key(onFloor.get(i).id(), onFloor.get(j).id()), seconds, Integer::sum);
                }
            }
            rate(this.playing);
        }

        private Map<String, Integer> together() {
            return together;
        }

        private List<SimPlayer> resolve(List<String> ids) {
            List<SimPlayer> onFloor = new ArrayList<>();
            for (String id : ids) {
                SimPlayer player = null;
                for (SimPlayer candidate : team.players()) {
                    if (candidate.id().equals(id)) {
                        player = candidate;
                        break;
                    }
                }
                if (player == null) {
                    throw new IllegalArgumentException(team.name() + " is missing " + id);
                }
                onFloor.add(player);
            }
            return onFloor;
        }

        private int minutes(SimPlayer player) {
            if (!scripted()) {
                return player.minutes();
            }
            return (int) Math.round(playedSeconds.getOrDefault(player.id(), 0) / 60.0);
        }

        private void rate(List<SimPlayer> group) {
            this.finishing = skill(group, player -> player.ratings().finishing());
            this.midrange = skill(group, player -> player.ratings().midrange());
            this.three = skill(group, player -> player.ratings().three());
            this.playmaking = skill(group, player -> player.ratings().playmaking());
            this.handle = skill(group, player -> player.ratings().handle());
            this.rebound = skill(group, player -> player.ratings().rebound());
            this.perimeter = skill(group, player -> player.ratings().perimeterDefense());
            this.interior = skill(group, player -> player.ratings().interiorDefense());
            this.chemistry = scripted()
                    ? Chemistry.lineup(group, team.sharedMinutes())
                    : Chemistry.rotation(team.players(), team.sharedMinutes());
            double[] weights = blendShotWeights();
            this.rimWeight = weights[0];
            this.midWeight = weights[1];
        }

        private Line line(SimPlayer player) {
            return lines.get(player.id());
        }

        private double skill(List<SimPlayer> group, ToIntFunction<SimPlayer> rating) {
            double weighted = 0;
            double minutes = 0;
            for (SimPlayer player : group) {
                double share = scripted() ? 1 : player.minutes();
                double weight = share * Effectiveness.factor(player.ratings().stamina(), player.minutes());
                weighted += weight * rating.applyAsInt(player);
                minutes += weight;
            }
            return weighted / minutes;
        }

        private double[] blendShotWeights() {
            double rosterTotal = Math.max(1, finishing) + Math.max(1, midrange) + Math.max(1, three);
            double rosterRim = finishing / rosterTotal;
            double rosterMid = midrange / rosterTotal;
            double rosterThree = three / rosterTotal;
            double[] plan = Balance.planWeights(team.plan().shotDiet());
            double blend = team.tactician() ? Balance.TACTICIAN_PLAN_WEIGHT : Balance.PLAN_WEIGHT;
            double rim = blend * plan[0] + (1 - blend) * rosterRim;
            double mid = blend * plan[1] + (1 - blend) * rosterMid;
            double threeWeight = blend * plan[2] + (1 - blend) * rosterThree;
            double total = rim + mid + threeWeight;
            return new double[]{rim / total, mid / total, threeWeight / total};
        }
    }

    private static final class Line {
        private final SimPlayer player;
        private int rebounds;
        private int assists;
        private int steals;
        private int blocks;
        private int turnovers;
        private int fieldGoalsMade;
        private int fieldGoalsAttempted;
        private int threesMade;
        private int threesAttempted;
        private int freeThrowsMade;
        private int freeThrowsAttempted;

        private Line(SimPlayer player) {
            this.player = player;
        }

        private int points() {
            return 2 * (fieldGoalsMade - threesMade) + 3 * threesMade + freeThrowsMade;
        }

        private BoxLine toBox(int minutes) {
            if (threesMade > fieldGoalsMade || threesAttempted > fieldGoalsAttempted) {
                throw new IllegalStateException("three-point line exceeds field goals for " + player.name());
            }
            return new BoxLine(
                    player.id(),
                    player.name(),
                    player.teamId(),
                    minutes,
                    points(),
                    rebounds,
                    assists,
                    steals,
                    blocks,
                    turnovers,
                    fieldGoalsMade,
                    fieldGoalsAttempted,
                    threesMade,
                    threesAttempted,
                    freeThrowsMade,
                    freeThrowsAttempted
            );
        }
    }
}
