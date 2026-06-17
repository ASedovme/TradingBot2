package com.example.bybitbot.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class LoggingConfig {
    private LoggingConfig() {
    }

    public static void configure(BotConfig config) {
        Level level = parseLevel(config.logLevel());
        Logger root = Logger.getLogger("");
        for (Handler handler : root.getHandlers()) {
            root.removeHandler(handler);
        }

        ConsoleHandler consoleHandler = new ConsoleHandler();
        consoleHandler.setLevel(level);
        consoleHandler.setFormatter(new BotLogFormatter());
        root.addHandler(consoleHandler);

        if (!config.logFile().isBlank()) {
            addFileHandler(root, config.logFile(), level);
        }

        root.setLevel(level);
    }

    private static void addFileHandler(Logger root, String logFile, Level level) {
        try {
            Path path = Path.of(logFile);
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            FileHandler fileHandler = new FileHandler(logFile, true);
            fileHandler.setLevel(level);
            fileHandler.setFormatter(new BotLogFormatter());
            root.addHandler(fileHandler);
        } catch (IOException error) {
            Logger.getLogger(LoggingConfig.class.getName()).warning(
                    "Unable to initialize file logging: " + error.getMessage()
            );
        }
    }

    private static Level parseLevel(String value) {
        try {
            return Level.parse(value.trim().toUpperCase());
        } catch (IllegalArgumentException error) {
            return Level.INFO;
        }
    }

    private static final class BotLogFormatter extends Formatter {
        @Override
        public String format(LogRecord record) {
            return java.time.Instant.ofEpochMilli(record.getMillis())
                    + " "
                    + record.getLevel().getName()
                    + " "
                    + record.getLoggerName()
                    + " - "
                    + formatMessage(record)
                    + System.lineSeparator();
        }
    }
}
