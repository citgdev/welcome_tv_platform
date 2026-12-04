/**
 * Mock CITG TV API for development (plan section 6).
 *
 * No dependencies — just `node server.js`. Reads the .json files next to it on
 * every request, so you can edit a response and see the TV change on the next
 * 10-second poll without restarting.
 *
 *   node server.js            # listens on 0.0.0.0:8080
 *   node server.js 9000       # another port
 *
 * Point the debug build at it:
 *   emulator  -> http://10.0.2.2:8080/   (already the default)
 *   real box  -> http://<your-laptop-ip>:8080/
 *
 * Handy while testing:
 *   - Set "state" to "vacant" in state.json and bump "version" -> the TV should
 *     drop the guest's name within ~10 s.
 *   - Stop this server -> the TV should fall back to Vacant within ~30 s.
 *   - Outage without stopping it: create an empty file named DOWN next to
 *     this one. Every request then gets 503, as if the CITG server were down;
 *     delete the file and the TV recovers on its next poll.
 *   - Set "clear_apps": true -> the box wipes streaming sign-ins and POSTs
 *     /cleared, which this server logs.
 *
 * The PIN is 1234. Any other 4 digits returns 401; six wrong tries in a row
 * returns 429, so you can exercise the lockout message.
 */

const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = Number(process.argv[2]) || 8080;
const CORRECT_PIN = '1234';
const MAX_ATTEMPTS = 5;

let wrongAttempts = 0;

function readJson(name) {
  const file = path.join(__dirname, `${name}.json`);
  return JSON.parse(fs.readFileSync(file, 'utf8'));
}

const ASSETS_DIR = path.join(__dirname, '..', 'assets');

const MIME = {
  '.png': 'image/png',
  '.webp': 'image/webp',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
};

/**
 * Serves ../assets so the box can download the logo and hotel photo the same
 * way it will in production — over HTTP, from a URL in /content.
 */
function serveAsset(res, urlPath) {
  // Strip /assets/ and refuse anything trying to climb out of the folder.
  const rel = decodeURIComponent(urlPath.replace(/^\/assets\//, ''));
  const file = path.join(ASSETS_DIR, rel);
  if (!file.startsWith(ASSETS_DIR)) return send(res, 403, { error: 'forbidden' });
  if (!fs.existsSync(file) || !fs.statSync(file).isFile()) {
    return send(res, 404, { error: 'no such asset', rel });
  }
  const body = fs.readFileSync(file);
  res.writeHead(200, {
    'Content-Type': MIME[path.extname(file).toLowerCase()] || 'application/octet-stream',
    'Content-Length': body.length,
    'Cache-Control': 'no-cache',
  });
  res.end(body);
}

/**
 * Fills in logo_url / photo_url from whatever host the box used to reach us, so
 * the same content.json works from the emulator (10.0.2.2) and from a real box
 * on the LAN. Set either field in content.json to override.
 */
function withAssetUrls(content, req) {
  const base = `http://${req.headers.host}`;
  const out = { ...content };
  if (!out.logo_url && fs.existsSync(path.join(ASSETS_DIR, 'logo', 'logo.png'))) {
    out.logo_url = `${base}/assets/logo/logo.png`;
  }
  if (!out.photo_url && fs.existsSync(path.join(ASSETS_DIR, 'photos', 'hotel.webp'))) {
    out.photo_url = `${base}/assets/photos/hotel.webp`;
  }
  return out;
}

function send(res, status, body) {
  const payload = body === undefined ? '' : JSON.stringify(body);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(payload),
  });
  res.end(payload);
}

function readBody(req) {
  return new Promise((resolve) => {
    let raw = '';
    req.on('data', (chunk) => { raw += chunk; });
    req.on('end', () => {
      try {
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        resolve({});
      }
    });
  });
}

const server = http.createServer(async (req, res) => {
  // Strip a leading /api/tv so the same server works whichever base URL you set.
  const url = req.url.split('?')[0].replace(/^\/api\/tv/, '');
  const route = `${req.method} ${url}`;
  console.log(new Date().toISOString(), route);

  if (fs.existsSync(path.join(__dirname, 'DOWN'))) {
    console.log('   503: outage switch on (mock-api/DOWN exists)');
    return send(res, 503, { error: 'server down (mock-api/DOWN exists)' });
  }

  if (req.method === 'GET' && url.startsWith('/assets/')) {
    return serveAsset(res, url);
  }

  try {
    switch (route) {
      case 'POST /register': {
        const body = await readBody(req);
        if (!body.setup_code) return send(res, 404, { error: 'missing setup_code' });
        return send(res, 200, {
          device_token: 'mock-token-' + body.setup_code.toLowerCase(),
          hotel_code: String(body.setup_code).split('-')[0] || 'CRHT',
        });
      }

      case 'GET /state':
        return send(res, 200, readJson('state'));

      case 'GET /content':
        return send(res, 200, withAssetUrls(readJson('content'), req));

      case 'GET /guest': {
        const state = readJson('state');
        if (state.state !== 'occupied') return send(res, 404, { error: 'vacant' });
        return send(res, 200, readJson('guest'));
      }

      case 'POST /folio': {
        const body = await readBody(req);
        if (wrongAttempts >= MAX_ATTEMPTS) {
          return send(res, 429, { error: 'locked' });
        }
        if (body.pin !== CORRECT_PIN) {
          wrongAttempts += 1;
          console.log(`   wrong PIN (${wrongAttempts}/${MAX_ATTEMPTS})`);
          return send(res, 401, { error: 'wrong pin' });
        }
        wrongAttempts = 0;
        // Stamped "now", so the app shows "Updated just now".
        return send(res, 200, { ...readJson('folio'), updated_at: new Date().toISOString().replace(/\.\d{3}Z$/, '+00:00') });
      }

      case 'POST /heartbeat': {
        const body = await readBody(req);
        console.log('   heartbeat', JSON.stringify(body));
        return send(res, 204);
      }

      case 'POST /cleared': {
        await readBody(req);
        console.log('   box confirmed the check-out wipe');
        return send(res, 204);
      }

      default:
        return send(res, 404, { error: 'no such endpoint', route });
    }
  } catch (err) {
    console.error('   failed:', err.message);
    return send(res, 500, { error: err.message });
  }
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Mock CITG TV API on http://0.0.0.0:${PORT}/`);
  console.log(`PIN is ${CORRECT_PIN}. Edit the .json files to change responses.`);
});
