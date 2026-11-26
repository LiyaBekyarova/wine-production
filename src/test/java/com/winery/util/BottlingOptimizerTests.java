package com.winery.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class BottlingOptimizerTests {

    private static final Map<Integer, Integer> PLENTY = Map.of(750, 1000, 375, 1000, 200, 1000, 187, 1000);

    @Test
    void exactMultipleUsesLargeBottles() {
        BottlingPlan plan = BottlingOptimizer.optimize(7500, PLENTY);

        assertThat(plan.getFilledMl()).isEqualTo(7500);
        assertThat(plan.getBottlesByVolumeMl()).containsEntry(750, 10).containsEntry(375, 0)
                .containsEntry(200, 0).containsEntry(187, 0);
    }

    @Test
    void combinesSizesToAvoidLeftover() {
        BottlingPlan plan = BottlingOptimizer.optimize(1137, PLENTY);

        assertThat(plan.getFilledMl()).isEqualTo(1137);
        assertThat(plan.getBottlesByVolumeMl()).containsEntry(750, 1).containsEntry(200, 1).containsEntry(187, 1);
    }

    @Test
    void respectsAvailableBottleCounts() {
        BottlingPlan plan = BottlingOptimizer.optimize(3000, Map.of(750, 2, 375, 1, 200, 0, 187, 0));

        assertThat(plan.getFilledMl()).isEqualTo(1875);
        assertThat(plan.getBottlesByVolumeMl()).containsEntry(750, 2).containsEntry(375, 1);
    }

    @Test
    void leavesUnavoidableRemainder() {
        BottlingPlan plan = BottlingOptimizer.optimize(100, PLENTY);

        assertThat(plan.getFilledMl()).isZero();
        assertThat(plan.getBottlesByVolumeMl().values()).containsOnly(0);
    }

    @Test
    void matchesBruteForceAndNeverExceedsStockOrVolume() {
        Map<Integer, Integer> available = Map.of(750, 3, 375, 2, 200, 5, 187, 4);
        for (int volume = 0; volume <= 6000; volume += 37) {
            BottlingPlan plan = BottlingOptimizer.optimize(volume, available);

            long sum = plan.getBottlesByVolumeMl().entrySet().stream()
                    .mapToLong(entry -> (long) entry.getKey() * entry.getValue()).sum();
            assertThat(sum).isEqualTo(plan.getFilledMl()).isLessThanOrEqualTo(volume);
            plan.getBottlesByVolumeMl()
                    .forEach((size, count) -> assertThat(count).isBetween(0, available.get(size)));
            assertThat(plan.getFilledMl()).isEqualTo(bruteForceBest(volume, available));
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
