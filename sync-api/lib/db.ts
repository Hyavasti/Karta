import { Pool, neon } from '@neondatabase/serverless';

let cachedPool: Pool | null = null;

function getDatabaseUrl(): string {
  const url = process.env.DATABASE_URL;
  if (!url) {
    throw new Error('DATABASE_URL environment variable is not configured');
  }
  return url;
}

export function getSql() {
  return neon(getDatabaseUrl());
}

export function getPool(): Pool {
  if (!cachedPool) {
    cachedPool = new Pool({ connectionString: getDatabaseUrl() });
  }
  return cachedPool;
}
