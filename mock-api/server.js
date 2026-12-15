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
 *   - Birthday: create an empty file named BIRTHDAY next to this one. /guest
 *     then answers "birthday": true (with "birthday_name" from guest.json, if
 *     set) and /state reports version + 1, as the real server does, so the TV
 *     switches within ~10 s. Delete the file to switch it off.
 *   - Guest details failing on their own: create an empty file named
 *     GUEST_DOWN next to this one. Only /guest then gets 503 (/state still
 *     answers), as in a network blip just as a stay changes. Change guest.json,
 *     bump "version", wait a poll, delete the file: the TV must still pick up
 *     the change on its next poll.
 *   - Duplicate-IP warning: add "ip_shared": true to state.json. The TV shows
 *     NETWORK WARNING within ~10 s and keeps it (outages and restarts too)
 *     until state.json says false again. The box's IP (X-Box-Ip) is logged
 *     whenever it changes.
 */

const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = Number(process.argv[2]) || 8080;

/** True while the BIRTHDAY switch file exists next to this server. */
function birthdayOn() {
  return fs.existsSync(path.join(__dirname, 'BIRTHDAY'));
}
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

let lastBoxIp;

const server = http.createServer(async (req, res) => {
  // Strip a leading /api/tv so the same server works whichever base URL you set.
  const url = req.url.split('?')[0].replace(/^\/api\/tv/, '');
  const route = `${req.method} ${url}`;
  console.log(new Date().toISOString(), route);
  // The box sends its LAN IP on every call (the real server saves it on TV Boxes).
  const boxIp = req.headers['x-box-ip'] || null;
  if (boxIp !== lastBoxIp) {
    console.log(`   box IP: ${boxIp || 'none sent'}`);
    lastBoxIp = boxIp;
  }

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
        // The hotel the box was set up for (tools/setup-box.ps1 -HotelId).
        // The real server lists the box in that hotel's TV Boxes page.
        if (!(Number.isInteger(body.hotel_id) && body.hotel_id > 0)) {
          return send(res, 400, { error: 'missing hotel_id' });
        }
        console.log(`   box ${body.setup_code} registered for hotel ${body.hotel_id}`);
        return send(res, 200, {
          device_token: 'mock-token-' + body.setup_code.toLowerCase(),
        });
      }

      case 'GET /state': {
        const state = readJson('state');
        // One higher on a birthday, like the real server: the TV sees a new
        // version and fetches /guest again.
        if (birthdayOn() && state.state === 'occupied') state.version = (state.version || 0) + 1;
        return send(res, 200, state);
      }

      case 'GET /content':
        // No logo, photo or welcome message: the app has them built in.
        return send(res, 200, readJson('content'));

      case 'GET /guest': {
        if (fs.existsSync(path.join(__dirname, 'GUEST_DOWN'))) {
          console.log('   503: guest switch on (mock-api/GUEST_DOWN exists)');
          return send(res, 503, { error: 'guest down (mock-api/GUEST_DOWN exists)' });
        }
        const state = readJson('state');
        if (state.state !== 'occupied') return send(res, 404, { error: 'vacant' });
        const guest = readJson('guest');
        if (birthdayOn()) {
          guest.birthday = true;
        } else {
          delete guest.birthday;
          delete guest.birthday_name; // sent only with the birthday, as the real server
        }
        return send(res, 200, guest);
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
  console.log('Edit the .json files to change responses.');
});
