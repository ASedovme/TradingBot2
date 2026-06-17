package com.example.bybitbot.model;

public final class Candle {
    private final long startMillis;
    private final double close;

    public Candle(long startMillis, double close) {
        this.startMillis = startMillis;
        this.close = close;
    }

    public long startMillis() {
        return startMillis;
    }

    public double close() {
        return close;
    }
}
