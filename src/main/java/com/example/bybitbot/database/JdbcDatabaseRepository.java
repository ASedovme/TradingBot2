package com.example.bybitbot.database;

import com.example.bybitbot.backtest.BacktestResult;
import com.example.bybitbot.config.BotConfig;
import com.example.bybitbot.risk.TradePlan;
import com.example.bybitbot.strategy.StrategyResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public final class JdbcDatabaseRepository implements DatabaseRepository {
    private static final Logger LOGGER = Logger.getLogger(JdbcDatabaseRepository.class.getName());

    private final BotConfig config;

    private JdbcDatabaseRepository(BotConfig config) {
        this.config = config;
    }

    public static DatabaseRepository fromConfig(BotConfig config) {
        if (!config.databaseConfigured()) {
            LOGGER.info("Database persistence disabled or not configured.");
            return DatabaseRepository.noop();
        }
        return new JdbcDatabaseRepository(config);
    }

    @Override
    public void initialize() {
        if (!config.databaseAutoCreate()) {
            return;
        }
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("create table if not exists strategy_signals ("
                    + "id bigserial primary key,"
                    + "created_at timestamptz not null default now(),"
                    + "command varchar(64) not null,"
                    + "symbol varchar(32) not null,"
                    + "signal varchar(16) not null,"
                    + "interval_value varchar(16) not null,"
                    + "close_price numeric(24, 10) not null,"
                    + "ema_fast numeric(24, 10) not null,"
                    + "ema_slow numeric(24, 10) not null,"
                    + "score numeric(24, 12) not null,"
                    + "candle_count integer not null"
                    + ")");
            statement.executeUpdate("create table if not exists pair_scans ("
                    + "id bigserial primary key,"
                    + "scan_id varchar(64) not null,"
                    + "created_at timestamptz not null default now(),"
                    + "command varchar(64) not null,"
                    + "rank integer not null,"
                    + "symbol varchar(32) not null,"
                    + "signal varchar(16) not null,"
                    + "score numeric(24, 12) not null,"
                    + "close_price numeric(24, 10) not null"
                    + ")");
            statement.executeUpdate("create table if not exists order_attempts ("
                    + "id bigserial primary key,"
                    + "created_at timestamptz not null default now(),"
                    + "command varchar(64) not null,"
                    + "symbol varchar(32) not null,"
                    + "side varchar(8) not null,"
                    + "dry_run boolean not null,"
                    + "response text not null"
                    + ")");
            statement.executeUpdate("create table if not exists trade_plans ("
                    + "id bigserial primary key,"
                    + "created_at timestamptz not null default now(),"
                    + "command varchar(64) not null,"
                    + "symbol varchar(32) not null,"
                    + "side varchar(8) not null,"
                    + "entry_price numeric(24, 10) not null,"
                    + "quantity numeric(24, 10) not null,"
                    + "stop_loss numeric(24, 10) not null,"
                    + "take_profit numeric(24, 10) not null,"
                    + "risk_usdt numeric(24, 10) not null,"
                    + "reward_usdt numeric(24, 10) not null,"
                    + "allowed boolean not null,"
                    + "reason text not null"
                    + ")");
            statement.executeUpdate("create table if not exists backtest_runs ("
                    + "id bigserial primary key,"
                    + "created_at timestamptz not null default now(),"
                    + "command varchar(64) not null,"
                    + "symbol varchar(32) not null,"
                    + "trades integer not null,"
                    + "wins integer not null,"
                    + "losses integer not null,"
                    + "net_pnl_pct numeric(24, 10) not null,"
                    + "max_drawdown_pct numeric(24, 10) not null"
                    + ")");
            LOGGER.info("Database schema initialized.");
        } catch (SQLException error) {
            LOGGER.warning("Database initialization failed: " + error.getMessage());
        }
    }

    @Override
    public void saveStrategySignal(String command, StrategyResult result) {
        String sql = "insert into strategy_signals "
                + "(command, symbol, signal, interval_value, close_price, ema_fast, ema_slow, score, candle_count) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillStrategyStatement(statement, command, result);
            statement.executeUpdate();
        } catch (SQLException error) {
            LOGGER.warning("Unable to save strategy signal: " + error.getMessage());
        }
    }

    @Override
    public void savePairScan(String command, List<StrategyResult> results) {
        String sql = "insert into pair_scans "
                + "(scan_id, command, rank, symbol, signal, score, close_price) "
                + "values (?, ?, ?, ?, ?, ?, ?)";
        String scanId = UUID.randomUUID().toString();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            int rank = 1;
            for (StrategyResult result : results) {
                statement.setString(1, scanId);
                statement.setString(2, command);
                statement.setInt(3, rank++);
                statement.setString(4, result.symbol());
                statement.setString(5, result.signal().name());
                statement.setDouble(6, result.score());
                statement.setDouble(7, result.close());
                statement.addBatch();
            }
            statement.executeBatch();
        } catch (SQLException error) {
            LOGGER.warning("Unable to save pair scan: " + error.getMessage());
        }
    }

    @Override
    public void saveOrderAttempt(String command, String symbol, String side, boolean dryRun, String response) {
        String sql = "insert into order_attempts (command, symbol, side, dry_run, response) values (?, ?, ?, ?, ?)";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, command);
            statement.setString(2, symbol);
            statement.setString(3, side);
            statement.setBoolean(4, dryRun);
            statement.setString(5, response);
            statement.executeUpdate();
        } catch (SQLException error) {
            LOGGER.warning("Unable to save order attempt: " + error.getMessage());
        }
    }

    @Override
    public void saveTradePlan(String command, TradePlan plan) {
        String sql = "insert into trade_plans "
                + "(command, symbol, side, entry_price, quantity, stop_loss, take_profit, risk_usdt, reward_usdt, allowed, reason) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, command);
            statement.setString(2, plan.symbol());
            statement.setString(3, plan.side());
            statement.setDouble(4, plan.entryPrice());
            statement.setDouble(5, plan.quantity());
            statement.setDouble(6, plan.stopLoss());
            statement.setDouble(7, plan.takeProfit());
            statement.setDouble(8, plan.riskUsdt());
            statement.setDouble(9, plan.rewardUsdt());
            statement.setBoolean(10, plan.allowed());
            statement.setString(11, plan.reason());
            statement.executeUpdate();
        } catch (SQLException error) {
            LOGGER.warning("Unable to save trade plan: " + error.getMessage());
        }
    }

    @Override
    public void saveBacktestResult(String command, BacktestResult result) {
        String sql = "insert into backtest_runs "
                + "(command, symbol, trades, wins, losses, net_pnl_pct, max_drawdown_pct) "
                + "values (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, command);
            statement.setString(2, result.symbol());
            statement.setInt(3, result.trades());
            statement.setInt(4, result.wins());
            statement.setInt(5, result.losses());
            statement.setDouble(6, result.netPnlPct());
            statement.setDouble(7, result.maxDrawdownPct());
            statement.executeUpdate();
        } catch (SQLException error) {
            LOGGER.warning("Unable to save backtest result: " + error.getMessage());
        }
    }

    private Connection openConnection() throws SQLException {
        if (config.databaseUser().isBlank()) {
            return DriverManager.getConnection(config.databaseUrl());
        }
        return DriverManager.getConnection(config.databaseUrl(), config.databaseUser(), config.databasePassword());
    }

    private static void fillStrategyStatement(
            PreparedStatement statement,
            String command,
            StrategyResult result
    ) throws SQLException {
        statement.setString(1, command);
        statement.setString(2, result.symbol());
        statement.setString(3, result.signal().name());
        statement.setString(4, result.interval());
        statement.setDouble(5, result.close());
        statement.setDouble(6, result.emaFast());
        statement.setDouble(7, result.emaSlow());
        statement.setDouble(8, result.score());
        statement.setInt(9, result.candleCount());
    }
}
