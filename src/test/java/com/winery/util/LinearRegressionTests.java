package com.winery.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class LinearRegressionTests {

    @Test
    void recoversAnExactLine() {
        LinearRegression line = LinearRegression.fit(new double[] {0, 1, 2, 3}, new double[] {10, 8, 6, 4});

        assertThat(line.getSlope()).isCloseTo(-2, within(1e-9));
        assertThat(line.getIntercept()).isCloseTo(10, within(1e-9));
        assertThat(line.predict(4)).isCloseTo(2, within(1e-9));
        assertThat(line.solveFor(0)).isCloseTo(5, within(1e-9));
    }

    @Test
    void needsPointsAtDifferentTimes() {
        assertThatThrownBy(() -> LinearRegression.fit(new double[] {1, 1}, new double[] {3, 4}))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
