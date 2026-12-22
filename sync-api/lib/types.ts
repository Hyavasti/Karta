export interface CardPayload {
  id: number;
  cardName: string;
  lastFourDigits: string;
  spendingLimit: number;
  accentHex: string;
  expirationDate: string;
  cardType?: string;
  cutOffDay?: number | null;
  dueDay?: number | null;
  customColorStartHex?: string | null;
  customColorEndHex?: string | null;
  useCustomColor?: boolean;
  updatedAt: number;
  isDeleted: boolean;
}

export interface EWalletPayload {
  id: string;
  provider: string;
  label: string | null;
  balance: number;
  customColorStartHex?: string | null;
  customColorEndHex?: string | null;
  useCustomColor?: boolean;
  createdAt: number;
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
  eWalletId?: string | null;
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
  eWalletId?: string | null;
  customIntervalDays: number | null;
  updatedAt: number;
  isDeleted: boolean;
}

export interface TransferPayload {
  id: string;
  fromType: string;
  fromId: string | null;
  toType: string;
  toId: string | null;
  amount: number;
  feeAmount: number;
  note: string | null;
  createdAt: number;
  updatedAt: number;
  isDeleted: boolean;
}

export interface WishlistPayload {
  id: string;
  itemName: string;
  price: number;
  category: string;
  status: string;
  unlockAt: number;
  createdAt: number;
  updatedAt: number;
  isDeleted: boolean;
}

export interface SplitPayload {
  id: string;
  expenseId: number;
  personName: string;
  owedAmount: number;
  isPaid: boolean;
  paidToType: string | null;
  paidToId: string | null;
  createdAt: number;
  updatedAt: number;
  isDeleted: boolean;
}
