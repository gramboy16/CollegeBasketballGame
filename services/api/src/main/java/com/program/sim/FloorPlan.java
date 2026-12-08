package com.program.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Regulation is twenty segments of two minutes. Overtime and garbage are one lineup each.
 * Player ids are the sim ids, which for a career roster are the player UUID strings.
 */
public record FloorPlan(List<List<String>> regulation, List<String> overtime, List<String> garbage) {

    public static final int SEGMENTS = 20;
    public static final int SEGMENT_MINUTES = 2;
    public static final int ON_FLOOR = 5;
    public static final int GARBAGE_MARGIN = 20;
    public static final int GARBAGE_SECONDS = 8 * 60;
    public static final int MAX_OVERTIMES = 4;
    public static final int OVERTIME_SECONDS = 5 * 60;

    public FloorPlan {
        if (regulation.size() != SEGMENTS) {
            throw new IllegalArgumentException("regulation has " + regulation.size() + " segments");
        }
        List<List<String>> copied = new ArrayList<>();
        for (List<String> segment : regulation) {
            requireFive(segment);
            copied.add(List.copyOf(segment));
        }
        requireFive(overtime);
        requireFive(garbage);
        regulation = List.copyOf(copied);
        overtime = List.copyOf(overtime);
        garbage = List.copyOf(garbage);
    }

    public static FloorPlan fromMinutes(List<String> ids, List<Integer> minutes) {
        if (ids.size() != minutes.size() || ids.size() < ON_FLOOR) {
            throw new IllegalArgumentException("need at least five players");
        }
        int[] remaining = new int[ids.size()];
        for (int i = 0; i < minutes.size(); i++) {
            remaining[i] = Math.max(0, minutes.get(i));
        }
        List<List<String>> regulation = new ArrayList<>();
        for (int segment = 0; segment < SEGMENTS; segment++) {
            List<Integer> order = order(remaining);
            List<String> five = new ArrayList<>();
            for (int seat = 0; seat < ON_FLOOR; seat++) {
                int index = order.get(seat);
                five.add(ids.get(index));
                remaining[index] = Math.max(0, remaining[index] - SEGMENT_MINUTES);
            }
            regulation.add(five);
        }
        List<String> leaders = leaders(ids, minutes);
        return new FloorPlan(regulation, leaders, leaders);
    }

    public Map<String, Integer> minutes() {
        Map<String, Integer> totals = new HashMap<>();
        for (List<String> segment : regulation) {
            for (String id : segment) {
                totals.merge(id, SEGMENT_MINUTES, Integer::sum);
            }
        }
        return totals;
    }

    private static List<String> leaders(List<String> ids, List<Integer> minutes) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingInt((Integer index) -> minutes.get(index)).reversed().thenComparingInt(index -> index));
        List<String> five = new ArrayList<>();
        for (int seat = 0; seat < ON_FLOOR; seat++) {
            five.add(ids.get(order.get(seat)));
        }
        return five;
    }

    private static List<Integer> order(int[] remaining) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < remaining.length; i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingInt((Integer index) -> remaining[index]).reversed().thenComparingInt(index -> index));
        return order;
    }

    private static void requireFive(List<String> lineup) {
        if (lineup.size() != ON_FLOOR || lineup.stream().distinct().count() != ON_FLOOR) {
            throw new IllegalArgumentException("a lineup is five different players");
        }
    }
}
