package com.example.bybitbot.risk;

import com.example.bybitbot.config.BotConfig;
import com.example.bybitbot.strategy.StrategyResult;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class RiskManager {
    private final BotConfig config;

    public RiskManager(BotConfig config) {
        this.config = config;
    }

    public TradePlan plan(StrategyResult signal, String side) {
        if (signal.score() < config.minSignalScore()) {
            return blocked(signal.symbol(), side, signal.close(), "signal score below MIN_SIGNAL_SCORE");
        }
        if (config.stopLossPct() <= 0.0 || config.takeProfitPct() <= 0.0) {
            return blocked(signal.symbol(), side, signal.close(), "STOP_LOSS_PCT and TAKE_PROFIT_PCT must be positive");
        }

        double entry = signal.close();
        double stopLoss = side.equals("Buy")
                ? entry * (1.0 - config.stopLossPct() / 100.0)
                : entry * (1.0 + config.stopLossPct() / 100.0);
        double takeProfit = side.equals("Buy")
                ? entry * (1.0 + config.takeProfitPct() / 100.0)
                : entry * (1.0 - config.takeProfitPct() / 100.0);
        double quantity = config.riskSizingEnabled()
                ? riskBasedQuantity(entry)
                : Double.parseDouble(config.orderQty());
        quantity = clamp(quantity, config.minOrderQty(), config.maxOrderQty());

        double riskUsdt = Math.abs(entry - stopLoss) * quantity;
        double rewardUsdt = Math.abs(takeProfit - entry) * quantity;
        return new TradePlan(
                signal.symbol(),
                side,
                round(entry, 6),
                round(quantity, 6),
                round(stopLoss, 6),
                round(takeProfit, 6),
                round(riskUsdt, 4),
                round(rewardUsdt, 4),
                true,
                "ok"
        );
    }

    private double riskBasedQuantity(double entryPrice) {
        double riskUsdt = config.accountEquityUsdt() * (config.riskPerTradePct() / 100.0);
        double stopDistanceUsdt = entryPrice * (config.stopLossPct() / 100.0);
        if (stopDistanceUsdt <= 0.0) {
            return 0.0;
        }
        return riskUsdt / stopDistanceUsdt;
    }

    private static TradePlan blocked(String symbol, String side, double entry, String reason) {
        return new TradePlan(symbol, side, entry, 0.0, 0.0, 0.0, 0.0, 0.0, false, reason);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }
}
