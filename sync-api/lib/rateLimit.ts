import type { VercelRequest } from '@vercel/node';

interface Bucket {
  count: number;
  resetAt: number;
}

const WINDOW_MS = 60 * 1000;
const MAX_IP_FAILURES = 30;
const MAX_USER_FAILURES = 5;

const ipBuckets = new Map<string, Bucket>();
const userBuckets = new Map<string, Bucket>();

export function getClientIp(req: VercelRequest): string {
  const forwarded = req.headers['x-forwarded-for'];
  if (typeof forwarded === 'string' && forwarded.length > 0) {
    return forwarded.split(',')[0].trim();
  }
  if (Array.isArray(forwarded) && forwarded.length > 0) {
    return forwarded[0].trim();
  }
  return req.socket?.remoteAddress || 'unknown';
}

function pruneExpired(map: Map<string, Bucket>, now: number): void {
  if (map.size < 500) return;
  for (const [key, bucket] of map.entries()) {
    if (bucket.resetAt <= now) {
      map.delete(key);
    }
  }
}

function checkBucket(map: Map<string, Bucket>, key: string, max: number, now: number): number | null {
  const bucket = map.get(key);
  if (!bucket || bucket.resetAt <= now) {
    return null;
  }
  if (bucket.count >= max) {
    return Math.max(1, Math.ceil((bucket.resetAt - now) / 1000));
  }
  return null;
}

function incrementBucket(map: Map<string, Bucket>, key: string, max: number, now: number): void {
  pruneExpired(map, now);
  const existing = map.get(key);
  if (!existing || existing.resetAt <= now) {
    map.set(key, { count: 1, resetAt: now + WINDOW_MS });
  } else {
    existing.count += 1;
    // Start the full 1-minute lockout window from the attempt that triggers the limit
    if (existing.count === max) {
      existing.resetAt = now + WINDOW_MS;
    }
  }
}

export function checkAuthRateLimit(ip: string, normalizedUsername: string): {
  allowed: boolean;
  retryAfterSeconds?: number;
} {
  const now = Date.now();
  const ipRetry = checkBucket(ipBuckets, ip, MAX_IP_FAILURES, now);
  if (ipRetry !== null) {
    return { allowed: false, retryAfterSeconds: ipRetry };
  }

  const userRetry = checkBucket(userBuckets, normalizedUsername, MAX_USER_FAILURES, now);
  if (userRetry !== null) {
    return { allowed: false, retryAfterSeconds: userRetry };
  }

  return { allowed: true };
}

export function recordAuthFailure(ip: string, normalizedUsername: string): void {
  const now = Date.now();
  incrementBucket(ipBuckets, ip, MAX_IP_FAILURES, now);
  incrementBucket(userBuckets, normalizedUsername, MAX_USER_FAILURES, now);
}

export function clearAuthFailures(ip: string, normalizedUsername: string): void {
  ipBuckets.delete(ip);
  userBuckets.delete(normalizedUsername);
}
