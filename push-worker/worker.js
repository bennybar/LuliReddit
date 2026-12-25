// Ilay instant inbox notifications for iPhone.
//
// Runs in the owner's Cloudflare account, every minute: reads the Reddit inbox's
// unread list with the sign-in the app registered, and sends an Apple push for
// each new item, worded and routed like the app's own notifications
// (InboxNotifications.show / InboxModule.parseUnread).
//
// Secrets: APNS_KEY (the .p8's text), APNS_KEY_ID, APNS_TEAM_ID, BUNDLE_ID,
// PAIR_KEY (what the app sends to register). Binding: KV.
//
// With the website sign-in it can also forward Reddit's own notifications (the
// bell's list: upvotes, trending, awards, community and mod notices), every 5
// minutes, for the kinds the app turned on (`reddit`).
//
// HTTP: POST /register {deviceToken, userAgent, account (the username, for a
// notification's Mark as read and Reply buttons), and refreshToken + clientId (API
// sign-in) or cookie (website sign-in), reddit: [kinds]}, POST /unregister, POST /check (one run
// now), POST /test (a sample notification), GET /status: each with `Authorization: Bearer <PAIR_KEY>`.

export default {
  async fetch(request, env) {
    if (request.headers.get('Authorization') !== `Bearer ${env.PAIR_KEY}`) return new Response('', { status: 401 });
    const path = new URL(request.url).pathname;
    if (request.method === 'POST' && path === '/register') {
      const r = await request.json();
      if (!r.deviceToken || !(r.cookie || (r.refreshToken && r.clientId))) return Response.json({ error: 'missing fields' }, { status: 400 });
      const old = await device(env);
      await env.KV.put('device', JSON.stringify({
        deviceToken: r.deviceToken, refreshToken: r.refreshToken, clientId: r.clientId, cookie: r.cookie,
        reddit: Array.isArray(r.reddit) ? r.reddit : [], account: r.account,
        userAgent: r.userAgent || 'web:ilay-push:1', sandbox: old?.deviceToken === r.deviceToken ? old.sandbox : undefined,
      }));
      // Another sign-in: its own token, and its unread list primes again (no burst of old items).
      if (old?.refreshToken !== r.refreshToken || account(old?.cookie) !== account(r.cookie)) {
        await Promise.all([env.KV.delete('token'), env.KV.delete('seen'), env.KV.delete('rseen')]);
      }
      return Response.json({ ok: true });
    }
    if (request.method === 'POST' && path === '/unregister') {
      await Promise.all(['device', 'token', 'seen', 'rseen'].map((k) => env.KV.delete(k)));
      return Response.json({ ok: true });
    }
    if (request.method === 'POST' && path === '/test') {
      // A sample notification, to see the whole way to the phone works.
      const dev = await device(env);
      if (!dev) return Response.json({ result: 'not registered' });
      const sample = { name: `t4_test${Date.now()}`, author: 'Ilay', was_comment: false, subject: 'Instant notifications work', body: 'This came from your Cloudflare Worker.' };
      // No buttons on it: there is nothing on Reddit to mark read or reply to.
      return Response.json({ result: await send(env, dev, `inbox_${sample.name}`, notification(sample), Date.now()) });
    }
    if (request.method === 'POST' && path === '/check') {
      return Response.json({ result: await check(env, Date.now(), true) });
    }
    if (request.method === 'GET' && path === '/status') {
      return Response.json({
        registered: !!(await device(env)), lastOk: Number((await env.KV.get('lastOk')) ?? 0),
        lastError: (await env.KV.get('lastError')) ?? null,
      });
    }
    return new Response('', { status: 404 });
  },

  async scheduled(event, env, ctx) {
    // Reddit's notification list is a big page: every 5 minutes is enough for it.
    const minute = Math.floor(event.scheduledTime / 60_000);
    ctx.waitUntil(check(env, event.scheduledTime, minute % 5 === 0));
  },
};

async function device(env) {
  return JSON.parse((await env.KV.get('device')) ?? 'null');
}

// The website session's account (its reddit_session cookie).
function account(cookie) {
  return /(?:^|;\s*)reddit_session=([^;]*)/.exec(cookie ?? '')?.[1] ?? null;
}

