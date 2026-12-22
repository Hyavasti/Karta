import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../../lib/db';
import { ensureSchema } from '../../lib/schema';
import { authenticateRequest } from '../../lib/session';
import type {
  CardPayload,
  CashEntryPayload,
  EWalletPayload,
  ExpensePayload,
  SplitPayload,
  SubscriptionPayload,
  TransferPayload,
  WishlistPayload
} from '../../lib/types';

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
    const cards: CardPayload[] = Array.isArray(req.body?.cards) ? req.body.cards : [];
    const eWallets: EWalletPayload[] = Array.isArray(req.body?.eWallets) ? req.body.eWallets : [];
    const expenses: ExpensePayload[] = Array.isArray(req.body?.expenses) ? req.body.expenses : [];
    const cashEntries: CashEntryPayload[] = Array.isArray(req.body?.cashEntries) ? req.body.cashEntries : [];
    const subscriptions: SubscriptionPayload[] = Array.isArray(req.body?.subscriptions) ? req.body.subscriptions : [];
    const transfers: TransferPayload[] = Array.isArray(req.body?.transfers) ? req.body.transfers : [];
    const wishlist: WishlistPayload[] = Array.isArray(req.body?.wishlist) ? req.body.wishlist : [];
    const splits: SplitPayload[] = Array.isArray(req.body?.splits) ? req.body.splits : [];

    const sql = getSql();
    const now = Date.now();
    const maxAllowedUpdatedAt = now + 60_000;
    const clampUpdatedAt = (raw: unknown): number => {
      const parsed = Number(raw);
      if (!Number.isFinite(parsed) || parsed <= 0) return now;
      return Math.min(Math.floor(parsed), maxAllowedUpdatedAt);
    };

    if (
      cards.length > 0 ||
      eWallets.length > 0 ||
      expenses.length > 0 ||
      cashEntries.length > 0 ||
      subscriptions.length > 0 ||
      transfers.length > 0 ||
      wishlist.length > 0 ||
      splits.length > 0
    ) {
      await sql.transaction((tx) => {
        const queries = [];

        // 1. Parent table: karta_cards
        for (const card of cards) {
          const updatedAt = clampUpdatedAt(card.updatedAt);
          const isDeleted = Boolean(card.isDeleted);
          const cardType = card.cardType === 'DEBIT' ? 'DEBIT' : 'CREDIT';
          const customColorStartHex = card.customColorStartHex ?? null;
          const customColorEndHex = card.customColorEndHex ?? null;
          const useCustomColor = Boolean(card.useCustomColor);
          queries.push(
            tx`INSERT INTO karta_cards (account_id, local_id, card_name, last_four_digits, spending_limit, accent_hex, expiration_date, card_type, cut_off_day, due_day, custom_color_start_hex, custom_color_end_hex, use_custom_color, updated_at, is_deleted)
               VALUES (${accountId}, ${card.id}, ${card.cardName}, ${card.lastFourDigits}, ${card.spendingLimit}, ${card.accentHex}, ${card.expirationDate ?? ''}, ${cardType}, ${card.cutOffDay ?? null}, ${card.dueDay ?? null}, ${customColorStartHex}, ${customColorEndHex}, ${useCustomColor}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, local_id) DO UPDATE SET
                 card_name = EXCLUDED.card_name,
                 last_four_digits = EXCLUDED.last_four_digits,
                 spending_limit = EXCLUDED.spending_limit,
                 accent_hex = EXCLUDED.accent_hex,
                 expiration_date = EXCLUDED.expiration_date,
                 card_type = EXCLUDED.card_type,
                 cut_off_day = EXCLUDED.cut_off_day,
                 due_day = EXCLUDED.due_day,
                 custom_color_start_hex = EXCLUDED.custom_color_start_hex,
                 custom_color_end_hex = EXCLUDED.custom_color_end_hex,
                 use_custom_color = EXCLUDED.use_custom_color,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_cards.updated_at`
          );
        }

        // 2. Parent table: karta_ewallets
        for (const wallet of eWallets) {
          const createdAt = Number(wallet.createdAt) || now;
          const updatedAt = clampUpdatedAt(wallet.updatedAt);
          const isDeleted = Boolean(wallet.isDeleted);
          const customColorStartHex = wallet.customColorStartHex ?? null;
          const customColorEndHex = wallet.customColorEndHex ?? null;
          const useCustomColor = Boolean(wallet.useCustomColor);
          queries.push(
            tx`INSERT INTO karta_ewallets (account_id, id, provider, label, balance, custom_color_start_hex, custom_color_end_hex, use_custom_color, created_at, updated_at, is_deleted)
               VALUES (${accountId}, ${wallet.id}, ${wallet.provider}, ${wallet.label ?? null}, ${wallet.balance}, ${customColorStartHex}, ${customColorEndHex}, ${useCustomColor}, ${createdAt}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, id) DO UPDATE SET
                 provider = EXCLUDED.provider,
                 label = EXCLUDED.label,
                 balance = EXCLUDED.balance,
                 custom_color_start_hex = EXCLUDED.custom_color_start_hex,
                 custom_color_end_hex = EXCLUDED.custom_color_end_hex,
                 use_custom_color = EXCLUDED.use_custom_color,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_ewallets.updated_at`
          );
        }

        // 3. Child table: karta_expenses
        for (const expense of expenses) {
          const updatedAt = clampUpdatedAt(expense.updatedAt);
          const isDeleted = Boolean(expense.isDeleted);
          queries.push(
            tx`INSERT INTO karta_expenses (account_id, local_id, title, amount, category, timestamp, card_id, ewallet_id, custom_category_label, updated_at, is_deleted)
               VALUES (${accountId}, ${expense.id}, ${expense.title}, ${expense.amount}, ${expense.category}, ${expense.timestamp}, ${expense.cardId ?? null}, ${expense.eWalletId ?? null}, ${expense.customCategoryLabel ?? null}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, local_id) DO UPDATE SET
                 title = EXCLUDED.title,
                 amount = EXCLUDED.amount,
                 category = EXCLUDED.category,
                 timestamp = EXCLUDED.timestamp,
                 card_id = EXCLUDED.card_id,
                 ewallet_id = EXCLUDED.ewallet_id,
                 custom_category_label = EXCLUDED.custom_category_label,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_expenses.updated_at`
          );
        }

        // 3. Independent table: karta_cash_entries
        for (const entry of cashEntries) {
          const updatedAt = clampUpdatedAt(entry.updatedAt);
          const isDeleted = Boolean(entry.isDeleted);
          queries.push(
            tx`INSERT INTO karta_cash_entries (account_id, local_id, amount, source, timestamp, updated_at, is_deleted)
               VALUES (${accountId}, ${entry.id}, ${entry.amount}, ${entry.source ?? null}, ${entry.timestamp}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, local_id) DO UPDATE SET
                 amount = EXCLUDED.amount,
                 source = EXCLUDED.source,
                 timestamp = EXCLUDED.timestamp,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_cash_entries.updated_at`
          );
        }

        // 5. Child table: karta_subscriptions
        for (const sub of subscriptions) {
          const updatedAt = clampUpdatedAt(sub.updatedAt);
          const isDeleted = Boolean(sub.isDeleted);
          queries.push(
            tx`INSERT INTO karta_subscriptions (account_id, local_id, service_name, amount, billing_cycle, next_billing_timestamp, reminder_days_before, card_id, ewallet_id, custom_interval_days, updated_at, is_deleted)
               VALUES (${accountId}, ${sub.id}, ${sub.serviceName}, ${sub.amount}, ${sub.billingCycle}, ${sub.nextBillingTimestamp}, ${sub.reminderDaysBefore}, ${sub.cardId ?? null}, ${sub.eWalletId ?? null}, ${sub.customIntervalDays ?? null}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, local_id) DO UPDATE SET
                 service_name = EXCLUDED.service_name,
                 amount = EXCLUDED.amount,
                 billing_cycle = EXCLUDED.billing_cycle,
                 next_billing_timestamp = EXCLUDED.next_billing_timestamp,
                 reminder_days_before = EXCLUDED.reminder_days_before,
                 card_id = EXCLUDED.card_id,
                 ewallet_id = EXCLUDED.ewallet_id,
                 custom_interval_days = EXCLUDED.custom_interval_days,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_subscriptions.updated_at`
          );
        }

        // 6. karta_transfers
        for (const transfer of transfers) {
          const createdAt = Number(transfer.createdAt) || now;
          const updatedAt = clampUpdatedAt(transfer.updatedAt);
          const isDeleted = Boolean(transfer.isDeleted);
          queries.push(
            tx`INSERT INTO karta_transfers (account_id, id, from_type, from_id, to_type, to_id, amount, fee_amount, note, created_at, updated_at, is_deleted)
               VALUES (${accountId}, ${transfer.id}, ${transfer.fromType}, ${transfer.fromId ?? null}, ${transfer.toType}, ${transfer.toId ?? null}, ${transfer.amount}, ${Number(transfer.feeAmount) || 0}, ${transfer.note ?? null}, ${createdAt}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, id) DO UPDATE SET
                 from_type = EXCLUDED.from_type,
                 from_id = EXCLUDED.from_id,
                 to_type = EXCLUDED.to_type,
                 to_id = EXCLUDED.to_id,
                 amount = EXCLUDED.amount,
                 fee_amount = EXCLUDED.fee_amount,
                 note = EXCLUDED.note,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_transfers.updated_at`
          );
        }

        // 7. karta_wishlist
        for (const item of wishlist) {
          const createdAt = Number(item.createdAt) || now;
          const updatedAt = clampUpdatedAt(item.updatedAt);
          const isDeleted = Boolean(item.isDeleted);
          queries.push(
            tx`INSERT INTO karta_wishlist (account_id, id, item_name, price, category, status, unlock_at, created_at, updated_at, is_deleted)
               VALUES (${accountId}, ${item.id}, ${item.itemName}, ${item.price}, ${item.category}, ${item.status}, ${Number(item.unlockAt) || now}, ${createdAt}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, id) DO UPDATE SET
                 item_name = EXCLUDED.item_name,
                 price = EXCLUDED.price,
                 category = EXCLUDED.category,
                 status = EXCLUDED.status,
                 unlock_at = EXCLUDED.unlock_at,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_wishlist.updated_at`
          );
        }

        // 8. karta_splits
        for (const split of splits) {
          const createdAt = Number(split.createdAt) || now;
          const updatedAt = clampUpdatedAt(split.updatedAt);
          const isDeleted = Boolean(split.isDeleted);
          queries.push(
            tx`INSERT INTO karta_splits (account_id, id, expense_id, person_name, owed_amount, is_paid, paid_to_type, paid_to_id, created_at, updated_at, is_deleted)
               VALUES (${accountId}, ${split.id}, ${split.expenseId}, ${split.personName}, ${split.owedAmount}, ${Boolean(split.isPaid)}, ${split.paidToType ?? null}, ${split.paidToId ?? null}, ${createdAt}, ${updatedAt}, ${isDeleted})
               ON CONFLICT (account_id, id) DO UPDATE SET
                 expense_id = EXCLUDED.expense_id,
                 person_name = EXCLUDED.person_name,
                 owed_amount = EXCLUDED.owed_amount,
                 is_paid = EXCLUDED.is_paid,
                 paid_to_type = EXCLUDED.paid_to_type,
                 paid_to_id = EXCLUDED.paid_to_id,
                 updated_at = EXCLUDED.updated_at,
                 is_deleted = EXCLUDED.is_deleted
               WHERE EXCLUDED.updated_at > karta_splits.updated_at`
          );
        }

        return queries;
      });
    }

    return res.status(200).json({
      syncedAt: now,
      counts: {
        cards: cards.length,
        eWallets: eWallets.length,
        expenses: expenses.length,
        cashEntries: cashEntries.length,
        subscriptions: subscriptions.length,
        transfers: transfers.length,
        wishlist: wishlist.length,
        splits: splits.length
      }
    });
  } catch (error) {
    console.error('sync push failed:', error);
    return res.status(500).json({ error: 'Internal server error' });
  }
}
