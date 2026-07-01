package com.example.bybitbot.strategy;

import com.example.bybitbot.config.BotConfig;
import com.example.bybitbot.exchange.bybit.BybitRestClient;
import com.example.bybitbot.model.Candle;
import com.example.bybitbot.model.TradeSignal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.logging.Logger;

public final class EmaCrossoverStrategy {
    private static final Logger LOGGER = Logger.getLogger(EmaCrossoverStrategy.class.getName());

    private static final Pattern KLINE_ROW = Pattern.compile(
            "\\[\"(\\d+)\",\"[^\"]+\",\"[^\"]+\",\"[^\"]+\",\"([^\"]+)\""
    );

    private final BybitRestClient bybit;
    private final BotConfig config;

    public EmaCrossoverStrategy(BybitRestClient bybit, BotConfig config) {
        this.bybit = bybit;
        this.config = config;
    }

    public StrategyResult analyze() throws Exception {
        return analyze(config.symbol());
    }

    public StrategyResult analyze(String symbol) throws Exception {
        List<Candle> candles = fetchCandles(symbol);
        if (candles.size() < config.emaSlowPeriod() + 2) {
            throw new IllegalStateException("Not enough candles for EMA strategy: " + candles.size());
        }

        List<Double> closes = new ArrayList<>();
        for (Candle candle : candles) {
            closes.add(candle.close());
        }

        double[] fast = ema(closes, config.emaFastPeriod());
        double[] slow = ema(closes, config.emaSlowPeriod());
        int last = closes.size() - 1;
        int previous = last - 1;

        TradeSignal signal = TradeSignal.HOLD;
        if (fast[previous] <= slow[previous] && fast[last] > slow[last]) {
            signal = TradeSignal.BUY;
        } else if (fast[previous] >= slow[previous] && fast[last] < slow[last]) {
            signal = TradeSignal.SELL;
        }

        StrategyResult result = new StrategyResult(
                signal,
                symbol,
                config.strategyInterval(),
                closes.get(last),
                fast[last],
                slow[last],
                candles.size()
        );
        LOGGER.info("Strategy signal: " + result);
        return result;
    }

    private List<Candle> fetchCandles() throws Exception {
        return fetchCandles(config.symbol());
    }

    private List<Candle> fetchCandles(String symbol) throws Exception {
        return loadCandles(symbol);
    }

    public List<Candle> loadCandles(String symbol) throws Exception {
        String body = bybit.getPublic("/v5/market/kline", Map.of(
                "category", config.category(),
                "symbol", symbol,
                "interval", config.strategyInterval(),
                "limit", String.valueOf(config.klineLimit())
        ));
        List<Candle> candles = parseCandles(body);
        candles.sort(Comparator.comparingLong(Candle::startMillis));
        LOGGER.fine("Loaded candles: symbol=" + symbol + ", count=" + candles.size());
        return candles;
    }

    public static double[] emaValues(List<Double> values, int period) {
        return ema(values, period);
    }

    private static List<Candle> parseCandles(String body) {
        List<Candle> candles = new ArrayList<>();
        Matcher matcher = KLINE_ROW.matcher(body);
        while (matcher.find()) {
            candles.add(new Candle(
                    Long.parseLong(matcher.group(1)),
                    Double.parseDouble(matcher.group(2))
            ));
        }
        if (candles.isEmpty()) {
            throw new IllegalStateException("Unable to parse kline response: " + body);
        }
        return candles;
    }

    private static double[] ema(List<Double> values, int period) {
        double[] result = new double[values.size()];
        double multiplier = 2.0 / (period + 1.0);
        result[0] = values.get(0);
        for (int index = 1; index < values.size(); index++) {
            result[index] = (values.get(index) - result[index - 1]) * multiplier + result[index - 1];
        }
        return result;
    }
}
