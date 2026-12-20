import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../../lib/db';
import { ensureSchema } from '../../lib/schema';
import { authenticateRequest } from '../../lib/session';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.setHeader('Allow', 'POST');
    return res.status(405).json({ error: 'Method not allowed' });
  }

  try {
    await ensureSchema();

    const session = await authenticateRequest(req);
    if (!session) {
      return res.status(401).json({ error: 'Unauthorized' });
    }

    const accountId = session.userId;
    const rawLastPulledAt = req.body?.lastPulledAt;
    const lastPulledAt = typeof rawLastPulledAt === 'number' && Number.isFinite(rawLastPulledAt) && rawLastPulledAt > 0
      ? Math.floor(rawLastPulledAt)
      : 0;

    const sql = getSql();
    const pulledAt = Date.now();

    const [cards, eWallets, expenses, cashEntries, subscriptions] = await Promise.all([
      sql`
        SELECT local_id, card_name, last_four_digits, spending_limit, accent_hex, expiration_date, card_type, cut_off_day, due_day, updated_at, is_deleted
        FROM karta_cards
        WHERE account_id = ${accountId}
          AND updated_at > ${lastPulledAt}
        ORDER BY local_id ASC
      `,
      sql`
        SELECT id, provider, label, balance, created_at, updated_at, is_deleted
        FROM karta_ewallets
        WHERE account_id = ${accountId}
          AND updated_at > ${lastPulledAt}
        ORDER BY created_at DESC
      `,
      sql`
        SELECT local_id, title, amount, category, timestamp, card_id, ewallet_id, custom_category_label, updated_at, is_deleted
        FROM karta_expenses
        WHERE account_id = ${accountId}
          AND updated_at > ${lastPulledAt}
        ORDER BY timestamp DESC
      `,
      sql`
        SELECT local_id, amount, source, timestamp, updated_at, is_deleted
        FROM karta_cash_entries
        WHERE account_id = ${accountId}
          AND updated_at > ${lastPulledAt}
        ORDER BY timestamp DESC
      `,
      sql`
        SELECT local_id, service_name, amount, billing_cycle, next_billing_timestamp, reminder_days_before, card_id, ewallet_id, custom_interval_days, updated_at, is_deleted
        FROM karta_subscriptions
        WHERE account_id = ${accountId}
          AND updated_at > ${lastPulledAt}
        ORDER BY next_billing_timestamp ASC
      `
    ]);

    return res.status(200).json({
      accountId,
      pulledAt,
      cards: cards.map((row) => ({
        id: Number(row.local_id),
        cardName: row.card_name as string,
        lastFourDigits: row.last_four_digits as string,
        spendingLimit: Number(row.spending_limit),
        accentHex: row.accent_hex as string,
        expirationDate: (row.expiration_date as string) ?? '',
        cardType: (row.card_type as string) === 'DEBIT' ? 'DEBIT' : 'CREDIT',
        cutOffDay: row.cut_off_day === null || row.cut_off_day === undefined ? null : Number(row.cut_off_day),
        dueDay: row.due_day === null || row.due_day === undefined ? null : Number(row.due_day),
        updatedAt: Number(row.updated_at),
        isDeleted: Boolean(row.is_deleted)
      })),
      eWallets: eWallets.map((row) => ({
        id: row.id as string,
        provider: row.provider as string,
        label: (row.label as string | null) ?? null,
        balance: Number(row.balance),
        createdAt: Number(row.created_at),
        updatedAt: Number(row.updated_at),
        isDeleted: Boolean(row.is_deleted)
      })),
      expenses: expenses.map((row) => ({
        id: Number(row.local_id),
        title: row.title as string,
        amount: Number(row.amount),
        category: row.category as string,
        timestamp: Number(row.timestamp),
        cardId: row.card_id === null ? null : Number(row.card_id),
        eWalletId: (row.ewallet_id as string | null) ?? null,
        customCategoryLabel: (row.custom_category_label as string | null) ?? null,
        updatedAt: Number(row.updated_at),
        isDeleted: Boolean(row.is_deleted)
      })),
      cashEntries: cashEntries.map((row) => ({
        id: Number(row.local_id),
        amount: Number(row.amount),
        source: (row.source as string | null) ?? null,
        timestamp: Number(row.timestamp),
        updatedAt: Number(row.updated_at),
        isDeleted: Boolean(row.is_deleted)
      })),
      subscriptions: subscriptions.map((row) => ({
        id: Number(row.local_id),
        serviceName: row.service_name as string,
        amount: Number(row.amount),
        billingCycle: row.billing_cycle as string,
        nextBillingTimestamp: Number(row.next_billing_timestamp),
        reminderDaysBefore: Number(row.reminder_days_before),
        cardId: row.card_id === null ? null : Number(row.card_id),
        eWalletId: (row.ewallet_id as string | null) ?? null,
        customIntervalDays: row.custom_interval_days === null ? null : Number(row.custom_interval_days),
        updatedAt: Number(row.updated_at),
        isDeleted: Boolean(row.is_deleted)
      }))
    });
  } catch (error) {
    console.error('sync pull failed:', error);
    return res.status(500).json({ error: 'Internal server error' });
  }
}
