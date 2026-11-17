package com.winery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class BottlingOptimizerTests {

    private static final Map<Integer, Integer> PLENTY = Map.of(750, 1000, 375, 1000, 200, 1000, 187, 1000);

    @Test
    void exactMultipleUsesLargeBottles() {
        BottlingOptimizer.Plan plan = BottlingOptimizer.optimize(7500, PLENTY);

        assertThat(plan.filledMl()).isEqualTo(7500);
        assertThat(plan.bottlesByVolumeMl()).containsEntry(750, 10).containsEntry(375, 0)
                .containsEntry(200, 0).containsEntry(187, 0);
    }

    @Test
    void combinesSizesToAvoidLeftover() {
        BottlingOptimizer.Plan plan = BottlingOptimizer.optimize(1137, PLENTY);

        assertThat(plan.filledMl()).isEqualTo(1137);
        assertThat(plan.bottlesByVolumeMl()).containsEntry(750, 1).containsEntry(200, 1).containsEntry(187, 1);
    }

    @Test
    void respectsAvailableBottleCounts() {
        BottlingOptimizer.Plan plan = BottlingOptimizer.optimize(3000, Map.of(750, 2, 375, 1, 200, 0, 187, 0));

        assertThat(plan.filledMl()).isEqualTo(1875);
        assertThat(plan.bottlesByVolumeMl()).containsEntry(750, 2).containsEntry(375, 1);
    }

    @Test
    void leavesUnavoidableRemainder() {
        BottlingOptimizer.Plan plan = BottlingOptimizer.optimize(100, PLENTY);

        assertThat(plan.filledMl()).isZero();
        assertThat(plan.bottlesByVolumeMl().values()).containsOnly(0);
    }

    @Test
    void neverUsesMoreBottlesThanAvailableOrMoreWineThanGiven() {
        Map<Integer, Integer> available = Map.of(750, 3, 375, 2, 200, 5, 187, 4);
        for (int volume = 0; volume <= 6000; volume += 37) {
            BottlingOptimizer.Plan plan = BottlingOptimizer.optimize(volume, available);

            long sum = plan.bottlesByVolumeMl().entrySet().stream()
                    .mapToLong(e -> (long) e.getKey() * e.getValue()).sum();
            assertThat(sum).isEqualTo(plan.filledMl()).isLessThanOrEqualTo(volume);
            plan.bottlesByVolumeMl().forEach((size, count) -> assertThat(count).isBetween(0, available.get(size)));
            assertThat(plan.filledMl()).isEqualTo(bruteForceBest(volume, available));
        }
    }

    @Test
    void rejectsVolumeAboveLimit() {
        assertThatThrownBy(() -> BottlingOptimizer.optimize(BottlingOptimizer.MAX_VOLUME_ML + 1, PLENTY))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static long bruteForceBest(int volume, Map<Integer, Integer> available) {
        long best = 0;
        for (int a = 0; a <= available.get(750); a++) {
            for (int b = 0; b <= available.get(375); b++) {
                for (int c = 0; c <= available.get(200); c++) {
                    for (int d = 0; d <= available.get(187); d++) {
                        long sum = 750L * a + 375L * b + 200L * c + 187L * d;
                        if (sum <= volume && sum > best) {
                            best = sum;
                        }
                    }
                }
            }
        }
        return best;
    }
}
