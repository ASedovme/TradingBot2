package com.example.bybitbot.service;

import com.example.bybitbot.config.BotConfig;
import com.example.bybitbot.exchange.bybit.BybitRestClient;

import java.util.logging.Logger;

public final class TradingService {
    private static final Logger LOGGER = Logger.getLogger(TradingService.class.getName());

    private final BotConfig config;
    private final BybitRestClient bybit;

    public TradingService(BotConfig config, BybitRestClient bybit) {
        this.config = config;
        this.bybit = bybit;
    }

    public String placeMarketOrder(String side) throws Exception {
        return placeMarketOrder(config.symbol(), side);
    }

    public String placeMarketOrder(String symbol, String side) throws Exception {
        String orderJson = marketOrderJson(symbol, side);
        if (config.dryRun()) {
            LOGGER.info("Dry-run order: symbol=" + symbol + ", side=" + side + ", qty=" + config.orderQty());
            return "BYBIT_DRY_RUN=true, order was not sent:" + System.lineSeparator() + orderJson;
        }
        LOGGER.warning("Sending LIVE market order: symbol=" + symbol + ", side=" + side + ", qty=" + config.orderQty());
        return bybit.postPrivate("/v5/order/create", orderJson);
    }

    public String marketOrderJson(String side) {
        return marketOrderJson(config.symbol(), side);
    }

    public String marketOrderJson(String symbol, String side) {
        return "{"
                + "\"category\":\"" + jsonEscape(config.category()) + "\","
                + "\"symbol\":\"" + jsonEscape(symbol) + "\","
                + "\"side\":\"" + jsonEscape(side) + "\","
                + "\"orderType\":\"Market\","
                + "\"qty\":\"" + jsonEscape(config.orderQty()) + "\""
                + "}";
    }

    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
