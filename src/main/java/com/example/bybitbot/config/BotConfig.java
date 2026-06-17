package com.example.bybitbot.config;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BotConfig {
    private static final String TESTNET_BASE_URL = "https://api-testnet.bybit.com";
    private static final String MAINNET_BASE_URL = "https://api.bybit.com";

    private final String apiKey;
    private final String apiSecret;
    private final URI baseUri;
    private final boolean dryRun;
    private final String category;
    private final String symbol;
    private final List<String> symbols;
    private final String orderQty;
    private final long recvWindowMillis;
    private final String strategyInterval;
    private final int emaFastPeriod;
    private final int emaSlowPeriod;
    private final int klineLimit;
    private final String logLevel;
    private final String logFile;
    private final String telegramBotToken;
    private final String telegramChatId;
    private final boolean telegramEnabled;

    private BotConfig(
            String apiKey,
            String apiSecret,
            URI baseUri,
            boolean dryRun,
            String category,
            String symbol,
            List<String> symbols,
            String orderQty,
            long recvWindowMillis,
            String strategyInterval,
            int emaFastPeriod,
            int emaSlowPeriod,
            int klineLimit,
            String logLevel,
            String logFile,
            String telegramBotToken,
            String telegramChatId,
            boolean telegramEnabled
    ) {
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
        this.baseUri = baseUri;
        this.dryRun = dryRun;
        this.category = category;
        this.symbol = symbol;
        this.symbols = symbols;
        this.orderQty = orderQty;
        this.recvWindowMillis = recvWindowMillis;
        this.strategyInterval = strategyInterval;
        this.emaFastPeriod = emaFastPeriod;
        this.emaSlowPeriod = emaSlowPeriod;
        this.klineLimit = klineLimit;
        this.logLevel = logLevel;
        this.logFile = logFile;
        this.telegramBotToken = telegramBotToken;
        this.telegramChatId = telegramChatId;
        this.telegramEnabled = telegramEnabled;
    }

    public static BotConfig fromEnvironment() {
        boolean testnet = readBoolean("BYBIT_TESTNET", true);
        int emaFastPeriod = readInt("BYBIT_EMA_FAST", 20);
        int emaSlowPeriod = readInt("BYBIT_EMA_SLOW", 50);
        if (emaFastPeriod <= 0 || emaSlowPeriod <= 0 || emaFastPeriod >= emaSlowPeriod) {
            throw new IllegalArgumentException("Expected 0 < BYBIT_EMA_FAST < BYBIT_EMA_SLOW.");
        }
        String symbol = read("BYBIT_SYMBOL", "BTCUSDT");
        return new BotConfig(
                read("BYBIT_API_KEY", ""),
                read("BYBIT_API_SECRET", ""),
                URI.create(read("BYBIT_BASE_URL", testnet ? TESTNET_BASE_URL : MAINNET_BASE_URL)),
                readBoolean("BYBIT_DRY_RUN", true),
                read("BYBIT_CATEGORY", "linear"),
                symbol,
                readSymbols("BYBIT_SYMBOLS", symbol),
                read("BYBIT_ORDER_QTY", "0.001"),
                readLong("BYBIT_RECV_WINDOW_MS", 5000),
                read("BYBIT_STRATEGY_INTERVAL", "15"),
                emaFastPeriod,
                emaSlowPeriod,
                readInt("BYBIT_KLINE_LIMIT", Math.max(emaSlowPeriod * 4, 100)),
                read("BYBIT_LOG_LEVEL", "INFO"),
                read("BYBIT_LOG_FILE", ""),
                read("TELEGRAM_BOT_TOKEN", ""),
                read("TELEGRAM_CHAT_ID", ""),
                readBoolean("TELEGRAM_ENABLED", true)
        );
    }

    public void requireApiCredentials() {
        if (apiKey.isBlank() || apiSecret.isBlank()) {
            throw new IllegalStateException("Set BYBIT_API_KEY and BYBIT_API_SECRET before calling private endpoints.");
        }
    }

    public String apiKey() {
        return apiKey;
    }

    public String apiSecret() {
        return apiSecret;
    }

    public URI baseUri() {
        return baseUri;
    }

    public boolean dryRun() {
        return dryRun;
    }

    public String category() {
        return category;
    }

    public String symbol() {
        return symbol;
    }

    public List<String> symbols() {
        return symbols;
    }

    public String orderQty() {
        return orderQty;
    }

    public long recvWindowMillis() {
        return recvWindowMillis;
    }

    public String strategyInterval() {
        return strategyInterval;
    }

    public int emaFastPeriod() {
        return emaFastPeriod;
    }

    public int emaSlowPeriod() {
        return emaSlowPeriod;
    }

    public int klineLimit() {
        return klineLimit;
    }

    public String logLevel() {
        return logLevel;
    }

    public String logFile() {
        return logFile;
    }

    public String telegramBotToken() {
        return telegramBotToken;
    }

    public String telegramChatId() {
        return telegramChatId;
    }

    public boolean telegramEnabled() {
        return telegramEnabled;
    }

    public boolean telegramConfigured() {
        return telegramEnabled && !telegramBotToken.isBlank() && !telegramChatId.isBlank();
    }

    private static String read(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static boolean readBoolean(String name, boolean defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : Boolean.parseBoolean(value.trim());
    }

    private static int readInt(String name, int defaultValue) {
        return Integer.parseInt(read(name, String.valueOf(defaultValue)));
    }

    private static long readLong(String name, long defaultValue) {
        return Long.parseLong(read(name, String.valueOf(defaultValue)));
    }

    private static List<String> readSymbols(String name, String defaultSymbol) {
        String value = read(name, defaultSymbol);
        String[] parts = value.split(",");
        List<String> symbols = new ArrayList<>();
        for (String part : parts) {
            String symbol = part.trim().toUpperCase();
            if (!symbol.isBlank() && !symbols.contains(symbol)) {
                symbols.add(symbol);
            }
        }
        if (symbols.isEmpty()) {
            symbols.add(defaultSymbol);
        }
        return Collections.unmodifiableList(symbols);
    }
}
