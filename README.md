# Bybit Trading Bot на Java

Стартовый каркас торгового бота для Bybit V5 API.

По умолчанию включены:

- testnet: `https://api-testnet.bybit.com`
- dry-run: ордера печатаются в консоль, но не отправляются
- ключи только через переменные окружения

## Архитектура

```text
src/main/java/com/example/bybitbot
├── app              # точка входа и CLI-команды
├── config           # загрузка настроек из окружения
├── exchange/bybit   # REST-клиент Bybit V5
├── model            # доменные модели и enum-ы
├── notification     # Telegram и другие уведомления
├── service          # сценарии исполнения сделок
└── strategy         # торговые стратегии и результаты сигналов
```

## Что нужно установить

- Java 11 или новее
- Maven 3.9 или новее

## Переменные окружения

```powershell
$env:BYBIT_API_KEY="testnet_api_key"
$env:BYBIT_API_SECRET="testnet_api_secret"
$env:BYBIT_TESTNET="true"
$env:BYBIT_DRY_RUN="true"
$env:BYBIT_CATEGORY="linear"
$env:BYBIT_SYMBOL="BTCUSDT"
$env:BYBIT_SYMBOLS="BTCUSDT,ETHUSDT,SOLUSDT,XRPUSDT"
$env:BYBIT_ORDER_QTY="0.001"
$env:BYBIT_STRATEGY_INTERVAL="15"
$env:BYBIT_EMA_FAST="20"
$env:BYBIT_EMA_SLOW="50"
$env:BYBIT_LOG_LEVEL="INFO"
$env:BYBIT_LOG_FILE="logs/bybit-bot.log"
$env:TELEGRAM_ENABLED="true"
$env:TELEGRAM_BOT_TOKEN="telegram_bot_token"
$env:TELEGRAM_CHAT_ID="telegram_chat_id"
```

## Запуск

Проверить публичный endpoint:

```powershell
mvn exec:java -Dexec.args="time"
```

Проверить приватный endpoint баланса:

```powershell
mvn exec:java -Dexec.args="balance"
```

Показать ордер без отправки:

```powershell
mvn exec:java -Dexec.args="dry-run-order Buy"
```

Получить сигнал стратегии EMA:

```powershell
mvn exec:java -Dexec.args="signal"
```

Просканировать несколько пар и отсортировать по силе сигнала:

```powershell
mvn exec:java -Dexec.args="scan"
```

Запустить стратегию. При `BYBIT_DRY_RUN=true` ордер не отправится:

```powershell
mvn exec:java -Dexec.args="run-strategy"
```

Выбрать лучшую пару из `BYBIT_SYMBOLS` и запустить сделку только если сигнал не `HOLD`:

```powershell
mvn exec:java -Dexec.args="run-best"
```

Отправить market-ордер можно только если явно выключить dry-run:

```powershell
$env:BYBIT_DRY_RUN="false"
mvn exec:java -Dexec.args="place-market Buy"
```

## Важные правила

- Сначала используйте только testnet.
- Создавайте API-ключ с минимальными правами и IP whitelist, если доступно.
- Не включайте вывод секретов в логи.
- Не выключайте `BYBIT_DRY_RUN`, пока не проверили размер позиции, символ и категорию.
- Стратегия сейчас простая: `EMA fast` пересекает `EMA slow` вверх -> `BUY`, вниз -> `SELL`, иначе `HOLD`.
- Лучшая пара выбирается среди `BYBIT_SYMBOLS` по максимальному `abs(EMA fast - EMA slow) / close`, но только пары с `BUY` или `SELL` могут быть отправлены в исполнение.
- Логи настраиваются через `BYBIT_LOG_LEVEL` (`INFO`, `FINE`, `WARNING`) и опциональный `BYBIT_LOG_FILE`.
- Telegram-уведомления отправляются для `signal`, `scan`, `run-strategy` и `run-best`, если заданы `TELEGRAM_BOT_TOKEN` и `TELEGRAM_CHAT_ID`.
- Это технический каркас, не финансовая рекомендация.

## Источники

- Bybit V5 Introduction: https://bybit-exchange.github.io/docs/v5/intro
- Bybit V5 Integration Guidance: https://bybit-exchange.github.io/docs/v5/guide
- Official Java SDK: https://github.com/bybit-exchange/bybit-java-api
