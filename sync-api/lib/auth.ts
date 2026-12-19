import crypto from 'node:crypto';

const PIN_REGEX = /^\d{4}$/;
const SCRYPT_KEY_LEN = 64;
const SCRYPT_OPTIONS: crypto.ScryptOptions = { N: 16384, r: 8, p: 1, maxmem: 32 * 1024 * 1024 };
const SALT_BYTES = 16;

export interface PinVerificationResult {
  valid: boolean;
  needsRehash: boolean;
}

export function isValidSyncPin(pin: unknown): pin is string {
  return typeof pin === 'string' && PIN_REGEX.test(pin);
}

export function hashSyncPin(pin: string): string {
  const salt = crypto.randomBytes(SALT_BYTES).toString('hex');
  const derived = crypto.scryptSync(pin, salt, SCRYPT_KEY_LEN, SCRYPT_OPTIONS).toString('hex');
  return `${salt}:${derived}`;
}

export function verifyPinHash(pin: string, storedHash: string): PinVerificationResult {
  if (storedHash.includes(':')) {
    const [salt, expectedHex] = storedHash.split(':');
    if (!salt || !expectedHex) {
      return { valid: false, needsRehash: false };
    }
    const actual = crypto.scryptSync(pin, salt, SCRYPT_KEY_LEN, SCRYPT_OPTIONS);
    const expected = Buffer.from(expectedHex, 'hex');
    if (actual.length !== expected.length) {
      return { valid: false, needsRehash: false };
    }
    return {
      valid: crypto.timingSafeEqual(actual, expected),
      needsRehash: false
    };
  }

  // Legacy SHA-256 verification with transparent upgrade signal
  const legacyActual = crypto.createHash('sha256').update(pin, 'utf8').digest();
  const legacyExpected = Buffer.from(storedHash, 'hex');
  if (legacyActual.length !== legacyExpected.length) {
    return { valid: false, needsRehash: false };
  }
  const valid = crypto.timingSafeEqual(legacyActual, legacyExpected);
  return { valid, needsRehash: valid };
}

export function generateSessionToken(): string {
  return crypto.randomBytes(32).toString('hex');
}

export function hashSessionToken(token: string): string {
  return crypto.createHash('sha256').update(token, 'utf8').digest('hex');
}
