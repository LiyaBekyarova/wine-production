package com.winery.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BottlingOptimizer {

    public static final long MAX_VOLUME_ML = 20_000_000L;

    private BottlingOptimizer() {
    }

    public static BottlingPlan optimize(long volumeMl, Map<Integer, Integer> availableByVolumeMl) {
        if (volumeMl < 0 || volumeMl > MAX_VOLUME_ML) {
            throw new IllegalArgumentException("Volume must be between 0 and " + MAX_VOLUME_ML + " ml");
        }
        List<Integer> sizes = new ArrayList<>(availableByVolumeMl.keySet());
        sizes.sort(Collections.reverseOrder());

        long capacity = 0;
        for (int size : sizes) {
            capacity += (long) size * availableByVolumeMl.get(size);
        }
        int target = (int) Math.min(volumeMl, capacity);

        byte[] reachedBy = new byte[target + 1];
        Arrays.fill(reachedBy, (byte) -1);
        reachedBy[0] = Byte.MAX_VALUE;
        int[] usedOfCurrent = new int[target + 1];

        for (int i = 0; i < sizes.size(); i++) {
            int size = sizes.get(i);
            int available = availableByVolumeMl.get(size);
            Arrays.fill(usedOfCurrent, 0);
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
        for (int size : sizes) {
            counts.put(size, 0);
        }
        int remaining = best;
        while (remaining > 0) {
            int size = sizes.get(reachedBy[remaining]);
            counts.put(size, counts.get(size) + 1);
            remaining -= size;
        }
        return new BottlingPlan(best, counts);
    }
}
