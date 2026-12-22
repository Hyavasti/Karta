import { getSql } from './db';

let schemaPromise: Promise<void> | null = null;

export function ensureSchema(): Promise<void> {
  if (!schemaPromise) {
    schemaPromise = initSchema().catch((err) => {
      schemaPromise = null;
      throw err;
    });
  }
  return schemaPromise;
}

async function initSchema(): Promise<void> {
  const sql = getSql();

  await sql`
    CREATE TABLE IF NOT EXISTS karta_users (
      account_id TEXT PRIMARY KEY,
      username TEXT NOT NULL UNIQUE,
      sync_pin_hash TEXT NOT NULL,
      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    )
  `;

  await sql`
    ALTER TABLE karta_users
    ADD COLUMN IF NOT EXISTS account_id TEXT,
    ADD COLUMN IF NOT EXISTS sync_pin_hash TEXT,
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_sessions (
      token_hash TEXT PRIMARY KEY,
      user_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      created_at BIGINT NOT NULL,
      expires_at BIGINT NOT NULL
    )
  `;

  await sql`
    CREATE INDEX IF NOT EXISTS idx_karta_sessions_user_id ON karta_sessions(user_id)
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_cards (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      local_id BIGINT NOT NULL,
      card_name TEXT NOT NULL,
      last_four_digits TEXT NOT NULL,
      spending_limit DOUBLE PRECISION NOT NULL,
      accent_hex TEXT NOT NULL,
      expiration_date TEXT NOT NULL DEFAULT '',
      card_type TEXT NOT NULL DEFAULT 'CREDIT',
      cut_off_day INTEGER NULL,
      due_day INTEGER NULL,
      custom_color_start_hex TEXT NULL,
      custom_color_end_hex TEXT NULL,
      use_custom_color BOOLEAN NOT NULL DEFAULT FALSE,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, local_id)
    )
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_ewallets (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      id TEXT NOT NULL,
      provider TEXT NOT NULL,
      label TEXT NULL,
      balance DOUBLE PRECISION NOT NULL,
      custom_color_start_hex TEXT NULL,
      custom_color_end_hex TEXT NULL,
      use_custom_color BOOLEAN NOT NULL DEFAULT FALSE,
      created_at BIGINT NOT NULL DEFAULT 0,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, id)
    )
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_expenses (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      local_id BIGINT NOT NULL,
      title TEXT NOT NULL,
      amount DOUBLE PRECISION NOT NULL,
      category TEXT NOT NULL,
      timestamp BIGINT NOT NULL,
      card_id BIGINT NULL,
      ewallet_id TEXT NULL,
      custom_category_label TEXT NULL,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, local_id)
    )
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_cash_entries (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      local_id BIGINT NOT NULL,
      amount DOUBLE PRECISION NOT NULL,
      source TEXT NULL,
      timestamp BIGINT NOT NULL,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, local_id)
    )
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_subscriptions (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      local_id BIGINT NOT NULL,
      service_name TEXT NOT NULL,
      amount DOUBLE PRECISION NOT NULL,
      billing_cycle TEXT NOT NULL,
      next_billing_timestamp BIGINT NOT NULL,
      reminder_days_before INTEGER NOT NULL,
      card_id BIGINT NULL,
      ewallet_id TEXT NULL,
      custom_interval_days INTEGER NULL,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, local_id)
    )
  `;

  await sql`
    ALTER TABLE karta_expenses
    ADD COLUMN IF NOT EXISTS ewallet_id TEXT NULL
  `;

  await sql`
    ALTER TABLE karta_subscriptions
    ADD COLUMN IF NOT EXISTS ewallet_id TEXT NULL
  `;

  await sql`
    ALTER TABLE karta_cards
    ADD COLUMN IF NOT EXISTS card_type TEXT NOT NULL DEFAULT 'CREDIT',
    ADD COLUMN IF NOT EXISTS cut_off_day INTEGER NULL,
    ADD COLUMN IF NOT EXISTS due_day INTEGER NULL
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_transfers (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      id TEXT NOT NULL,
      from_type TEXT NOT NULL,
      from_id TEXT NULL,
      to_type TEXT NOT NULL,
      to_id TEXT NULL,
      amount DOUBLE PRECISION NOT NULL,
      fee_amount DOUBLE PRECISION NOT NULL DEFAULT 0,
      note TEXT NULL,
      created_at BIGINT NOT NULL DEFAULT 0,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, id)
    )
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_wishlist (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      id TEXT NOT NULL,
      item_name TEXT NOT NULL,
      price DOUBLE PRECISION NOT NULL,
      category TEXT NOT NULL,
      status TEXT NOT NULL,
      unlock_at BIGINT NOT NULL DEFAULT 0,
      created_at BIGINT NOT NULL DEFAULT 0,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, id)
    )
  `;

  await sql`
    CREATE TABLE IF NOT EXISTS karta_splits (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      id TEXT NOT NULL,
      expense_id BIGINT NOT NULL,
      person_name TEXT NOT NULL,
      owed_amount DOUBLE PRECISION NOT NULL,
      is_paid BOOLEAN NOT NULL DEFAULT FALSE,
      paid_to_type TEXT NULL,
      paid_to_id TEXT NULL,
      created_at BIGINT NOT NULL DEFAULT 0,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, id)
    )
  `;

  // Upgrade existing tables created with TIMESTAMPTZ updated_at or missing is_deleted
  const updatedAtCols = await sql`
    SELECT table_name, data_type
    FROM information_schema.columns
    WHERE table_schema = 'public'
      AND table_name IN ('karta_cards', 'karta_expenses', 'karta_cash_entries', 'karta_subscriptions')
      AND column_name = 'updated_at'
  `;

  for (const row of updatedAtCols) {
    if (row.data_type === 'bigint') continue;
    switch (row.table_name) {
      case 'karta_cards':
        await sql`ALTER TABLE karta_cards ALTER COLUMN updated_at DROP DEFAULT, ALTER COLUMN updated_at TYPE BIGINT USING (EXTRACT(EPOCH FROM updated_at) * 1000)::BIGINT, ALTER COLUMN updated_at SET DEFAULT 0`;
        break;
      case 'karta_expenses':
        await sql`ALTER TABLE karta_expenses ALTER COLUMN updated_at DROP DEFAULT, ALTER COLUMN updated_at TYPE BIGINT USING (EXTRACT(EPOCH FROM updated_at) * 1000)::BIGINT, ALTER COLUMN updated_at SET DEFAULT 0`;
        break;
      case 'karta_cash_entries':
        await sql`ALTER TABLE karta_cash_entries ALTER COLUMN updated_at DROP DEFAULT, ALTER COLUMN updated_at TYPE BIGINT USING (EXTRACT(EPOCH FROM updated_at) * 1000)::BIGINT, ALTER COLUMN updated_at SET DEFAULT 0`;
        break;
      case 'karta_subscriptions':
        await sql`ALTER TABLE karta_subscriptions ALTER COLUMN updated_at DROP DEFAULT, ALTER COLUMN updated_at TYPE BIGINT USING (EXTRACT(EPOCH FROM updated_at) * 1000)::BIGINT, ALTER COLUMN updated_at SET DEFAULT 0`;
        break;
    }
  }

  await sql`ALTER TABLE karta_cards ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_cards ADD COLUMN IF NOT EXISTS custom_color_start_hex TEXT NULL`;
  await sql`ALTER TABLE karta_cards ADD COLUMN IF NOT EXISTS custom_color_end_hex TEXT NULL`;
  await sql`ALTER TABLE karta_cards ADD COLUMN IF NOT EXISTS use_custom_color BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_ewallets ADD COLUMN IF NOT EXISTS custom_color_start_hex TEXT NULL`;
  await sql`ALTER TABLE karta_ewallets ADD COLUMN IF NOT EXISTS custom_color_end_hex TEXT NULL`;
  await sql`ALTER TABLE karta_ewallets ADD COLUMN IF NOT EXISTS use_custom_color BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_expenses ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_cash_entries ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_subscriptions ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;

  await sql`CREATE INDEX IF NOT EXISTS idx_karta_cards_sync ON karta_cards(account_id, updated_at)`;
  await sql`CREATE INDEX IF NOT EXISTS idx_karta_expenses_sync ON karta_expenses(account_id, updated_at)`;
  await sql`CREATE INDEX IF NOT EXISTS idx_karta_cash_sync ON karta_cash_entries(account_id, updated_at)`;
  await sql`CREATE INDEX IF NOT EXISTS idx_karta_subs_sync ON karta_subscriptions(account_id, updated_at)`;
}
