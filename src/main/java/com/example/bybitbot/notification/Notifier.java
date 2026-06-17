package com.example.bybitbot.notification;

public interface Notifier {
    void send(String message);

    static Notifier noop() {
        return message -> {
        };
    }
}
