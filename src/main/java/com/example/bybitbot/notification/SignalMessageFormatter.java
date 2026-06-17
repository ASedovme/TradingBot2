package com.example.bybitbot.notification;

import com.example.bybitbot.strategy.StrategyResult;

import java.util.List;

public final class SignalMessageFormatter {
    private SignalMessageFormatter() {
    }

    public static String singleSignal(StrategyResult result) {
        return "Bybit signal"
                + "\nSymbol: " + result.symbol()
                + "\nSignal: " + result.signal()
                + "\nInterval: " + result.interval()
                + "\nClose: " + result.close()
                + "\nScore: " + formatScore(result.score());
    }

    public static String scanResults(List<StrategyResult> results) {
        StringBuilder message = new StringBuilder("Bybit pair scan");
        int index = 1;
        for (StrategyResult result : results) {
            message.append("\n")
                    .append(index++)
                    .append(". ")
                    .append(result.symbol())
                    .append(" ")
                    .append(result.signal())
                    .append(" score=")
                    .append(formatScore(result.score()));
        }
        return message.toString();
    }

    public static String selectedPair(StrategyResult result, String side, boolean dryRun) {
        return "Bybit selected pair"
                + "\nSymbol: " + result.symbol()
                + "\nSignal: " + result.signal()
                + "\nSide: " + side
                + "\nDry run: " + dryRun
                + "\nScore: " + formatScore(result.score());
    }

    public static String noAction(String reason) {
        return "Bybit no action" + "\nReason: " + reason;
    }

    private static String formatScore(double score) {
        return String.format("%.6f", score);
    }
}
