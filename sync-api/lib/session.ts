import type { VercelRequest } from '@vercel/node';
import { generateSessionToken, hashSessionToken } from './auth';
import { getSql } from './db';

const SESSION_TTL_MS = 30 * 24 * 60 * 60 * 1000;

export interface AuthenticatedSession {
  userId: string;
  tokenHash: string;
}

export async function createSession(userId: string): Promise<string> {
  const token = generateSessionToken();
  const tokenHash = hashSessionToken(token);
  const now = Date.now();
  const expiresAt = now + SESSION_TTL_MS;

  const sql = getSql();
  await sql`
    INSERT INTO karta_sessions (token_hash, user_id, created_at, expires_at)
    VALUES (${tokenHash}, ${userId}, ${now}, ${expiresAt})
  `;

  return token;
}

export async function authenticateRequest(req: VercelRequest): Promise<AuthenticatedSession | null> {
  const authHeader = req.headers.authorization;
  if (typeof authHeader !== 'string' || !authHeader.startsWith('Bearer ')) {
    return null;
  }

  const rawToken = authHeader.slice('Bearer '.length).trim();
  if (!rawToken) {
    return null;
  }

  const tokenHash = hashSessionToken(rawToken);
  const now = Date.now();
  const sql = getSql();

  const rows = await sql`
    SELECT user_id
    FROM karta_sessions
    WHERE token_hash = ${tokenHash}
      AND expires_at > ${now}
    LIMIT 1
  `;

  if (rows.length === 0) {
    return null;
  }

  return {
    userId: rows[0].user_id as string,
    tokenHash
  };
}

export async function revokeSession(tokenHash: string): Promise<void> {
  const sql = getSql();
  await sql`
    DELETE FROM karta_sessions
    WHERE token_hash = ${tokenHash}
  `;
}
