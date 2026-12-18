export interface CardPayload {
  id: number;
  cardName: string;
  lastFourDigits: string;
  spendingLimit: number;
  accentHex: string;
  expirationDate: string;
  updatedAt: number;
  isDeleted: boolean;
}

export interface ExpensePayload {
  id: number;
  title: string;
  amount: number;
  category: string;
  timestamp: number;
  cardId: number | null;
  customCategoryLabel: string | null;
  updatedAt: number;
  isDeleted: boolean;
}

export interface CashEntryPayload {
  id: number;
  amount: number;
  source: string | null;
  timestamp: number;
  updatedAt: number;
  isDeleted: boolean;
}

export interface SubscriptionPayload {
  id: number;
  serviceName: string;
  amount: number;
  billingCycle: string;
  nextBillingTimestamp: number;
  reminderDaysBefore: number;
  cardId: number | null;
  customIntervalDays: number | null;
  updatedAt: number;
  isDeleted: boolean;
}
