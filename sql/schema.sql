create table if not exists strategy_signals (
    id bigserial primary key,
    created_at timestamptz not null default now(),
    command varchar(64) not null,
    symbol varchar(32) not null,
    signal varchar(16) not null,
    interval_value varchar(16) not null,
    close_price numeric(24, 10) not null,
    ema_fast numeric(24, 10) not null,
    ema_slow numeric(24, 10) not null,
    score numeric(24, 12) not null,
    candle_count integer not null
);

create table if not exists pair_scans (
    id bigserial primary key,
    scan_id varchar(64) not null,
    created_at timestamptz not null default now(),
    command varchar(64) not null,
    rank integer not null,
    symbol varchar(32) not null,
    signal varchar(16) not null,
    score numeric(24, 12) not null,
    close_price numeric(24, 10) not null
);

create table if not exists order_attempts (
    id bigserial primary key,
    created_at timestamptz not null default now(),
    command varchar(64) not null,
    symbol varchar(32) not null,
    side varchar(8) not null,
    dry_run boolean not null,
    response text not null
);

create table if not exists trade_plans (
    id bigserial primary key,
    created_at timestamptz not null default now(),
    command varchar(64) not null,
    symbol varchar(32) not null,
    side varchar(8) not null,
    entry_price numeric(24, 10) not null,
    quantity numeric(24, 10) not null,
    stop_loss numeric(24, 10) not null,
    take_profit numeric(24, 10) not null,
    risk_usdt numeric(24, 10) not null,
    reward_usdt numeric(24, 10) not null,
    allowed boolean not null,
    reason text not null
);

create table if not exists backtest_runs (
    id bigserial primary key,
    created_at timestamptz not null default now(),
    command varchar(64) not null,
    symbol varchar(32) not null,
    trades integer not null,
    wins integer not null,
    losses integer not null,
    net_pnl_pct numeric(24, 10) not null,
    max_drawdown_pct numeric(24, 10) not null
);
