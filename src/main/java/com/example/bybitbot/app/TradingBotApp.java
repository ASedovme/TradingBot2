package com.example.bybitbot.app;

import com.example.bybitbot.backtest.BacktestResult;
import com.example.bybitbot.backtest.BacktestService;
import com.example.bybitbot.config.BotConfig;
import com.example.bybitbot.config.LoggingConfig;
import com.example.bybitbot.database.DatabaseRepository;
import com.example.bybitbot.database.JdbcDatabaseRepository;
import com.example.bybitbot.exchange.bybit.BybitRestClient;
import com.example.bybitbot.model.TradeSignal;
import com.example.bybitbot.notification.Notifier;
import com.example.bybitbot.notification.SignalMessageFormatter;
import com.example.bybitbot.notification.TelegramNotifier;
import com.example.bybitbot.risk.RiskManager;
import com.example.bybitbot.risk.TradePlan;
import com.example.bybitbot.service.TradingService;
import com.example.bybitbot.strategy.EmaCrossoverStrategy;
import com.example.bybitbot.strategy.PairScanner;
import com.example.bybitbot.strategy.StrategyResult;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

public final class TradingBotApp {
    private static final Logger LOGGER = Logger.getLogger(TradingBotApp.class.getName());

    private TradingBotApp() {
    }

    public static void main(String[] args) throws Exception {
        BotConfig config = BotConfig.fromEnvironment();
        LoggingConfig.configure(config);
        BybitRestClient bybit = new BybitRestClient(config);
        EmaCrossoverStrategy strategy = new EmaCrossoverStrategy(bybit, config);
        BacktestService backtest = new BacktestService(config, strategy);
        PairScanner scanner = new PairScanner(config, strategy);
        TradingService trading = new TradingService(config, bybit);
        RiskManager riskManager = new RiskManager(config);
        Notifier notifier = TelegramNotifier.fromConfig(config);
        DatabaseRepository database = JdbcDatabaseRepository.fromConfig(config);
        database.initialize();
        String command = args.length == 0 ? "time" : args[0];
        LOGGER.info("Starting command=" + command
                + ", category=" + config.category()
                + ", symbol=" + config.symbol()
                + ", symbols=" + config.symbols()
                + ", dryRun=" + config.dryRun());

        switch (command) {
            case "time":
                System.out.println(bybit.getPublic("/v5/market/time", Map.of()));
                break;
            case "ticker":
                System.out.println(bybit.getPublic("/v5/market/tickers", Map.of(
                        "category", config.category(),
                        "symbol", config.symbol()
                )));
                break;
            case "balance":
                System.out.println(bybit.getPrivate("/v5/account/wallet-balance", Map.of(
                        "accountType", "UNIFIED"
                )));
                break;
            case "signal":
                StrategyResult signal = strategy.analyze();
                System.out.println(signal);
                database.saveStrategySignal(command, signal);
                notifier.send(SignalMessageFormatter.singleSignal(signal));
                break;
            case "scan":
                List<StrategyResult> scanResults = scanner.scan();
                printScan(scanResults);
                database.savePairScan(command, scanResults);
                notifier.send(SignalMessageFormatter.scanResults(scanResults));
                break;
            case "run-strategy":
                runStrategy(strategy, trading, notifier, database, riskManager, config, command);
                break;
            case "run-best":
                runBest(scanner, trading, notifier, database, riskManager, config, command);
                break;
            case "backtest":
                BacktestResult backtestResult = backtest.run(config.symbol());
                System.out.println(backtestResult);
                database.saveBacktestResult(command, backtestResult);
                break;
            case "dry-run-order":
                System.out.println(trading.marketOrderJson(readSide(args)));
                break;
            case "place-market":
                System.out.println(trading.placeMarketOrder(readSide(args)));
                break;
            default:
                printUsage();
        }
    }

    private static void printScan(List<StrategyResult> results) {
        for (StrategyResult result : results) {
            System.out.println(result);
        }
    }

