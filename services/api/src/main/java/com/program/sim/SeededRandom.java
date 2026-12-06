package com.program.sim;

import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;

/**
 * java.util.Random is deterministic for a given seed. The seed is mixed first so that
 * seeds 1, 2, 3 are unrelated games. A raw linear congruential generator correlates
 * the first roll of consecutive seeds.
 */
public final class SeededRandom {

    private final Random random;

    public SeededRandom(long seed) {
        this.random = new Random(mix(seed));
    }

    static long mix(long seed) {
        long z = seed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public double nextDouble() {
        return random.nextDouble();
    }

    public double nextGaussian() {
        return random.nextGaussian();
    }

    public boolean chance(double probability) {
        return random.nextDouble() < probability;
    }

    public int between(int minInclusive, int maxInclusive) {
        if (maxInclusive < minInclusive) {
            throw new IllegalArgumentException("empty range");
        }
        return minInclusive + random.nextInt(maxInclusive - minInclusive + 1);
    }

    public <T> T weighted(List<T> items, ToDoubleFunction<T> weight) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("nothing to draw");
        }
        double total = 0;
        for (T item : items) {
            total += Math.max(0, weight.applyAsDouble(item));
        }
        if (total <= 0) {
            return items.get(random.nextInt(items.size()));
        }
        double roll = random.nextDouble() * total;
        for (T item : items) {
            roll -= Math.max(0, weight.applyAsDouble(item));
            if (roll < 0) {
                return item;
            }
        }
        return items.get(items.size() - 1);
    }
}
