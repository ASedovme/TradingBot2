package com.example.bybitbot.risk;

public final class TradePlan {
    private final String symbol;
    private final String side;
    private final double entryPrice;
    private final double quantity;
    private final double stopLoss;
    private final double takeProfit;
    private final double riskUsdt;
    private final double rewardUsdt;
    private final boolean allowed;
    private final String reason;

    public TradePlan(
            String symbol,
            String side,
            double entryPrice,
            double quantity,
            double stopLoss,
            double takeProfit,
            double riskUsdt,
            double rewardUsdt,
            boolean allowed,
            String reason
    ) {
        this.symbol = symbol;
        this.side = side;
        this.entryPrice = entryPrice;
        this.quantity = quantity;
        this.stopLoss = stopLoss;
        this.takeProfit = takeProfit;
        this.riskUsdt = riskUsdt;
        this.rewardUsdt = rewardUsdt;
        this.allowed = allowed;
        this.reason = reason;
    }

    public String symbol() {
        return symbol;
    }

    public String side() {
        return side;
    }

    public double entryPrice() {
        return entryPrice;
    }

    public double quantity() {
        return quantity;
    }

    public double stopLoss() {
        return stopLoss;
    }

    public double takeProfit() {
        return takeProfit;
    }

    public double riskUsdt() {
        return riskUsdt;
    }

    public double rewardUsdt() {
        return rewardUsdt;
    }

    public boolean allowed() {
        return allowed;
    }

    public String reason() {
        return reason;
    }

    @Override
    public String toString() {
        return "TradePlan{"
                + "symbol='" + symbol + '\''
                + ", side='" + side + '\''
                + ", entryPrice=" + entryPrice
                + ", quantity=" + quantity
                + ", stopLoss=" + stopLoss
                + ", takeProfit=" + takeProfit
                + ", riskUsdt=" + riskUsdt
                + ", rewardUsdt=" + rewardUsdt
                + ", allowed=" + allowed
                + ", reason='" + reason + '\''
                + '}';
    }
}
