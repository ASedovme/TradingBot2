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
├── backtest         # быстрый прогон стратегии по свечам
├── config           # загрузка настроек из окружения
├── database         # SQL-сохранение сигналов, сканов и ордеров
├── exchange/bybit   # REST-клиент Bybit V5
├── model            # доменные модели и enum-ы
├── notification     # Telegram и другие уведомления
├── risk             # риск-менеджмент и план сделки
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
$env:RISK_SIZING_ENABLED="true"
$env:ACCOUNT_EQUITY_USDT="100"
$env:RISK_PER_TRADE_PCT="0.5"
$env:STOP_LOSS_PCT="0.7"
$env:TAKE_PROFIT_PCT="1.2"
$env:MIN_SIGNAL_SCORE="0.001"
$env:MIN_ORDER_QTY="0.001"
$env:MAX_ORDER_QTY="0.01"
$env:BYBIT_STRATEGY_INTERVAL="15"
$env:BYBIT_EMA_FAST="20"
$env:BYBIT_EMA_SLOW="50"
$env:BYBIT_LOG_LEVEL="INFO"
$env:BYBIT_LOG_FILE="logs/bybit-bot.log"
$env:TELEGRAM_ENABLED="true"
$env:TELEGRAM_BOT_TOKEN="telegram_bot_token"
$env:TELEGRAM_CHAT_ID="telegram_chat_id"
$env:DB_ENABLED="false"
$env:DB_AUTO_CREATE="true"
$env:DB_URL="jdbc:postgresql://localhost:5432/bybit_bot"
$env:DB_USER="postgres"
$env:DB_PASSWORD="postgres_password"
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

Быстрый backtest текущей EMA-стратегии по загруженным свечам:

```powershell
mvn exec:java -Dexec.args="backtest"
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
- SQL-сохранение включается через `DB_ENABLED=true`. Таблицы создаются автоматически, если `DB_AUTO_CREATE=true`, или вручную через `sql/schema.sql`.
- Риск-менеджмент считает qty от `ACCOUNT_EQUITY_USDT`, `RISK_PER_TRADE_PCT` и `STOP_LOSS_PCT`, затем ограничивает его через `MIN_ORDER_QTY`/`MAX_ORDER_QTY`.
- В planned market order добавляются `stopLoss` и `takeProfit`.
- Слабые сигналы блокируются через `MIN_SIGNAL_SCORE`.
- Это технический каркас, не финансовая рекомендация.

## Что улучшать перед реальной торговлей

- Risk management: риск на сделку `0.25-0.5%`, дневной лимит убытка, запрет усреднения без плана.
- Position sizing: размер позиции считать от баланса, стопа и допустимого риска, а не фиксированным `BYBIT_ORDER_QTY`.
- Stop-loss и take-profit: бот должен выставлять защитные ордера сразу после входа.
- Backtest: прогонять стратегию на истории и сохранять сделки в SQL до запуска на реальных деньгах.
- Paper trading/testnet: минимум несколько недель без реального капитала.
- Метрики: win rate, profit factor, max drawdown, средняя прибыль/убыток, комиссии и проскальзывание.
- Фильтры: не торговать во флете, при низком объеме, перед резкими новостями и после серии убытков.

## Источники

- Bybit V5 Introduction: https://bybit-exchange.github.io/docs/v5/intro
- Bybit V5 Integration Guidance: https://bybit-exchange.github.io/docs/v5/guide
- Official Java SDK: https://github.com/bybit-exchange/bybit-java-api
