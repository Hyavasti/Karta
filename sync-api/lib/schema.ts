import { getSql } from './db';

let schemaInitialized = false;

export async function ensureSchema(): Promise<void> {
  if (schemaInitialized) return;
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
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, local_id)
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
      custom_interval_days INTEGER NULL,
      updated_at BIGINT NOT NULL DEFAULT 0,
      is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
      PRIMARY KEY (account_id, local_id)
    )
  `;

  // Upgrade existing tables created with TIMESTAMPTZ updated_at or missing is_deleted
  for (const table of ['karta_cards', 'karta_expenses', 'karta_cash_entries', 'karta_subscriptions']) {
    await sql`
      DO $$
      BEGIN
        IF EXISTS (
          SELECT 1 FROM information_schema.columns
          WHERE table_name = ${table} AND column_name = 'updated_at' AND data_type <> 'bigint'
        ) THEN
          EXECUTE format(
            'ALTER TABLE %I ALTER COLUMN updated_at DROP DEFAULT, ALTER COLUMN updated_at TYPE BIGINT USING (EXTRACT(EPOCH FROM updated_at) * 1000)::BIGINT, ALTER COLUMN updated_at SET DEFAULT 0',
            ${table}
          );
        END IF;
      END $$;
    `;
  }

  await sql`ALTER TABLE karta_cards ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_expenses ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_cash_entries ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;
  await sql`ALTER TABLE karta_subscriptions ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE`;

  await sql`CREATE INDEX IF NOT EXISTS idx_karta_cards_sync ON karta_cards(account_id, updated_at)`;
  await sql`CREATE INDEX IF NOT EXISTS idx_karta_expenses_sync ON karta_expenses(account_id, updated_at)`;
  await sql`CREATE INDEX IF NOT EXISTS idx_karta_cash_sync ON karta_cash_entries(account_id, updated_at)`;
  await sql`CREATE INDEX IF NOT EXISTS idx_karta_subs_sync ON karta_subscriptions(account_id, updated_at)`;

  schemaInitialized = true;
}
