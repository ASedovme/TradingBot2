package com.example.bybitbot.notification;

import com.example.bybitbot.config.BotConfig;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.logging.Logger;

public final class TelegramNotifier implements Notifier {
    private static final Logger LOGGER = Logger.getLogger(TelegramNotifier.class.getName());

    private final BotConfig config;
    private final HttpClient httpClient;

    public TelegramNotifier(BotConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public static Notifier fromConfig(BotConfig config) {
        if (!config.telegramConfigured()) {
            LOGGER.info("Telegram notifications disabled or not configured.");
            return Notifier.noop();
        }
        return new TelegramNotifier(config);
    }

    @Override
    public void send(String message) {
        if (!config.telegramConfigured()) {
            return;
        }

        String body = "chat_id=" + encode(config.telegramChatId())
                + "&text=" + encode(message)
                + "&disable_web_page_preview=true";
        HttpRequest request = HttpRequest.newBuilder(apiUri())
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                LOGGER.info("Telegram notification sent.");
            } else {
                LOGGER.warning("Telegram notification failed: status=" + response.statusCode()
                        + ", body=" + response.body());
            }
        } catch (IOException | InterruptedException error) {
            if (error instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            LOGGER.warning("Telegram notification failed: " + error.getMessage());
        }
    }

    private URI apiUri() {
        return URI.create("https://api.telegram.org/bot" + config.telegramBotToken() + "/sendMessage");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
