package com.winery.service;

public record LinearRegression(double slope, double intercept) {

    public static LinearRegression fit(double[] x, double[] y) {
        if (x.length != y.length || x.length < 2) {
            throw new IllegalArgumentException("Нужни са поне две точки.");
        }
        double meanX = 0;
        double meanY = 0;
        for (int i = 0; i < x.length; i++) {
            meanX += x[i];
            meanY += y[i];
        }
        meanX /= x.length;
        meanY /= x.length;

        double covariance = 0;
        double variance = 0;
        for (int i = 0; i < x.length; i++) {
            covariance += (x[i] - meanX) * (y[i] - meanY);
            variance += (x[i] - meanX) * (x[i] - meanX);
        }
        if (variance == 0) {
            throw new IllegalArgumentException("Всички точки са в един и същ момент.");
        }
        double slope = covariance / variance;
        return new LinearRegression(slope, meanY - slope * meanX);
    }

    public double predict(double x) {
        return intercept + slope * x;
    }

    public double solveFor(double y) {
        return (y - intercept) / slope;
    }
}
