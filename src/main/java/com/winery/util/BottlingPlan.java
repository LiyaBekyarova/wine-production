package com.winery.util;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BottlingPlan {

    private final long filledMl;
    private final Map<Integer, Integer> bottlesByVolumeMl;
}
