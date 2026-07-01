package com.example.bybitbot.backtest;

import com.example.bybitbot.config.BotConfig;
import com.example.bybitbot.model.Candle;
import com.example.bybitbot.strategy.EmaCrossoverStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class BacktestService {
    private final BotConfig config;
    private final EmaCrossoverStrategy strategy;

    public BacktestService(BotConfig config, EmaCrossoverStrategy strategy) {
        this.config = config;
        this.strategy = strategy;
    }

    public BacktestResult run(String symbol) throws Exception {
        List<Candle> candles = strategy.loadCandles(symbol);
        List<Double> closes = new ArrayList<>();
        for (Candle candle : candles) {
            closes.add(candle.close());
        }

        double[] fast = EmaCrossoverStrategy.emaValues(closes, config.emaFastPeriod());
        double[] slow = EmaCrossoverStrategy.emaValues(closes, config.emaSlowPeriod());
        boolean inLong = false;
        double entry = 0.0;
        int trades = 0;
        int wins = 0;
        int losses = 0;
        double equity = 100.0;
        double peak = equity;
        double maxDrawdownPct = 0.0;

        for (int index = 1; index < closes.size(); index++) {
            double close = closes.get(index);
            boolean crossUp = fast[index - 1] <= slow[index - 1] && fast[index] > slow[index];
            boolean crossDown = fast[index - 1] >= slow[index - 1] && fast[index] < slow[index];

            if (!inLong && crossUp) {
                inLong = true;
                entry = close;
            } else if (inLong && crossDown) {
                double pnlPct = ((close - entry) / entry) * 100.0;
                equity *= 1.0 + pnlPct / 100.0;
                trades++;
                if (pnlPct > 0.0) {
                    wins++;
                } else {
                    losses++;
                }
                peak = Math.max(peak, equity);
                maxDrawdownPct = Math.max(maxDrawdownPct, ((peak - equity) / peak) * 100.0);
                inLong = false;
            }
        }

        double netPnlPct = equity - 100.0;
        return new BacktestResult(symbol, trades, wins, losses, round(netPnlPct), round(maxDrawdownPct));
    }

    private static double round(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }
}
