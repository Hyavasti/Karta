import crypto from 'node:crypto';
import type { VercelRequest, VercelResponse } from '@vercel/node';
import { hashSyncPin, isValidSyncPin, verifyPinHash } from '../../lib/auth';
import { getSql } from '../../lib/db';
import {
  checkAuthRateLimit,
  clearAuthFailures,
  getClientIp,
  recordAuthFailure
} from '../../lib/rateLimit';
import { ensureSchema } from '../../lib/schema';
import { createSession } from '../../lib/session';

type AuthMode = 'signup' | 'login';

function parseAuthMode(raw: unknown): AuthMode | null {
  if (raw === 'signup' || raw === 'login') return raw;
  return null;
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.setHeader('Allow', 'POST');
    return res.status(405).json({ error: 'Method not allowed' });
  }

  try {
    const rawUsername = req.body?.username;
    const syncPin = req.body?.syncPin;
    const mode = parseAuthMode(req.body?.mode);

    if (typeof rawUsername !== 'string' || rawUsername.trim().length < 2 || rawUsername.trim().length > 64) {
      return res.status(400).json({ error: 'Username must be between 2 and 64 characters' });
    }

    if (!isValidSyncPin(syncPin)) {
      return res.status(400).json({ error: 'Sync PIN must be 4 to 6 digits' });
    }

    if (!mode) {
      return res.status(400).json({ error: 'Mode must be "signup" or "login"' });
    }

    const normalizedUsername = rawUsername.trim().toLowerCase();
    const clientIp = getClientIp(req);
    const rateLimit = checkAuthRateLimit(clientIp, normalizedUsername);
    if (!rateLimit.allowed) {
      const retryAfterSeconds = rateLimit.retryAfterSeconds ?? 60;
      res.setHeader('Retry-After', String(retryAfterSeconds));
      return res.status(429).json({
        error: `Too many failed attempts. Try again in ${retryAfterSeconds}s.`,
        retryAfterSeconds
      });
    }

    await ensureSchema();

    const sql = getSql();
    const existing = await sql`
      SELECT account_id, username, sync_pin_hash
      FROM karta_users
      WHERE LOWER(username) = LOWER(${normalizedUsername})
      LIMIT 1
    `;

    if (mode === 'signup') {
      if (existing.length > 0) {
        recordAuthFailure(clientIp, normalizedUsername);
        return res.status(409).json({ error: 'Username is already taken' });
      }

      const accountId = crypto.randomUUID();
      const pinHash = hashSyncPin(syncPin);

      await sql`
        INSERT INTO karta_users (account_id, username, sync_pin_hash)
        VALUES (${accountId}, ${normalizedUsername}, ${pinHash})
      `;

      clearAuthFailures(clientIp, normalizedUsername);
      const sessionToken = await createSession(accountId);

      return res.status(201).json({
        accountId,
        username: normalizedUsername,
        sessionToken
      });
    }

    if (existing.length === 0) {
      recordAuthFailure(clientIp, normalizedUsername);
      return res.status(404).json({ error: 'Account not found' });
    }

    const user = existing[0];
    const verification = verifyPinHash(syncPin, user.sync_pin_hash as string);
    if (!verification.valid) {
      recordAuthFailure(clientIp, normalizedUsername);
      return res.status(401).json({ error: 'Invalid PIN' });
    }

    if (verification.needsRehash) {
      const upgradedHash = hashSyncPin(syncPin);
      await sql`
        UPDATE karta_users
        SET sync_pin_hash = ${upgradedHash}
        WHERE account_id = ${user.account_id as string}
      `;
    }

    clearAuthFailures(clientIp, normalizedUsername);
    const sessionToken = await createSession(user.account_id as string);

    return res.status(200).json({
      accountId: user.account_id as string,
      username: user.username as string,
      sessionToken
    });
  } catch (error) {
    console.error('register-or-login failed:', error);
    return res.status(500).json({ error: 'Internal server error' });
  }
}
