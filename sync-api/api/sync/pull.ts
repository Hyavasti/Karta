import type { VercelRequest, VercelResponse } from '@vercel/node';
import { isValidSyncPin, verifyAccountCredentials } from '../../lib/auth';
import { getSql } from '../../lib/db';
import { ensureSchema } from '../../lib/schema';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.setHeader('Allow', 'POST');
    return res.status(405).json({ error: 'Method not allowed' });
  }

  try {
    const accountId = req.body?.accountId;
    const syncPin = req.body?.syncPin;

    if (typeof accountId !== 'string' || accountId.trim().length === 0) {
      return res.status(400).json({ error: 'accountId is required' });
    }
    if (!isValidSyncPin(syncPin)) {
      return res.status(400).json({ error: 'Sync PIN must be 4 to 6 digits' });
    }

    await ensureSchema();

    const authorized = await verifyAccountCredentials(accountId, syncPin);
    if (!authorized) {
      return res.status(401).json({ error: 'Invalid account credentials' });
    }

    const sql = getSql();

    const [cards, expenses, cashEntries, subscriptions] = await Promise.all([
      sql`
        SELECT local_id, card_name, last_four_digits, spending_limit, accent_hex, expiration_date
        FROM karta_cards
        WHERE account_id = ${accountId}
        ORDER BY local_id ASC
      `,
      sql`
        SELECT local_id, title, amount, category, timestamp, card_id, custom_category_label
        FROM karta_expenses
        WHERE account_id = ${accountId}
        ORDER BY timestamp DESC
      `,
      sql`
        SELECT local_id, amount, source, timestamp
        FROM karta_cash_entries
        WHERE account_id = ${accountId}
        ORDER BY timestamp DESC
      `,
      sql`
        SELECT local_id, service_name, amount, billing_cycle, next_billing_timestamp, reminder_days_before, card_id, custom_interval_days
        FROM karta_subscriptions
        WHERE account_id = ${accountId}
        ORDER BY next_billing_timestamp ASC
      `
    ]);

    return res.status(200).json({
      accountId,
      pulledAt: Date.now(),
      cards: cards.map((row) => ({
        id: Number(row.local_id),
        cardName: row.card_name as string,
        lastFourDigits: row.last_four_digits as string,
        spendingLimit: Number(row.spending_limit),
        accentHex: row.accent_hex as string,
        expirationDate: (row.expiration_date as string) ?? ''
      })),
      expenses: expenses.map((row) => ({
        id: Number(row.local_id),
        title: row.title as string,
        amount: Number(row.amount),
        category: row.category as string,
        timestamp: Number(row.timestamp),
        cardId: row.card_id === null ? null : Number(row.card_id),
        customCategoryLabel: (row.custom_category_label as string | null) ?? null
      })),
      cashEntries: cashEntries.map((row) => ({
        id: Number(row.local_id),
        amount: Number(row.amount),
        source: (row.source as string | null) ?? null,
        timestamp: Number(row.timestamp)
      })),
      subscriptions: subscriptions.map((row) => ({
        id: Number(row.local_id),
        serviceName: row.service_name as string,
        amount: Number(row.amount),
        billingCycle: row.billing_cycle as string,
        nextBillingTimestamp: Number(row.next_billing_timestamp),
        reminderDaysBefore: Number(row.reminder_days_before),
        cardId: row.card_id === null ? null : Number(row.card_id),
        customIntervalDays: row.custom_interval_days === null ? null : Number(row.custom_interval_days)
      }))
    });
  } catch (error) {
    console.error('sync pull failed:', error);
    return res.status(500).json({ error: 'Internal server error' });
  }
}
