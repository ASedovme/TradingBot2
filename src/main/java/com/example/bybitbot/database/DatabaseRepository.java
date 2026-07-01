package com.example.bybitbot.database;

import com.example.bybitbot.backtest.BacktestResult;
import com.example.bybitbot.strategy.StrategyResult;
import com.example.bybitbot.risk.TradePlan;

import java.util.List;

public interface DatabaseRepository {
    void initialize();

    void saveStrategySignal(String command, StrategyResult result);

    void savePairScan(String command, List<StrategyResult> results);

    void saveOrderAttempt(String command, String symbol, String side, boolean dryRun, String response);

    void saveTradePlan(String command, TradePlan plan);

    void saveBacktestResult(String command, BacktestResult result);

    static DatabaseRepository noop() {
        return new DatabaseRepository() {
            @Override
            public void initialize() {
            }

            @Override
            public void saveStrategySignal(String command, StrategyResult result) {
            }

            @Override
            public void savePairScan(String command, List<StrategyResult> results) {
            }

            @Override
            public void saveOrderAttempt(String command, String symbol, String side, boolean dryRun, String response) {
            }

            @Override
            public void saveTradePlan(String command, TradePlan plan) {
            }

            @Override
            public void saveBacktestResult(String command, BacktestResult result) {
            }
        };
    }
}
