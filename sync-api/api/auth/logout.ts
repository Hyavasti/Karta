import type { VercelRequest, VercelResponse } from '@vercel/node';
import { ensureSchema } from '../../lib/schema';
import { authenticateRequest, revokeSession } from '../../lib/session';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.setHeader('Allow', 'POST');
    return res.status(405).json({ error: 'Method not allowed' });
  }

  try {
    await ensureSchema();
    const session = await authenticateRequest(req);
    if (session) {
      await revokeSession(session.tokenHash);
    }
    return res.status(200).json({ success: true });
  } catch (error) {
    console.error('logout failed:', error);
    return res.status(500).json({ error: 'Internal server error' });
  }
}
