import type { VercelRequest, VercelResponse } from '@vercel/node';
import { isValidSyncPin, verifyAccountCredentials } from '../../lib/auth';
import { getPool } from '../../lib/db';
import { ensureSchema } from '../../lib/schema';
import type {
  CardPayload,
  CashEntryPayload,
  ExpensePayload,
  SubscriptionPayload
} from '../../lib/types';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.setHeader('Allow', 'POST');
    return res.status(405).json({ error: 'Method not allowed' });
  }

  try {
    await ensureSchema();

    const accountId = req.body?.accountId;
    const syncPin = req.body?.syncPin;

    if (typeof accountId !== 'string' || accountId.trim().length === 0) {
      return res.status(400).json({ error: 'accountId is required' });
    }
    if (!isValidSyncPin(syncPin)) {
      return res.status(400).json({ error: 'Sync PIN must be 4 to 6 digits' });
    }

    const authorized = await verifyAccountCredentials(accountId, syncPin);
    if (!authorized) {
      return res.status(401).json({ error: 'Invalid account credentials' });
    }

    const cards: CardPayload[] = Array.isArray(req.body?.cards) ? req.body.cards : [];
    const expenses: ExpensePayload[] = Array.isArray(req.body?.expenses) ? req.body.expenses : [];
    const cashEntries: CashEntryPayload[] = Array.isArray(req.body?.cashEntries) ? req.body.cashEntries : [];
    const subscriptions: SubscriptionPayload[] = Array.isArray(req.body?.subscriptions) ? req.body.subscriptions : [];

    const client = await getPool().connect();
    try {
      await client.query('BEGIN');

      for (const card of cards) {
        await client.query(
          `INSERT INTO karta_cards (account_id, local_id, card_name, last_four_digits, spending_limit, accent_hex, expiration_date, updated_at)
           VALUES ($1, $2, $3, $4, $5, $6, $7, NOW())
           ON CONFLICT (account_id, local_id) DO UPDATE SET
             card_name = EXCLUDED.card_name,
             last_four_digits = EXCLUDED.last_four_digits,
             spending_limit = EXCLUDED.spending_limit,
             accent_hex = EXCLUDED.accent_hex,
             expiration_date = EXCLUDED.expiration_date,
             updated_at = NOW()`,
          [accountId, card.id, card.cardName, card.lastFourDigits, card.spendingLimit, card.accentHex, card.expirationDate ?? '']
        );
      }
      const cardIds = cards.map((c) => c.id);
      if (cardIds.length === 0) {
        await client.query('DELETE FROM karta_cards WHERE account_id = $1', [accountId]);
      } else {
        await client.query('DELETE FROM karta_cards WHERE account_id = $1 AND NOT (local_id = ANY($2::bigint[]))', [accountId, cardIds]);
      }

      for (const expense of expenses) {
        await client.query(
          `INSERT INTO karta_expenses (account_id, local_id, title, amount, category, timestamp, card_id, custom_category_label, updated_at)
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8, NOW())
           ON CONFLICT (account_id, local_id) DO UPDATE SET
             title = EXCLUDED.title,
             amount = EXCLUDED.amount,
             category = EXCLUDED.category,
             timestamp = EXCLUDED.timestamp,
             card_id = EXCLUDED.card_id,
             custom_category_label = EXCLUDED.custom_category_label,
             updated_at = NOW()`,
          [accountId, expense.id, expense.title, expense.amount, expense.category, expense.timestamp, expense.cardId ?? null, expense.customCategoryLabel ?? null]
        );
      }
      const expenseIds = expenses.map((e) => e.id);
      if (expenseIds.length === 0) {
        await client.query('DELETE FROM karta_expenses WHERE account_id = $1', [accountId]);
      } else {
        await client.query('DELETE FROM karta_expenses WHERE account_id = $1 AND NOT (local_id = ANY($2::bigint[]))', [accountId, expenseIds]);
      }

      for (const entry of cashEntries) {
        await client.query(
          `INSERT INTO karta_cash_entries (account_id, local_id, amount, source, timestamp, updated_at)
           VALUES ($1, $2, $3, $4, $5, NOW())
           ON CONFLICT (account_id, local_id) DO UPDATE SET
             amount = EXCLUDED.amount,
             source = EXCLUDED.source,
             timestamp = EXCLUDED.timestamp,
             updated_at = NOW()`,
          [accountId, entry.id, entry.amount, entry.source ?? null, entry.timestamp]
        );
      }
      const cashIds = cashEntries.map((c) => c.id);
      if (cashIds.length === 0) {
        await client.query('DELETE FROM karta_cash_entries WHERE account_id = $1', [accountId]);
      } else {
        await client.query('DELETE FROM karta_cash_entries WHERE account_id = $1 AND NOT (local_id = ANY($2::bigint[]))', [accountId, cashIds]);
      }

      for (const sub of subscriptions) {
        await client.query(
          `INSERT INTO karta_subscriptions (account_id, local_id, service_name, amount, billing_cycle, next_billing_timestamp, reminder_days_before, card_id, custom_interval_days, updated_at)
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, NOW())
           ON CONFLICT (account_id, local_id) DO UPDATE SET
             service_name = EXCLUDED.service_name,
             amount = EXCLUDED.amount,
             billing_cycle = EXCLUDED.billing_cycle,
             next_billing_timestamp = EXCLUDED.next_billing_timestamp,
             reminder_days_before = EXCLUDED.reminder_days_before,
             card_id = EXCLUDED.card_id,
             custom_interval_days = EXCLUDED.custom_interval_days,
             updated_at = NOW()`,
          [accountId, sub.id, sub.serviceName, sub.amount, sub.billingCycle, sub.nextBillingTimestamp, sub.reminderDaysBefore, sub.cardId ?? null, sub.customIntervalDays ?? null]
        );
      }
      const subIds = subscriptions.map((s) => s.id);
      if (subIds.length === 0) {
        await client.query('DELETE FROM karta_subscriptions WHERE account_id = $1', [accountId]);
      } else {
        await client.query('DELETE FROM karta_subscriptions WHERE account_id = $1 AND NOT (local_id = ANY($2::bigint[]))', [accountId, subIds]);
      }

      await client.query('COMMIT');
    } catch (txError) {
      await client.query('ROLLBACK');
      throw txError;
    } finally {
      client.release();
    }

    return res.status(200).json({
      syncedAt: Date.now(),
      counts: {
        cards: cards.length,
        expenses: expenses.length,
        cashEntries: cashEntries.length,
        subscriptions: subscriptions.length
      }
    });
  } catch (error) {
    console.error('sync push failed:', error);
    return res.status(500).json({ error: 'Internal server error' });
  }
}
