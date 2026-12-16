import crypto from 'node:crypto';
import type { VercelRequest, VercelResponse } from '@vercel/node';
import { hashSyncPin, isValidSyncPin, verifyPinHash } from '../../lib/auth';
import { getSql } from '../../lib/db';
import { ensureSchema } from '../../lib/schema';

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
    await ensureSchema();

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
    const sql = getSql();

    const existing = await sql`
      SELECT account_id, username, sync_pin_hash
      FROM karta_users
      WHERE LOWER(username) = LOWER(${normalizedUsername})
      LIMIT 1
    `;

    if (mode === 'signup') {
      if (existing.length > 0) {
        return res.status(409).json({ error: 'Username is already taken' });
      }

      const accountId = crypto.randomUUID();
      const pinHash = hashSyncPin(syncPin);

      await sql`
        INSERT INTO karta_users (account_id, username, sync_pin_hash)
        VALUES (${accountId}, ${normalizedUsername}, ${pinHash})
      `;

      return res.status(201).json({
        accountId,
        username: normalizedUsername
      });
    }

    if (existing.length === 0) {
      return res.status(404).json({ error: 'Account not found' });
    }

    const user = existing[0];
    const valid = verifyPinHash(syncPin, user.sync_pin_hash as string);
    if (!valid) {
      return res.status(401).json({ error: 'Invalid PIN' });
    }

    return res.status(200).json({
      accountId: user.account_id as string,
      username: user.username as string
    });
  } catch (error) {
    console.error('register-or-login failed:', error);
    return res.status(500).json({ error: 'Internal server error' });
  }
}
