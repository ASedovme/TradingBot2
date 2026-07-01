package com.example.bybitbot.backtest;

public final class BacktestResult {
    private final String symbol;
    private final int trades;
    private final int wins;
    private final int losses;
    private final double netPnlPct;
    private final double maxDrawdownPct;

    public BacktestResult(String symbol, int trades, int wins, int losses, double netPnlPct, double maxDrawdownPct) {
        this.symbol = symbol;
        this.trades = trades;
        this.wins = wins;
        this.losses = losses;
        this.netPnlPct = netPnlPct;
        this.maxDrawdownPct = maxDrawdownPct;
    }

    public String symbol() {
        return symbol;
    }

    public int trades() {
        return trades;
    }

    public int wins() {
        return wins;
    }

    public int losses() {
        return losses;
    }

    public double netPnlPct() {
        return netPnlPct;
    }

    public double maxDrawdownPct() {
        return maxDrawdownPct;
    }

    @Override
    public String toString() {
        return "BacktestResult{"
                + "symbol='" + symbol + '\''
                + ", trades=" + trades
                + ", wins=" + wins
                + ", losses=" + losses
                + ", netPnlPct=" + netPnlPct
                + ", maxDrawdownPct=" + maxDrawdownPct
                + '}';
    }
}