export async function check(env, now = Date.now(), withReddit = false) {
  let result = await run(env, now);
  if (withReddit) {
    const dev = await device(env);
    if (dev?.cookie && dev.reddit?.length) result = `${result}; reddit: ${await redditNotifications(env, dev, now)}`;
  }
  // Kept for /status, written only when it changes.
  const error = result.split('; ').every((r) => /^(reddit: )?(nothing new|pushed|not registered)/.test(r)) ? null : result;
  if (error !== ((await env.KV.get('lastError')) ?? null)) {
    if (error) await env.KV.put('lastError', error); else await env.KV.delete('lastError');
  }
  return result;
}

async function run(env, now) {
  const dev = await device(env);
  if (!dev) return 'not registered';
  if (dev.cookie) return handle(env, dev, await unreadWeb(dev), now);
  let token = await accessToken(env, dev, now);
  if (!token) return 'no token';
  let res = await unread(dev, token);
  if (res.status === 401) {
    await env.KV.delete('token');
    token = await accessToken(env, dev, now);
    if (!token) return 'no token';
    res = await unread(dev, token);
  }
  return handle(env, dev, res, now);
}

async function handle(env, dev, res, now) {
  if (!res.ok) return `reddit ${res.status}`;
  if (!(res.headers.get('content-type') ?? '').includes('json')) return `reddit ${res.status}: not JSON (blocked or signed out)`;
  const items = ((await res.json())?.data?.children ?? []).map((c) => c?.data).filter((d) => d?.name);
  const ids = items.map((d) => d.name);
  const stored = await env.KV.get('seen');
  const seen = new Set(JSON.parse(stored ?? '[]'));
  // The first look only primes: what's already unread isn't news.
  const fresh = stored == null ? [] : items.filter((d) => !seen.has(d.name)).reverse();
  let failed = false;
  for (const d of fresh.slice(-5)) {
    const status = await push(env, dev, d, now);
    if (status === 'gone') {
      await Promise.all(['device', 'token', 'seen'].map((k) => env.KV.delete(k)));
      return 'device gone';
    }
    if (status !== 'ok') failed = true;
  }
  // Not delivered: left unseen, so the next run tries again.
  const keep = failed ? ids.filter((id) => seen.has(id)) : ids;
  const same = stored != null && keep.length === seen.size && keep.every((id) => seen.has(id));
  if (!same) await env.KV.put('seen', JSON.stringify(keep));
  // "Alive" for the app (it notifies itself when this goes quiet), written at most
  // every 5 minutes: KV's free plan allows 1,000 writes a day.
  const lastOk = Number((await env.KV.get('lastOk')) ?? 0);
  if (!failed && now - lastOk > 5 * 60_000) await env.KV.put('lastOk', String(now));
  return failed ? 'push failed' : fresh.length ? `pushed ${Math.min(fresh.length, 5)}` : 'nothing new';
}

// Website sign-in: the session's cookies, as the app sends them.
function unreadWeb(dev) {
  return fetch('https://www.reddit.com/message/unread.json?limit=25&raw_json=1', {
    headers: { cookie: dev.cookie, 'User-Agent': dev.userAgent },
  });
}

function unread(dev, token) {
  return fetch('https://oauth.reddit.com/message/unread?limit=25&raw_json=1', {
    headers: { Authorization: `Bearer ${token}`, 'User-Agent': dev.userAgent },
  });
}

// Reddit's access tokens last an hour: kept in KV, refreshed about hourly.
async function accessToken(env, dev, now) {
  const cached = JSON.parse((await env.KV.get('token')) ?? 'null');
  if (cached && cached.exp > now + 60_000) return cached.value;
  const res = await fetch('https://www.reddit.com/api/v1/access_token', {
    method: 'POST',
    headers: {
      Authorization: `Basic ${btoa(`${dev.clientId}:`)}`,
      'Content-Type': 'application/x-www-form-urlencoded',
      'User-Agent': dev.userAgent,
    },
    body: new URLSearchParams({ grant_type: 'refresh_token', refresh_token: dev.refreshToken }),
  });
  if (!res.ok) return null;
  const data = await res.json();
  if (!data.access_token) return null;
  await env.KV.put('token', JSON.stringify({ value: data.access_token, exp: now + (data.expires_in ?? 3600) * 1000 }));
  return data.access_token;
}