    private static void runStrategy(
            EmaCrossoverStrategy strategy,
            TradingService trading,
            Notifier notifier,
            DatabaseRepository database,
            RiskManager riskManager,
            BotConfig config,
            String command
    ) throws Exception {
        StrategyResult result = strategy.analyze();
        System.out.println(result);
        database.saveStrategySignal(command, result);
        if (result.signal() == TradeSignal.HOLD) {
            LOGGER.info("No order for single-symbol strategy: signal=HOLD");
            System.out.println("No order: signal is HOLD.");
            notifier.send(SignalMessageFormatter.noAction(result.symbol() + " signal is HOLD"));
            return;
        }
        String side = result.signal() == TradeSignal.BUY ? "Buy" : "Sell";
        TradePlan plan = riskManager.plan(result, side);
        System.out.println(plan);
        database.saveTradePlan(command, plan);
        if (!plan.allowed()) {
            String response = "No order: " + plan.reason();
            notifier.send(SignalMessageFormatter.noAction(response));
            database.saveOrderAttempt(command, result.symbol(), side, config.dryRun(), response);
            System.out.println(response);
            return;
        }
        notifier.send(SignalMessageFormatter.selectedPair(result, side, config.dryRun()));
        String response = trading.placePlannedMarketOrder(plan);
        database.saveOrderAttempt(command, result.symbol(), side, config.dryRun(), response);
        System.out.println(response);
    }

    private static void runBest(
            PairScanner scanner,
            TradingService trading,
            Notifier notifier,
            DatabaseRepository database,
            RiskManager riskManager,
            BotConfig config,
            String command
    ) throws Exception {
        List<StrategyResult> results = scanner.scan();
        printScan(results);
        database.savePairScan(command, results);
        notifier.send(SignalMessageFormatter.scanResults(results));
        Optional<StrategyResult> best = results.stream()
                .filter(result -> result.signal() != TradeSignal.HOLD)
                .findFirst();
        if (best.isEmpty()) {
            LOGGER.info("No order for multi-pair strategy: all scanned pairs are HOLD");
            System.out.println("No order: all scanned pairs are HOLD.");
            notifier.send(SignalMessageFormatter.noAction("all scanned pairs are HOLD"));
            return;
        }

        StrategyResult result = best.get();
        String side = result.signal() == TradeSignal.BUY ? "Buy" : "Sell";
        LOGGER.info("Selected pair=" + result.symbol() + ", signal=" + result.signal() + ", side=" + side);
        System.out.println("Selected pair: " + result.symbol() + " / " + result.signal());
        TradePlan plan = riskManager.plan(result, side);
        System.out.println(plan);
        database.saveTradePlan(command, plan);
        if (!plan.allowed()) {
            String response = "No order: " + plan.reason();
            notifier.send(SignalMessageFormatter.noAction(response));
            database.saveOrderAttempt(command, result.symbol(), side, config.dryRun(), response);
            System.out.println(response);
            return;
        }
        notifier.send(SignalMessageFormatter.selectedPair(result, side, config.dryRun()));
        String response = trading.placePlannedMarketOrder(plan);
        database.saveOrderAttempt(command, result.symbol(), side, config.dryRun(), response);
        System.out.println(response);
    }

    private static String readSide(String[] args) {
        if (args.length < 2) {
            return "Buy";
        }
        String side = args[1];
        if (!side.equals("Buy") && !side.equals("Sell")) {
            throw new IllegalArgumentException("Side must be Buy or Sell.");
        }
        return side;
    }

    private static void printUsage() {
        System.out.println("Commands:");
        System.out.println("  time");
        System.out.println("  ticker");
        System.out.println("  balance");
        System.out.println("  signal");
        System.out.println("  scan");
        System.out.println("  run-strategy");
        System.out.println("  run-best");
        System.out.println("  backtest");
        System.out.println("  dry-run-order Buy|Sell");
        System.out.println("  place-market Buy|Sell");
    }
}
