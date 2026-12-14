import http from 'node:http';
import fs from 'node:fs/promises';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PORT = Number(process.env.PORT || 8787);
const HOST = process.env.HOST || '0.0.0.0';
const DATA_DIR = path.resolve(process.env.DATA_DIR || path.join(__dirname, 'data'));
const MAX_BODY_BYTES = 512 * 1024;
const RATE_WINDOW_MS = 60_000;
const RATE_LIMIT = 60;

const ipBuckets = new Map();

function isRateLimited(ip) {
  const now = Date.now();
  let list = ipBuckets.get(ip);
  if (!list) {
    list = [];
    ipBuckets.set(ip, list);
  }
  const cutoff = now - RATE_WINDOW_MS;
  while (list.length > 0 && list[0] < cutoff) list.shift();
  if (list.length >= RATE_LIMIT) return true;
  list.push(now);
  if (ipBuckets.size > 5000) {
    for (const [k, v] of ipBuckets.entries()) {
      if (v.length === 0 || v[v.length - 1] < cutoff) ipBuckets.delete(k);
    }
  }
  return false;
}

function sha256Hex(str) {
  return crypto.createHash('sha256').update(String(str)).digest('hex');
}

function timingSafeHexEqual(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string' || a.length !== b.length) return false;
  return crypto.timingSafeEqual(Buffer.from(a, 'utf8'), Buffer.from(b, 'utf8'));
}

function generateRoomId() {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789';
  const bytes = crypto.randomBytes(10);
  let id = '';
  for (let i = 0; i < 10; i++) id += alphabet[bytes[i] % alphabet.length];
  return id;
}

function isValidRoomId(id) {
  return typeof id === 'string' && /^[A-Za-z0-9_-]{6,32}$/.test(id);
}

function sendJson(res, status, data) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, X-Sync-Key',
    'Access-Control-Max-Age': '86400',
    'Cache-Control': 'no-store'
  });
  res.end(body);
}

async function readJsonBody(req) {
  const chunks = [];
  let total = 0;
  for await (const chunk of req) {
    total += chunk.length;
    if (total > MAX_BODY_BYTES) {
      const err = new Error('Payload too large');
      err.statusCode = 413;
      throw err;
    }
    chunks.push(chunk);
  }
  const text = Buffer.concat(chunks).toString('utf8');
  try {
    return JSON.parse(text);
  } catch {
    const err = new Error('Invalid JSON body');
    err.statusCode = 400;
    throw err;
  }
}

async function readRoom(id) {
  const filePath = path.join(DATA_DIR, `${id}.json`);
  try {
    const raw = await fs.readFile(filePath, 'utf8');
    return JSON.parse(raw);
  } catch (err) {
    if (err.code === 'ENOENT') return null;
    throw err;
  }
}

async function writeRoomAtomic(id, record) {
  await fs.mkdir(DATA_DIR, { recursive: true });
  const filePath = path.join(DATA_DIR, `${id}.json`);
  const tmpPath = `${filePath}.${crypto.randomBytes(4).toString('hex')}.tmp`;
  await fs.writeFile(tmpPath, JSON.stringify(record), 'utf8');
  await fs.rename(tmpPath, filePath);
}

function validateSyncPayload(body) {
  if (!body || typeof body !== 'object') return 'Missing body';
  if (!body.state || !Array.isArray(body.state.setlists)) return 'Invalid state.setlists';
  return null;
}

const server = http.createServer(async (req, res) => {
  if (req.method === 'OPTIONS') {
    res.writeHead(204, {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, POST, PUT, OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type, X-Sync-Key',
      'Access-Control-Max-Age': '86400'
    });
    res.end();
    return;
  }

  const clientIp = (req.headers['x-forwarded-for'] || '').toString().split(',')[0].trim()
    || req.socket.remoteAddress
    || 'unknown';
  if (isRateLimited(clientIp)) {
    sendJson(res, 429, { error: 'Too many requests' });
    return;
  }

  const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
  const pathname = url.pathname;

  try {
    if (req.method === 'GET' && pathname === '/api/health') {
      sendJson(res, 200, { ok: true, time: Date.now() });
      return;
    }

    if (req.method === 'POST' && pathname === '/api/sync') {
      const body = await readJsonBody(req);
      const invalidMsg = validateSyncPayload(body);
      if (invalidMsg) {
        sendJson(res, 400, { error: invalidMsg });
        return;
      }

      let id = generateRoomId();
      while (await readRoom(id)) id = generateRoomId();

      const writeKey = crypto.randomBytes(12).toString('hex');
      const updatedAt = Number(body.updatedAt) || Date.now();
      await writeRoomAtomic(id, {
        id,
        writeKeyHash: sha256Hex(writeKey),
        updatedAt,
        state: body.state,
        createdAt: Date.now()
      });

      sendJson(res, 201, { id, writeKey, updatedAt });
      return;
    }

    const roomMatch = pathname.match(/^\/api\/sync\/([A-Za-z0-9_-]+)$/);
    if (roomMatch) {
      const id = roomMatch[1];
      if (!isValidRoomId(id)) {
        sendJson(res, 400, { error: 'Invalid room ID' });
        return;
      }

      if (req.method === 'GET') {
        const stored = await readRoom(id);
        if (!stored) {
          sendJson(res, 404, { error: 'Room not found' });
          return;
        }
        sendJson(res, 200, {
          id: stored.id,
          updatedAt: stored.updatedAt,
          state: stored.state
        });
        return;
      }

      if (req.method === 'PUT') {
        const stored = await readRoom(id);
        if (!stored) {
          sendJson(res, 404, { error: 'Room not found' });
          return;
        }
        const providedKey = (req.headers['x-sync-key'] || '').toString();
        if (!providedKey || !timingSafeHexEqual(sha256Hex(providedKey), stored.writeKeyHash)) {
          sendJson(res, 403, { error: 'Invalid X-Sync-Key' });
          return;
        }

        const body = await readJsonBody(req);
        const invalidMsg = validateSyncPayload(body);
        if (invalidMsg) {
          sendJson(res, 400, { error: invalidMsg });
          return;
        }

        const nextUpdatedAt = Number(body.updatedAt) || Date.now();
        const force = url.searchParams.get('force') === '1';
        if (!force && nextUpdatedAt < (Number(stored.updatedAt) || 0)) {
          sendJson(res, 409, { error: 'Stale update rejected', serverUpdatedAt: stored.updatedAt });
          return;
        }

        await writeRoomAtomic(id, {
          ...stored,
          updatedAt: nextUpdatedAt,
          state: body.state
        });

        sendJson(res, 200, { ok: true, updatedAt: nextUpdatedAt });
        return;
      }
    }

    sendJson(res, 404, { error: 'Not found' });
  } catch (err) {
    const status = err.statusCode || 500;
    sendJson(res, status, { error: err.message || 'Internal server error' });
  }
});

await fs.mkdir(DATA_DIR, { recursive: true });
server.listen(PORT, HOST, () => {
  console.log(`NORD SHEETS sync server listening on http://${HOST}:${PORT} (data: ${DATA_DIR})`);
});

for (const sig of ['SIGINT', 'SIGTERM']) {
  process.on(sig, () => {
    server.close(() => process.exit(0));
  });
}
