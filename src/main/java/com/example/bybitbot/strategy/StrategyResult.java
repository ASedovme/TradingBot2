package com.example.bybitbot.strategy;

import com.example.bybitbot.model.TradeSignal;

public final class StrategyResult {
    private final TradeSignal signal;
    private final String symbol;
    private final String interval;
    private final double close;
    private final double emaFast;
    private final double emaSlow;
    private final int candleCount;

    public StrategyResult(
            TradeSignal signal,
            String symbol,
            String interval,
            double close,
            double emaFast,
            double emaSlow,
            int candleCount
    ) {
        this.signal = signal;
        this.symbol = symbol;
        this.interval = interval;
        this.close = close;
        this.emaFast = emaFast;
        this.emaSlow = emaSlow;
        this.candleCount = candleCount;
    }

    public TradeSignal signal() {
        return signal;
    }

    public String symbol() {
        return symbol;
    }

    public String interval() {
        return interval;
    }

    public double close() {
        return close;
    }

    public double emaFast() {
        return emaFast;
    }

    public double emaSlow() {
        return emaSlow;
    }

    public int candleCount() {
        return candleCount;
    }

    public double score() {
        if (close == 0.0) {
            return 0.0;
        }
        return Math.abs(emaFast - emaSlow) / close;
    }

    @Override
    public String toString() {
        return "StrategyResult{"
                + "signal=" + signal
                + ", symbol='" + symbol + '\''
                + ", interval='" + interval + '\''
                + ", close=" + close
                + ", emaFast=" + emaFast
                + ", emaSlow=" + emaSlow
                + ", score=" + score()
                + ", candleCount=" + candleCount
                + '}';
    }
}
