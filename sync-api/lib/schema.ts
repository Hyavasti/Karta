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
    CREATE TABLE IF NOT EXISTS karta_cards (
      account_id TEXT NOT NULL REFERENCES karta_users(account_id) ON DELETE CASCADE,
      local_id BIGINT NOT NULL,
      card_name TEXT NOT NULL,
      last_four_digits TEXT NOT NULL,
      spending_limit DOUBLE PRECISION NOT NULL,
      accent_hex TEXT NOT NULL,
      expiration_date TEXT NOT NULL DEFAULT '',
      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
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
      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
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
      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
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
      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      PRIMARY KEY (account_id, local_id)
    )
  `;

  schemaInitialized = true;
}
