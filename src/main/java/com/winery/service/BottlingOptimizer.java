package com.winery.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BottlingOptimizer {

    public static final long MAX_VOLUME_ML = 20_000_000L;

    private BottlingOptimizer() {
    }

    public record Plan(long filledMl, Map<Integer, Integer> bottlesByVolumeMl) {
    }

    public static Plan optimize(long volumeMl, Map<Integer, Integer> availableByVolumeMl) {
        if (volumeMl < 0 || volumeMl > MAX_VOLUME_ML) {
            throw new IllegalArgumentException("Обемът трябва да е между 0 и " + MAX_VOLUME_ML + " ml.");
        }
        List<Integer> sizes = new ArrayList<>(availableByVolumeMl.keySet());
        sizes.sort(Comparator.reverseOrder());

        long capacity = 0;
        for (int size : sizes) {
            capacity += (long) size * availableByVolumeMl.get(size);
        }
        int target = (int) Math.min(volumeMl, capacity);

        byte[] reachedBy = new byte[target + 1];
        java.util.Arrays.fill(reachedBy, (byte) -1);
        reachedBy[0] = Byte.MAX_VALUE;
        int[] usedOfCurrent = new int[target + 1];

        for (int i = 0; i < sizes.size(); i++) {
            int size = sizes.get(i);
            int available = availableByVolumeMl.get(size);
            java.util.Arrays.fill(usedOfCurrent, 0);
            for (int v = size; v <= target; v++) {
                if (reachedBy[v] == -1 && reachedBy[v - size] != -1 && usedOfCurrent[v - size] < available) {
                    reachedBy[v] = (byte) i;
                    usedOfCurrent[v] = usedOfCurrent[v - size] + 1;
                }
            }
        }

        int best = target;
        while (reachedBy[best] == -1) {
            best--;
        }

        Map<Integer, Integer> counts = new LinkedHashMap<>();
        sizes.forEach(size -> counts.put(size, 0));
        for (int v = best; v > 0;) {
            int size = sizes.get(reachedBy[v]);
            counts.merge(size, 1, Integer::sum);
            v -= size;
        }
        return new Plan(best, counts);
    }
}