// The app's notification for one inbox item (InboxModule.parseUnread). With the
// `account` it's for, it has the app's Mark as read and Reply buttons (its "inbox"
// category), which act on `d.name` as that account.
export function notification(d, account) {
  const author = d.author || 'Reddit';
  const subject = d.subject || '';
  const wasComment = d.was_comment === true;
  const raw = (d.body || '').replace(/\n/g, ' ').trim();
  const title = wasComment && subject.toLowerCase() === 'username mention' ? `u/${author} mentioned you`
    : wasComment ? `u/${author} replied`
    : subject || `Message from u/${author}`;
  const body = raw.length > 140 ? `${raw.slice(0, 140)}…` : raw || 'Open Ilay to read';
  const alert = { title, body };
  if (wasComment && d.link_title) alert.subtitle = d.link_title;
  let info = { 'ilay.inbox.target': 'app' };
  if (wasComment && d.name.startsWith('t1_') && d.subreddit && d.link_id?.startsWith('t3_')) {
    info = {
      'ilay.inbox.target': 'post', 'ilay.inbox.subreddit': d.subreddit,
      'ilay.inbox.postId': d.link_id.slice(3), 'ilay.inbox.commentId': d.name.slice(3),
    };
  } else if (!wasComment && d.name.startsWith('t4_')) {
    info = { 'ilay.inbox.target': 'message', 'ilay.inbox.message': d.first_message_name || d.name };
  }
  if (!account) return { aps: { alert, sound: 'default' }, ...info };
  return {
    aps: { alert, sound: 'default', category: 'inbox' }, ...info,
    'ilay.inbox.action.fullname': d.name, 'ilay.inbox.action.account': account,
  };
}

// One inbox item's push.
function push(env, dev, d, now) {
  // The app's own notification for the same item has this id: no double.
  return send(env, dev, `inbox_${d.name}`, notification(d, dev.account), now);
}

// One push; 'gone' when Apple says the app is no longer there.
async function send(env, dev, collapseId, payload, now) {
  const jwtFor = await providerToken(env, now);
  const send = (sandbox) => fetch(`https://${sandbox ? 'api.sandbox.push.apple.com' : 'api.push.apple.com'}/3/device/${dev.deviceToken}`, {
    method: 'POST',
    headers: {
      authorization: `bearer ${jwtFor}`,
      'apns-topic': env.BUNDLE_ID,
      'apns-push-type': 'alert',
      'apns-priority': '10',
      'apns-collapse-id': collapseId,
    },
    body: JSON.stringify(payload),
  });
  // A development build's token works only on the sandbox server: found once, then kept.
  let res = await send(dev.sandbox === true);
  // Also when the key itself is for the sandbox only (Apple's keys can be limited to one server).
  if (!res.ok && dev.sandbox === undefined && ['BadDeviceToken', 'BadEnvironmentKeyInToken'].includes(await reason(res))) {
    res = await send(true);
    if (res.ok) {
      dev.sandbox = true;
      await env.KV.put('device', JSON.stringify(dev));
    }
  } else if (res.ok && dev.sandbox === undefined) {
    dev.sandbox = false;
    await env.KV.put('device', JSON.stringify(dev));
  }
  if (res.ok) return 'ok';
  if (res.status === 410) return 'gone';
  return `apns ${res.status} ${(await reason(res)) ?? ''}`.trim();
}

// MARK: Reddit's own notifications (website sign-in)

// The kind a notification is, for the app's switches; null for what the inbox
// already brings (replies, mentions, messages).
export function kindOf(type) {
  const t = (type || '').toUpperCase();
  if (/REPLY|MENTION|MESSAGE|CHAT/.test(t)) return null;
  if (t.startsWith('MODERATED_') || t.startsWith('MOD_')) return 'mod';
  if (/AWARD|GILD/.test(t)) return 'awards';
  if (/UPVOTE/.test(t)) return 'upvotes';
  if (/TRENDING|VIRAL|POPULAR|HOT_/.test(t)) return 'trending';
  return 'other';
}

function decode(s) {
  return s.replace(/<[^>]*>/g, '').replace(/&#x([0-9a-f]+);/gi, (_, h) => String.fromCodePoint(parseInt(h, 16)))
    .replace(/&#(\d+);/g, (_, d) => String.fromCodePoint(Number(d))).replace(/&quot;/g, '"').replace(/&apos;|&#39;/g, "'")
    .replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&nbsp;/g, ' ').replace(/&amp;/g, '&').replace(/\s+/g, ' ').trim();
}

// The list Reddit's page loads (notifications-inbox-content): one entry per
// <notification-item>, as Ilay's Reddit notifications tab reads it.
export function parseNotifications(html) {
  return html.split('<notification-item').slice(1).map((c) => {
    const id = /notification-id="([^"]+)"/.exec(c)?.[1];
    const type = /message-type="([^"]+)"/.exec(c)?.[1] ?? '';
    const title = decode(/data-testid="title"[^>]*>\s*<span[^>]*>\s*<span[^>]*>([\s\S]*?)<\/span>/.exec(c)?.[1] ?? '');
    const body = decode(/data-testid="body"[^>]*>\s*<span[^>]*>([\s\S]*?)<\/span>/.exec(c)?.[1] ?? '');
    const href = /<a\b[^>]*\bhref="([^"]+)"/.exec(c)?.[1] ?? /inaccessibleHref="([^"]+)"/.exec(c)?.[1];
    const link = href ? new URL(decode(href), 'https://www.reddit.com').toString() : null;
    return id && title ? { id, type, title, body, link } : null;
  }).filter(Boolean);
}

