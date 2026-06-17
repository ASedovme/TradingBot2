package com.example.bybitbot.exchange.bybit;

import com.example.bybitbot.config.BotConfig;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public final class BybitRestClient {
    private static final Logger LOGGER = Logger.getLogger(BybitRestClient.class.getName());

    private final BotConfig config;
    private final HttpClient httpClient;

    public BybitRestClient(BotConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String getPublic(String path, Map<String, String> query) throws IOException, InterruptedException {
        URI uri = buildUri(path, queryString(query));
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        return send(request);
    }

    public String getPrivate(String path, Map<String, String> query) throws IOException, InterruptedException {
        config.requireApiCredentials();
        String queryString = queryString(query);
        URI uri = buildUri(path, queryString);
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .GET();
        addAuthHeaders(builder, queryString);
        return send(builder.build());
    }

    public String postPrivate(String path, String jsonBody) throws IOException, InterruptedException {
        config.requireApiCredentials();
        HttpRequest.Builder builder = HttpRequest.newBuilder(buildUri(path, ""))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        addAuthHeaders(builder, jsonBody);
        return send(builder.build());
    }

    private void addAuthHeaders(HttpRequest.Builder builder, String payloadToSign) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String recvWindow = String.valueOf(config.recvWindowMillis());
        String plainText = timestamp + config.apiKey() + recvWindow + payloadToSign;
        builder.header("X-BAPI-API-KEY", config.apiKey())
                .header("X-BAPI-TIMESTAMP", timestamp)
                .header("X-BAPI-RECV-WINDOW", recvWindow)
                .header("X-BAPI-SIGN", hmacSha256Hex(config.apiSecret(), plainText));
    }

    private String send(HttpRequest request) throws IOException, InterruptedException {
        long startedAt = System.nanoTime();
        LOGGER.fine("HTTP request: method=" + request.method() + ", uri=" + sanitizeUri(request.uri()));
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        long durationMillis = (System.nanoTime() - startedAt) / 1_000_000;
        LOGGER.info("HTTP response: method=" + request.method()
                + ", path=" + request.uri().getPath()
                + ", status=" + response.statusCode()
                + ", durationMs=" + durationMillis);
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            LOGGER.warning("HTTP error: status=" + response.statusCode() + ", body=" + response.body());
            throw new IOException("HTTP " + response.statusCode() + ": " + response.body());
        }
        return response.body();
    }

    private URI buildUri(String path, String queryString) {
        String uri = config.baseUri() + path;
        if (!queryString.isBlank()) {
            uri += "?" + queryString;
        }
        return URI.create(uri);
    }

    private static String queryString(Map<String, String> query) {
        return query.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String hmacSha256Hex(String secret, String plainText) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception error) {
            throw new IllegalStateException("Unable to sign Bybit request.", error);
        }
    }

    private static String sanitizeUri(URI uri) {
        String query = uri.getQuery();
        if (query == null || query.isBlank()) {
            return uri.getScheme() + "://" + uri.getHost() + uri.getPath();
        }
        return uri.getScheme() + "://" + uri.getHost() + uri.getPath() + "?" + query;
    }
}
