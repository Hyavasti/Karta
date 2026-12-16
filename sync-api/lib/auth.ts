import crypto from 'node:crypto';
import { getSql } from './db';

const PIN_REGEX = /^\d{4,6}$/;

export function isValidSyncPin(pin: unknown): pin is string {
  return typeof pin === 'string' && PIN_REGEX.test(pin);
}

export function hashSyncPin(pin: string): string {
  return crypto.createHash('sha256').update(pin, 'utf8').digest('hex');
}

export function verifyPinHash(pin: string, expectedHash: string): boolean {
  const actual = Buffer.from(hashSyncPin(pin), 'hex');
  const expected = Buffer.from(expectedHash, 'hex');
  if (actual.length !== expected.length) return false;
  return crypto.timingSafeEqual(actual, expected);
}

export async function verifyAccountCredentials(
  accountId: string,
  syncPin: string
): Promise<boolean> {
  const sql = getSql();
  const rows = await sql`
    SELECT sync_pin_hash
    FROM karta_users
    WHERE account_id = ${accountId}
    LIMIT 1
  `;

  if (rows.length === 0) return false;
  const storedHash = rows[0].sync_pin_hash as string;
  return verifyPinHash(syncPin, storedHash);
}