const LIST = 'https://www.reddit.com/svc/shreddit/notifications-inbox-content/20/route';

async function redditList(dev) {
  const get = (url) => fetch(url, { headers: { cookie: dev.cookie, 'User-Agent': dev.userAgent } });
  let res = await get(LIST);
  let html = res.ok ? await res.text() : '';
  if (!html.includes('<notification-item') && !html.includes('notifications-inbox')) {
    // The list's address moved: the page names it.
    const page = await get('https://www.reddit.com/notifications');
    if (!page.ok) return { error: `notifications ${page.status}` };
    const src = /<faceplate-partial[^>]*src="([^"]*notifications-inbox-content[^"]*)"/.exec(await page.text())?.[1];
    if (!src) return { error: 'no list on the notifications page (signed out?)' };
    res = await get(new URL(src.replace(/&amp;/g, '&'), 'https://www.reddit.com').toString());
    if (!res.ok) return { error: `notifications list ${res.status}` };
    html = await res.text();
  }
  return { items: parseNotifications(html) };
}

async function redditNotifications(env, dev, now) {
  const { items, error } = await redditList(dev);
  if (error) return error;
  const stored = await env.KV.get('rseen');
  const seen = new Set(JSON.parse(stored ?? '[]'));
  const wanted = new Set(dev.reddit);
  // The first look only primes; then the newest few new ones, oldest first.
  const fresh = stored == null ? [] : items.filter((n) => !seen.has(n.id) && wanted.has(kindOf(n.type))).reverse().slice(-5);
  let failed = false;
  for (const n of fresh) {
    const status = await send(env, dev, `rn_${n.id}`, redditPayload(n), now);
    if (status === 'gone') return 'device gone';
    if (status !== 'ok') failed = true;
  }
  const ids = items.map((n) => n.id);
  const keep = failed ? ids.filter((id) => seen.has(id)) : ids;
  const same = stored != null && keep.length === seen.size && keep.every((id) => seen.has(id));
  if (!same) await env.KV.put('rseen', JSON.stringify(keep));
  return failed ? 'push failed' : fresh.length ? `pushed ${fresh.length}` : 'nothing new';
}

export function redditPayload(n) {
  const alert = n.body ? { title: n.title, body: n.body } : { title: 'Reddit', body: n.title };
  return { aps: { alert, sound: 'default', 'thread-id': 'reddit' }, 'ilay.inbox.target': 'link', ...(n.link ? { 'ilay.inbox.link': n.link } : {}) };
}

async function reason(res) {
  try { return (await res.clone().json()).reason; } catch { return null; }
}

// Apple's provider token: an ES256 JWT, reused for 50 minutes (Apple refuses new
// ones more often than every 20).
async function providerToken(env, now) {
  const cached = JSON.parse((await env.KV.get('jwt')) ?? 'null');
  if (cached && now - cached.iat * 1000 < 50 * 60_000) return cached.value;
  const iat = Math.floor(now / 1000);
  const b64url = (bytes) => btoa(String.fromCharCode(...new Uint8Array(bytes))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  const enc = (obj) => b64url(new TextEncoder().encode(JSON.stringify(obj)));
  const input = `${enc({ alg: 'ES256', kid: env.APNS_KEY_ID })}.${enc({ iss: env.APNS_TEAM_ID, iat })}`;
  const der = Uint8Array.from(atob(env.APNS_KEY.replace(/-----[^-]+-----/g, '').replace(/\s+/g, '')), (c) => c.charCodeAt(0));
  const key = await crypto.subtle.importKey('pkcs8', der, { name: 'ECDSA', namedCurve: 'P-256' }, false, ['sign']);
  const sig = await crypto.subtle.sign({ name: 'ECDSA', hash: 'SHA-256' }, key, new TextEncoder().encode(input));
  const value = `${input}.${b64url(sig)}`;
  await env.KV.put('jwt', JSON.stringify({ value, iat }));
  return value;
}
