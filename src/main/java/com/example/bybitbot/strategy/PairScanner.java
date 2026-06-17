package com.example.bybitbot.strategy;

import com.example.bybitbot.config.BotConfig;
import com.example.bybitbot.model.TradeSignal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

public final class PairScanner {
    private static final Logger LOGGER = Logger.getLogger(PairScanner.class.getName());

    private final BotConfig config;
    private final EmaCrossoverStrategy strategy;

    public PairScanner(BotConfig config, EmaCrossoverStrategy strategy) {
        this.config = config;
        this.strategy = strategy;
    }

    public List<StrategyResult> scan() throws Exception {
        LOGGER.info("Scanning pairs: " + config.symbols());
        List<StrategyResult> results = new ArrayList<>();
        for (String symbol : config.symbols()) {
            try {
                results.add(strategy.analyze(symbol));
            } catch (Exception error) {
                LOGGER.warning("Pair scan failed: symbol=" + symbol + ", error=" + error.getMessage());
            }
        }
        results.sort(Comparator.comparingDouble(StrategyResult::score).reversed());
        LOGGER.info("Pair scan completed: resultCount=" + results.size());
        return results;
    }

    public Optional<StrategyResult> bestActionable() throws Exception {
        return scan().stream()
                .filter(result -> result.signal() != TradeSignal.HOLD)
                .findFirst();
    }
}
