const CHANNEL = "https://t.me/PrinceAnasApp_Official";
const CHANNEL_ID = "@PrinceAnasApp_Official";
const GITHUB_RELEASE = "https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest";
const RELEASES_PAGE = "https://github.com/anasgdxj/Prince-Anas-Keyboard/releases";
const BRAND = "PRINCE ANAS";
const encoder = new TextEncoder();

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    try {
      if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: corsHeaders() });
      if (url.pathname === "/health") return json({ ok: true, service: "prince-anas-platform" });
      if (url.pathname === "/telegram/webhook" && request.method === "POST") return telegramWebhook(request, env);
      if (url.pathname === "/api/auth/login" && request.method === "POST") return login(request, env);
      if (url.pathname === "/api/auth/logout" && request.method === "POST") return logout(env);
      if (url.pathname.startsWith("/api/admin/")) {
        if (!(await isAdmin(request, env))) return json({ error: "غير مصرح" }, 401);
        return adminApi(request, env, url);
      }
      if (url.pathname === "/api/public/releases") return publicReleases(env);
      if (url.pathname === "/studio" || url.pathname.startsWith("/studio/")) return html(dashboardPage());
      if (url.pathname === "/robots.txt") return new Response("User-agent: *\nAllow: /\nDisallow: /studio\n", { headers: { "content-type": "text/plain; charset=utf-8" } });
      return html(publicPage());
    } catch (error) {
      console.error("request_failed", error);
      return json({ error: "حدث خطأ داخلي. حاول مرة أخرى." }, 500);
    }
  },

  async scheduled(event, env, ctx) {
    ctx.waitUntil(runAutomation(env));
  }
};

function corsHeaders() {
  return { "access-control-allow-origin": "same-origin", "access-control-allow-methods": "GET,POST,DELETE,OPTIONS", "access-control-allow-headers": "Content-Type" };
}
function json(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", "x-content-type-options": "nosniff" } });
}
function html(body) {
  return new Response(body, { headers: { "content-type": "text/html; charset=utf-8", "x-content-type-options": "nosniff", "referrer-policy": "strict-origin-when-cross-origin", "x-frame-options": "DENY", "permissions-policy": "camera=(), microphone=(), geolocation=()", "cache-control": "no-store" } });
}
async function bodyJson(request) {
  const length = Number(request.headers.get("content-length") || 0);
  if (length > 30000) throw new Error("payload_too_large");
  return await request.json();
}
function safeText(value, max = 5000) {
  return String(value ?? "").trim().slice(0, max);
}
function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);
}
function timingSafeEqual(a, b) {
  const aa = encoder.encode(String(a));
  const bb = encoder.encode(String(b));
  let diff = aa.length ^ bb.length;
  const length = Math.max(aa.length, bb.length);
  for (let i = 0; i < length; i++) diff |= (aa[i % (aa.length || 1)] || 0) ^ (bb[i % (bb.length || 1)] || 0);
  return diff === 0;
}
async function hmac(secret, value) {
  const key = await crypto.subtle.importKey("raw", encoder.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, encoder.encode(value)));
  return Array.from(sig, x => x.toString(16).padStart(2, "0")).join("");
}
async function sessionToken(env) {
  const stamp = String(Date.now());
  const signature = await hmac(env.SESSION_SECRET, stamp);
  return stamp + "." + signature;
}
async function isAdmin(request, env) {
  if (!env.ADMIN_PASSWORD || !env.SESSION_SECRET) return false;
  const cookie = request.headers.get("cookie") || "";
  const match = cookie.match(/(?:^|;\s*)pa_session=([^;]+)/);
  if (!match) return false;
  const [stamp, signature] = decodeURIComponent(match[1]).split(".");
  if (!/^\d{13}$/.test(stamp || "") || Date.now() - Number(stamp) > 7 * 86400000 || Number(stamp) > Date.now() + 60000) return false;
  return timingSafeEqual(signature || "", await hmac(env.SESSION_SECRET, stamp));
}
async function login(request, env) {
  if (!env.ADMIN_PASSWORD || !env.SESSION_SECRET) return json({ error: "إعدادات الدخول غير مكتملة على الخادم." }, 503);
  const data = await bodyJson(request);
  const password = String(data.password || "");
  if (!timingSafeEqual(password, env.ADMIN_PASSWORD)) return json({ error: "كلمة المرور غير صحيحة." }, 401);
  const token = await sessionToken(env);
  return new Response(JSON.stringify({ ok: true }), {
    headers: {
      "content-type": "application/json; charset=utf-8",
      "set-cookie": "pa_session=" + encodeURIComponent(token) + "; HttpOnly; Secure; SameSite=Strict; Path=/; Max-Age=604800",
      "cache-control": "no-store"
    }
  });
}
function logout() {
  return new Response(JSON.stringify({ ok: true }), { headers: { "content-type": "application/json", "set-cookie": "pa_session=; HttpOnly; Secure; SameSite=Strict; Path=/; Max-Age=0" } });
}
async function telegram(env, method, payload) {
  if (!env.TELEGRAM_BOT_TOKEN) throw new Error("telegram_not_configured");
  const response = await fetch("https://api.telegram.org/bot" + env.TELEGRAM_BOT_TOKEN + "/" + method, {
    method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(payload)
  });
  const data = await response.json();
  if (!response.ok || !data.ok) throw new Error("telegram_api_" + (data.error_code || response.status) + ": " + (data.description || "unknown"));
  return data.result;
}
async function sendChannelMessage(env, text) {
  return await telegram(env, "sendMessage", {
    chat_id: env.TELEGRAM_CHANNEL_ID || CHANNEL_ID,
    text, parse_mode: "HTML", disable_web_page_preview: true
  });
}
async function log(env, action, detail = "") {
  await env.DB.prepare("INSERT INTO activity(action, detail, created_at) VALUES(?,?,?)")
    .bind(action, safeText(detail, 1000), new Date().toISOString()).run();
}
async function adminApi(request, env, url) {
  const path = url.pathname;
  if (path === "/api/admin/overview" && request.method === "GET") {
    const [posts, releases, activity] = await Promise.all([
      env.DB.prepare("SELECT status, COUNT(*) AS count FROM posts GROUP BY status").all(),
      env.DB.prepare("SELECT COUNT(*) AS count FROM releases").first(),
      env.DB.prepare("SELECT action, detail, created_at FROM activity ORDER BY id DESC LIMIT 8").all()
    ]);
    return json({ posts: posts.results, releases: releases?.count || 0, activity: activity.results, channel: CHANNEL });
  }
  if (path === "/api/admin/posts" && request.method === "GET") {
    const result = await env.DB.prepare("SELECT * FROM posts ORDER BY CASE status WHEN 'scheduled' THEN 0 WHEN 'draft' THEN 1 ELSE 2 END, COALESCE(scheduled_at, created_at) ASC LIMIT 100").all();
    return json({ posts: result.results });
  }
  if (path === "/api/admin/posts" && request.method === "POST") {
    const data = await bodyJson(request);
    const title = safeText(data.title, 140);
    const body = safeText(data.body, 3500);
    const kind = ["announcement", "shortcut", "release", "notice"].includes(data.kind) ? data.kind : "announcement";
    const scheduledAt = data.scheduledAt ? new Date(data.scheduledAt).toISOString() : null;
    if (!title || !body) return json({ error: "العنوان والنص مطلوبان." }, 400);
    const id = crypto.randomUUID();
    const status = scheduledAt ? "scheduled" : "draft";
    await env.DB.prepare("INSERT INTO posts(id,title,body,kind,status,scheduled_at,created_at) VALUES(?,?,?,?,?,?,?)")
      .bind(id, title, body, kind, status, scheduledAt, new Date().toISOString()).run();
    await log(env, "post_created", title);
    return json({ ok: true, id, status }, 201);
  }
  const publishMatch = path.match(/^\/api\/admin\/posts\/([\w-]+)\/publish$/);
  if (publishMatch && request.method === "POST") {
    const post = await env.DB.prepare("SELECT * FROM posts WHERE id=?").bind(publishMatch[1]).first();
    if (!post) return json({ error: "المنشور غير موجود." }, 404);
    try {
      const result = await publishPost(env, post);
      return json({ ok: true, messageId: result.message_id });
    } catch (error) {
      await env.DB.prepare("UPDATE posts SET status='failed', last_error=?, attempts=attempts+1 WHERE id=?")
        .bind(String(error.message).slice(0, 500), post.id).run();
      return json({ error: "فشل النشر إلى تيليجرام. تحقق من صلاحيات البوت وإعداداته." }, 502);
    }
  }
  const deleteMatch = path.match(/^\/api\/admin\/posts\/([\w-]+)$/);
  if (deleteMatch && request.method === "DELETE") {
    await env.DB.prepare("DELETE FROM posts WHERE id=? AND status!='published'").bind(deleteMatch[1]).run();
    await log(env, "post_deleted", deleteMatch[1]);
    return json({ ok: true });
  }
  if (path === "/api/admin/bot/connect" && request.method === "POST") {
    if (!env.TELEGRAM_WEBHOOK_SECRET) return json({ error: "أضف TELEGRAM_WEBHOOK_SECRET أولاً." }, 503);
    const webhookUrl = new URL("/telegram/webhook", url.origin).toString();
    try {
      const result = await telegram(env, "setWebhook", { url: webhookUrl, secret_token: env.TELEGRAM_WEBHOOK_SECRET, allowed_updates: ["message"], drop_pending_updates: false });
      await log(env, "telegram_webhook_connected", webhookUrl);
      return json({ ok: true, webhook: webhookUrl, configured: result });
    } catch (error) { return json({ error: "تعذّر ربط Webhook. تحقق من رمز البوت." }, 502); }
  }
  if (path === "/api/admin/bot/test" && request.method === "POST") {
    try {
      const me = await telegram(env, "getMe", {});
      return json({ ok: true, bot: me.username || me.first_name });
    } catch (error) { return json({ error: "تعذر الاتصال بالبوت. راجع الرمز وصلاحياته." }, 502); }
  }
  if (path === "/api/admin/bot/channel-test" && request.method === "POST") {
    try {
      const chatId = env.TELEGRAM_CHANNEL_ID || CHANNEL_ID;
      const [me, chat] = await Promise.all([telegram(env, "getMe", {}), telegram(env, "getChat", { chat_id: chatId })]);
      const member = await telegram(env, "getChatMember", { chat_id: chatId, user_id: me.id });
      const isAdmin = member.status === "administrator" || member.status === "creator";
      const canPost = member.status === "creator" || (isAdmin && member.can_post_messages !== false);
      await log(env, "telegram_channel_test", chat.username ? "@" + chat.username : chat.title || chatId);
      return json({ ok: true, channel: { id: String(chat.id), title: chat.title || chat.username || chatId, username: chat.username || null }, bot: { username: me.username || me.first_name, status: member.status, isAdmin, canPost }, readyToPublish: canPost });
    } catch (error) {
      console.error("telegram_channel_test_failed", error);
      return json({ ok: false, error: "تعذر التحقق من القناة. تأكد من إضافة البوت إليها ومنحه صلاحية النشر.", detail: String(error.message || "").slice(0, 220) }, 502);
    }
  }
  if (path === "/api/admin/system/status" && request.method === "GET") {
    const [lastAutomation, dbCheck] = await Promise.all([
      env.DB.prepare("SELECT created_at FROM activity WHERE action='automation_completed' ORDER BY id DESC LIMIT 1").first(),
      env.DB.prepare("SELECT COUNT(*) AS count FROM posts").first()
    ]);
    const status = { database: { ok: true, posts: dbCheck?.count || 0 }, automation: { lastRun: lastAutomation?.created_at || null, scheduled: true }, telegram: { configured: Boolean(env.TELEGRAM_BOT_TOKEN), connected: false, webhook: null } };
    try {
      const [me, hook] = await Promise.all([telegram(env, "getMe", {}), telegram(env, "getWebhookInfo", {})]);
      status.telegram.connected = true;
      status.telegram.bot = me.username || me.first_name;
      status.telegram.webhook = { configured: Boolean(hook.url), pendingUpdates: hook.pending_update_count || 0, lastError: hook.last_error_message || null };
    } catch (error) { status.telegram.error = "تعذر الاتصال بواجهة Telegram."; }
    return json(status);
  }
  if (path === "/api/admin/automation/run" && request.method === "POST") {
    try {
      await runAutomation(env, "manual");
      return json({ ok: true, message: "اكتملت دورة الأتمتة." });
    } catch (error) {
      await log(env, "automation_failed", String(error.message || error).slice(0, 300));
      return json({ error: "تعذر إكمال دورة الأتمتة. راجع سجل العمليات." }, 502);
    }
  }
  if (path === "/api/admin/releases" && request.method === "GET") {
    const result = await env.DB.prepare("SELECT * FROM releases ORDER BY published_at DESC LIMIT 20").all();
    return json({ releases: result.results });
  }
  return json({ error: "المسار غير موجود." }, 404);
}
async function publishPost(env, post) {
  const text = "<b>" + escapeHtml(post.title) + "</b>\n\n" + escapeHtml(post.body) +
    "\n\n<a href=\"" + CHANNEL + "\">قناة Prince Anas الرسمية</a>";
  const result = await sendChannelMessage(env, text);
  await env.DB.prepare("UPDATE posts SET status='published', published_at=?, telegram_message_id=?, last_error=NULL WHERE id=?")
    .bind(new Date().toISOString(), String(result.message_id), post.id).run();
  await log(env, "telegram_post_published", post.title);
  return result;
}
async function telegramWebhook(request, env) {
  if (!env.TELEGRAM_WEBHOOK_SECRET || !timingSafeEqual(request.headers.get("X-Telegram-Bot-Api-Secret-Token") || "", env.TELEGRAM_WEBHOOK_SECRET)) return json({ error: "unauthorized" }, 401);
  const update = await bodyJson(request);
  const message = update.message;
  if (!message?.text || !message.chat?.id) return json({ ok: true });
  const command = message.text.trim().split(/\s+/)[0].split("@")[0];
  if (command === "/start" || command === "/help") {
    await telegram(env, "sendMessage", { chat_id: message.chat.id, text: "مرحباً بك في بوت Prince Anas. تابع قناة التحديثات والاختصارات: " + CHANNEL, disable_web_page_preview: true });
  } else if (command === "/latest") {
    const release = await latestRelease();
    await telegram(env, "sendMessage", { chat_id: message.chat.id, text: release ? "آخر إصدار: " + release.tag_name + "\n" + release.html_url : "لا يوجد إصدار منشور حالياً." });
  }
  return json({ ok: true });
}
async function latestRelease() {
  const response = await fetch(GITHUB_RELEASE, { headers: { "accept": "application/vnd.github+json", "user-agent": "Prince-Anas-Platform" } });
  if (!response.ok) return null;
  return await response.json();
}
async function publicReleases(env) {
  const stored = await env.DB.prepare("SELECT tag,name,body,html_url,apk_url,published_at FROM releases ORDER BY published_at DESC LIMIT 10").all();
  return json({ releases: stored.results, channel: CHANNEL, download: RELEASES_PAGE });
}
async function runAutomation(env, trigger = "scheduled") {
  const now = new Date().toISOString();
  const due = await env.DB.prepare("SELECT * FROM posts WHERE status IN ('scheduled','failed') AND scheduled_at IS NOT NULL AND scheduled_at<=? AND attempts<4 ORDER BY scheduled_at ASC LIMIT 20").bind(now).all();
  for (const post of due.results) {
    try { await publishPost(env, post); }
    catch (error) {
      await env.DB.prepare("UPDATE posts SET status='failed',last_error=?,attempts=attempts+1 WHERE id=?")
        .bind(String(error.message).slice(0, 500), post.id).run();
    }
  }
  await announceNewRelease(env);
  await log(env, "automation_completed", trigger);
}
async function announceNewRelease(env) {
  const release = await latestRelease();
  if (!release || !release.tag_name) return;
  const exists = await env.DB.prepare("SELECT tag FROM releases WHERE tag=?").bind(release.tag_name).first();
  if (exists) return;
  const apk = (release.assets || []).find(asset => String(asset.name).toLowerCase().endsWith(".apk"));
  const body = String(release.body || "").slice(0, 3000);
  const text = "<b>تحديث جديد | Prince Anas Keyboard</b>\n" +
    "<b>الإصدار: " + escapeHtml(release.tag_name) + "</b>\n\n" +
    escapeHtml(body || "يتضمن هذا الإصدار تحسينات وإصلاحات جديدة.") +
    (apk ? "\n\n<a href=\"" + escapeHtml(apk.browser_download_url) + "\">تنزيل ملف APK</a>" : "\n\n<a href=\"" + escapeHtml(release.html_url) + "\">تفاصيل الإصدار</a>") +
    "\n\n<a href=\"" + CHANNEL + "\">قناة Prince Anas الرسمية</a>";
  const sent = await sendChannelMessage(env, text);
  await env.DB.prepare("INSERT INTO releases(tag,name,body,html_url,apk_url,published_at,telegram_message_id,announced_at) VALUES(?,?,?,?,?,?,?,?)")
    .bind(release.tag_name, String(release.name || release.tag_name), body, release.html_url, apk?.browser_download_url || null,
      release.published_at || new Date().toISOString(), String(sent.message_id), new Date().toISOString()).run();
  await log(env, "release_announced", release.tag_name);
}

const baseCss = `
@import url('https://fonts.googleapis.com/css2?family=IBM+Plex+Sans+Arabic:wght@400;500;600;700&family=Manrope:wght@400;500;600;700;800&display=swap');
:root{color-scheme:dark;--bg:#0b0d11;--panel:#12161d;--panel2:#191f29;--line:rgba(255,255,255,.09);--gold:#f2b544;--muted:#9aa3af;--white:#f4f2ed;--green:#9ad6b2}
*{box-sizing:border-box}html{scroll-behavior:smooth}body{margin:0;background:var(--bg);color:var(--white);font-family:'IBM Plex Sans Arabic',sans-serif}a{color:inherit;text-decoration:none}button,input,textarea,select{font:inherit}button{cursor:pointer}.shell{max-width:1240px;margin:auto;padding:0 34px}.nav{height:82px;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid var(--line)}.wordmark{font:800 14px Manrope,sans-serif;letter-spacing:.18em;display:flex;align-items:center;gap:12px}.sigil{width:30px;height:30px;border:1px solid var(--gold);border-radius:50%;display:grid;place-items:center;color:var(--gold);font:700 13px Manrope}.navlinks{display:flex;gap:28px;color:#c4c8ce;font-size:13px}.navlinks a:hover{color:var(--gold)}.eyebrow{color:var(--gold);font:700 11px Manrope,sans-serif;letter-spacing:.2em;text-transform:uppercase}.hero{padding:100px 0 88px;display:grid;grid-template-columns:1.1fr .9fr;gap:60px;align-items:center}.hero h1{font-size:clamp(42px,6vw,76px);line-height:1.18;letter-spacing:-.04em;margin:20px 0 22px;max-width:750px}.hero h1 span{color:var(--gold)}.lead{font-size:17px;line-height:2;color:#aab1bb;max-width:600px}.actions{display:flex;gap:12px;flex-wrap:wrap;margin-top:34px}.btn{border:1px solid var(--line);padding:14px 21px;border-radius:3px;display:inline-flex;align-items:center;gap:12px;font-size:13px;transition:.25s}.btn.primary{background:var(--gold);color:#16130c;border-color:var(--gold);font-weight:700}.btn:hover{transform:translateY(-3px);border-color:var(--gold)}.visual{min-height:420px;position:relative;border:1px solid var(--line);background:radial-gradient(ellipse at 50% 45%,rgba(242,181,68,.16),transparent 54%),linear-gradient(145deg,#171d26,#0e1117);display:grid;place-items:center;overflow:hidden}.visual:before,.visual:after{content:'';position:absolute;border:1px solid rgba(242,181,68,.22);border-radius:50%;width:270px;height:270px}.visual:after{width:360px;height:360px;border-color:rgba(255,255,255,.07)}.monogram{position:relative;z-index:1;font:800 100px Manrope,sans-serif;letter-spacing:-.12em;color:var(--gold);text-shadow:0 0 70px rgba(242,181,68,.24)}.visual-note{position:absolute;bottom:22px;left:24px;color:#818b98;font:10px Manrope;letter-spacing:.15em}.ticker{border-block:1px solid var(--line);padding:18px 0;color:#9ba3ae;font:11px Manrope;letter-spacing:.16em;display:flex;justify-content:space-between;gap:20px;flex-wrap:wrap}.section{padding:78px 0}.section-head{display:flex;justify-content:space-between;align-items:end;gap:20px;margin-bottom:30px}.section h2{font-size:32px;margin:10px 0 0;letter-spacing:-.03em}.muted{color:var(--muted)}.feature-grid{display:grid;grid-template-columns:1.2fr .8fr;gap:14px}.feature{border:1px solid var(--line);padding:30px;min-height:190px;background:linear-gradient(140deg,#151b24,#101319);position:relative;overflow:hidden}.feature.large{grid-row:span 2;min-height:394px;display:flex;flex-direction:column;justify-content:space-between}.feature .num{font:12px Manrope;color:var(--gold)}.feature h3{font-size:22px;margin:24px 0 8px}.feature p{color:var(--muted);line-height:1.9;max-width:470px}.release-list{border-top:1px solid var(--line)}.release{display:grid;grid-template-columns:130px 1fr auto;gap:20px;padding:22px 0;border-bottom:1px solid var(--line);align-items:center}.release time{font:11px Manrope;color:var(--muted)}.release strong{font-size:15px}.footer{border-top:1px solid var(--line);padding:34px 0;color:#7e8793;font-size:12px;display:flex;justify-content:space-between;gap:20px}.studio-body{min-height:100vh;background:radial-gradient(ellipse at 15% 0%,rgba(242,181,68,.08),transparent 30%),var(--bg)}.studio-body{background:radial-gradient(ellipse at 12% 0%,rgba(242,181,68,.10),transparent 34%),#090b0f}.studio{max-width:1500px;padding:28px 34px}.studio-top{padding:18px 22px;border:1px solid rgba(255,255,255,.09);background:rgba(17,21,28,.88);border-radius:16px;backdrop-filter:blur(18px);margin-bottom:26px}.studio-layout{grid-template-columns:235px minmax(0,1fr);gap:24px}.side{border:1px solid rgba(255,255,255,.08);background:rgba(17,21,28,.72);border-radius:14px;padding:12px;position:sticky;top:18px}.side button{border:0;border-radius:9px;margin:4px 0;padding:14px 13px;font-size:13px;transition:background .18s,color .18s}.side button.active{background:rgba(242,181,68,.12);color:var(--gold);border-right:2px solid var(--gold)}.work{min-width:0}.dashboard-heading{display:flex;align-items:flex-end;justify-content:space-between;gap:18px;margin:4px 0 24px}.dashboard-heading h1{font-size:clamp(28px,4vw,42px);letter-spacing:-.04em;margin:9px 0}.dashboard-heading p{color:var(--muted);margin:0;font-size:13px}.metric-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px;margin-bottom:18px}.metric-card{padding:20px;border:1px solid var(--line);background:linear-gradient(145deg,#171d26,#10141a);border-radius:13px;min-width:0}.metric-card span,.metric-card small{display:block;color:var(--muted);font-size:12px}.metric-card strong{display:block;font:700 34px Manrope;margin:13px 0 7px;color:var(--white)}.panel{border-radius:14px;padding:23px;background:rgba(17,21,28,.92);margin-bottom:16px}.panel-heading{display:flex;justify-content:space-between;align-items:center;gap:12px;margin-bottom:18px}.panel-heading h2{margin:5px 0 0;font-size:19px}.ops-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:10px}.ops-card{padding:15px;border:1px solid var(--line);background:#0d1117;border-radius:10px;min-width:0}.ops-card span{display:block;color:var(--muted);font-size:11px}.ops-card strong{display:block;margin-top:10px;font-size:14px}.ok{color:#9ad6b2}.bad{color:#ff9d91}.quick-tools{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:10px}.tool-card{border:1px solid var(--line);background:#0d1117;color:var(--white);border-radius:11px;padding:17px;text-align:right;display:flex;flex-direction:column;gap:8px;min-width:0;transition:.2s}.tool-card:hover{border-color:var(--gold);transform:translateY(-2px);background:#151b24}.tool-icon{font-size:22px;color:var(--gold)}.tool-card strong{font-size:13px}.tool-card small{font-size:11px;color:var(--muted);line-height:1.6}.activity-list{display:grid}.activity-row{display:grid;grid-template-columns:12px minmax(0,1fr) auto;gap:12px;align-items:center;padding:13px 0;border-bottom:1px solid var(--line)}.activity-row:last-child{border-bottom:0}.activity-dot{width:7px;height:7px;border-radius:50%;background:var(--gold)}.activity-row strong,.activity-row small{display:block}.activity-row strong{font-size:12px}.activity-row small,.activity-row time{font-size:10px;color:var(--muted);margin-top:4px;overflow-wrap:anywhere}.activity-row time{text-align:left}.result-box{white-space:normal}.studio h1,.studio h2,.studio p,.studio label,.studio small,.studio td,.studio th{line-height:1.7;overflow-wrap:anywhere;word-break:normal}@media(max-width:1050px){.metric-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.quick-tools{grid-template-columns:repeat(2,minmax(0,1fr))}.ops-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:800px){.studio{padding:14px}.studio-layout{grid-template-columns:1fr;gap:14px}.side{position:static;display:flex;overflow-x:auto;gap:6px;padding:8px}.side button{white-space:nowrap;min-width:max-content;width:auto;border:1px solid var(--line);text-align:center;margin:0}.side button.active{border:1px solid var(--gold)}.dashboard-heading{align-items:flex-start;flex-direction:column}.metric-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.quick-tools{grid-template-columns:repeat(2,minmax(0,1fr))}.ops-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.panel{padding:16px}.activity-row{grid-template-columns:10px minmax(0,1fr)}.activity-row time{grid-column:2;text-align:right}}@media(max-width:420px){.metric-card{padding:14px}.metric-card strong{font-size:28px}.quick-tools{grid-template-columns:1fr 1fr}.ops-grid{grid-template-columns:1fr 1fr}}.studio{max-width:1320px;margin:auto;padding:34px}.studio-top{display:flex;justify-content:space-between;align-items:center;margin-bottom:34px}.studio-layout{display:grid;grid-template-columns:220px 1fr;gap:30px}.side{border-right:1px solid var(--line);padding-right:18px}.side button{display:block;width:100%;text-align:right;background:none;border:0;color:#9ba4af;padding:13px 12px;border-right:2px solid transparent}.side button.active,.side button:hover{color:var(--gold);border-right-color:var(--gold)}.work{min-width:0}.statline{display:grid;grid-template-columns:repeat(3,1fr);gap:12px;margin-bottom:25px}.stat{padding:20px;border:1px solid var(--line);background:#11151c}.stat small{color:var(--muted)}.stat strong{display:block;font:700 28px Manrope;margin-top:12px}.panel{border:1px solid var(--line);background:#11151c;padding:24px;margin-bottom:18px}.panel h2{font-size:18px;margin:0 0 20px}.field{display:grid;gap:8px;margin:14px 0}.field label{font-size:12px;color:#aab2bd}.field input,.field textarea,.field select{width:100%;background:#0b0e13;border:1px solid #2a313d;color:var(--white);padding:13px;outline:none;border-radius:2px}.field input:focus,.field textarea:focus{border-color:var(--gold)}.field textarea{min-height:150px;resize:vertical;line-height:1.9}.formrow{display:grid;grid-template-columns:1fr 1fr;gap:14px}.table{width:100%;border-collapse:collapse;font-size:12px}.table th,.table td{text-align:right;padding:13px 10px;border-bottom:1px solid var(--line);vertical-align:top}.table th{color:var(--muted);font-weight:500}.pill{display:inline-block;padding:4px 8px;border:1px solid var(--line);color:#b6c0cb;font-size:10px}.pill.published{color:var(--green);border-color:rgba(154,214,178,.3)}.pill.failed{color:#ff9d91;border-color:rgba(255,157,145,.3)}.mini{border:1px solid var(--line);background:#191f29;color:#e9e5dc;padding:8px 11px;font-size:11px}.mini.gold{border-color:var(--gold);color:var(--gold)}.notice{color:var(--muted);font-size:12px;line-height:1.8}.login{max-width:420px;margin:12vh auto;padding:35px;border:1px solid var(--line);background:#11151c}.login h1{font-size:26px;margin:0 0 10px}.toast{position:fixed;bottom:24px;left:24px;padding:13px 18px;background:#1b242e;border:1px solid var(--gold);color:white;z-index:10;display:none}.empty{padding:30px;text-align:center;color:var(--muted);border:1px dashed var(--line)}.studio{width:100%;max-width:1440px}.studio-layout{grid-template-columns:230px minmax(0,1fr);align-items:start}.work{width:100%;min-width:0;overflow:hidden}.panel{min-width:0;overflow:hidden}.table-wrap{max-width:100%;overflow-x:auto}.table{min-width:640px}.stat{min-width:0;overflow-wrap:anywhere}.studio h1,.studio h2,.studio p,.studio label,.studio small,.studio td,.studio th{overflow-wrap:anywhere;word-break:normal}.side{position:sticky;top:18px}.side button{border-radius:8px;margin:3px 0;padding:13px 14px}.side button.active{background:rgba(242,181,68,.08)}.panel{border-radius:12px}.stat{border-radius:10px}.btn,.mini{border-radius:7px}.health-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.health-item{padding:16px;border:1px solid var(--line);background:#151a22;border-radius:10px;min-width:0}.health-item strong{display:block;margin-top:8px;overflow-wrap:anywhere}.status-good{color:#9ad6b2}.status-bad{color:#ff9d91}.tool-row{display:flex;gap:10px;flex-wrap:wrap;align-items:center}.result-box{padding:14px;margin-top:14px;background:#0b0e13;border:1px solid var(--line);border-radius:8px;line-height:1.9;overflow-wrap:anywhere}.studio-top{gap:16px;flex-wrap:wrap}.studio-top .wordmark{min-width:0}@media(max-width:800px){.studio-layout{grid-template-columns:1fr}.side{position:static;display:flex;overflow-x:auto;gap:6px;padding:0;border:0}.side button{white-space:nowrap;min-width:max-content;width:auto;border:1px solid var(--line);text-align:center}.side button.active{border-color:var(--gold)}.health-grid{grid-template-columns:1fr}.studio{padding:16px}.studio-top{margin-bottom:22px}.shell{padding:0 20px}.navlinks{gap:13px;font-size:11px}.hero{grid-template-columns:1fr;padding:65px 0;gap:30px}.visual{min-height:280px}.feature-grid{grid-template-columns:1fr}.feature.large{grid-row:auto;min-height:250px}.section{padding:55px 0}.release{grid-template-columns:1fr auto;gap:8px}.release time{grid-column:1/-1}.studio{padding:20px}.studio-layout{grid-template-columns:1fr}.side{display:flex;overflow:auto;border:0;padding:0;gap:6px}.side button{white-space:nowrap;text-align:center;border:1px solid var(--line);width:auto}.side button.active{border:1px solid var(--gold)}.statline{grid-template-columns:1fr 1fr}.formrow{grid-template-columns:1fr}.footer{flex-direction:column}}@media(max-width:480px){.navlinks a:nth-child(2){display:none}.hero h1{font-size:42px}.statline{grid-template-columns:1fr}.table{min-width:600px}.table-wrap{overflow:auto}}
`;
function publicPage() {
  return `<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="theme-color" content="#0b0d11"><meta name="description" content="كيبورد البرنس أنس — لوحة مفاتيح عربية بتجربة كتابة واختصارات متجددة."><title>Prince Anas — لوحة مفاتيح بطريقتك</title><style>${baseCss}</style></head><body><div class="shell"><header class="nav"><a class="wordmark" href="/"><span class="sigil">P</span><span>PRINCE ANAS</span></a><nav class="navlinks"><a href="#features">التجربة</a><a href="#releases">الإصدارات</a><a href="${CHANNEL}" target="_blank" rel="noreferrer">القناة الرسمية ↗</a></nav></header><main><section class="hero"><div><div class="eyebrow">A KEYBOARD WITH CHARACTER</div><h1>لوحة مفاتيح،<br><span>على إيقاعك.</span></h1><p class="lead">تجربة كتابة صُممت لتكون سريعة، مرنة، وقريبة من طريقتك. اختصارات عملية، تفاصيل قابلة للتخصيص، وتطوير مستمر من Prince Anas.</p><div class="actions"><a class="btn primary" href="${RELEASES_PAGE}" target="_blank" rel="noreferrer">اكتشف آخر إصدار <span>↗</span></a><a class="btn" href="${CHANNEL}" target="_blank" rel="noreferrer">تابع القناة الرسمية</a></div></div><div class="visual"><div class="monogram">PA</div><div class="visual-note">DESIGNED FOR YOUR FLOW · 2026</div></div></section><div class="ticker"><span>ARABIC FIRST</span><span>SHORTCUTS</span><span>PERSONALIZATION</span><span>CONTINUOUS RELEASES</span></div><section class="section" id="features"><div class="section-head"><div><div class="eyebrow">THE EXPERIENCE</div><h2>كل تفصيلة لها سبب.</h2></div><span class="muted">01 — 03</span></div><div class="feature-grid"><article class="feature large"><span class="num">01 / SHORTCUTS</span><div><h3>اختصارات تختصر الطريق.</h3><p>مساحة مخصصة للاختصارات والأوامر اليومية، مع محتوى جديد يصل عبر القناة الرسمية.</p></div></article><article class="feature"><span class="num">02 / CONTROL</span><h3>تجربة قابلة للتشكيل.</h3><p>خيارات وسمات تجعل لوحة المفاتيح أقرب لأسلوبك.</p></article><article class="feature"><span class="num">03 / EVOLUTION</span><h3>تحديثات موثوقة.</h3><p>سجل إصدارات واضح وروابط تنزيل رسمية، دون تحديثات خفية.</p></article></div></section><section class="section" id="releases"><div class="section-head"><div><div class="eyebrow">RELEASE LOG</div><h2>آخر ما وصل.</h2></div><a class="btn" href="${RELEASES_PAGE}" target="_blank" rel="noreferrer">كل الإصدارات ↗</a></div><div id="releases-list" class="release-list"><div class="empty">جارٍ تحميل سجل الإصدارات…</div></div></section></main><footer class="footer"><span>© 2026 PRINCE ANAS</span><span>صُنع بعناية. وتطوير مستمر.</span><a href="${CHANNEL}" target="_blank" rel="noreferrer">Telegram ↗</a></footer></div><script>fetch('/api/public/releases').then(r=>r.json()).then(d=>{const el=document.getElementById('releases-list');if(!d.releases||!d.releases.length){el.innerHTML='<div class="empty">سيظهر سجل الإصدارات هنا عند نشر أول تحديث عبر المنصة.</div>';return}el.innerHTML=d.releases.map(x=>'<article class="release"><time>'+new Date(x.published_at).toLocaleDateString('ar')</time><div><strong>'+esc(x.name)+'</strong><div class="muted">'+esc(x.tag)+'</div></div><a class="btn" href="'+esc(x.apk_url||x.html_url)+'" target="_blank" rel="noreferrer">التفاصيل ↗</a></article>').join('')}).catch(()=>{});function esc(s){return String(s||'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}</script></body></html>`;
}
function dashboardPage() {
  return `<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex,nofollow"><title>Studio — Prince Anas</title><style>${baseCss}</style></head><body class="studio-body"><div id="app"><section class="login"><div class="eyebrow">PRINCE ANAS / PRIVATE STUDIO</div><h1>مساحة التحكم.</h1><p class="notice">إدارة القناة، المنشورات، وجدول الإصدارات من مكان واحد.</p><form id="login-form"><div class="field"><label>كلمة مرور الإدارة</label><input id="password" type="password" autocomplete="current-password" required></div><button class="btn primary" style="width:100%;justify-content:center">دخول آمن</button><p id="login-error" class="notice"></p></form></section></div><div id="toast" class="toast"></div><script>
const app=document.getElementById('app');let current='overview';
async function api(path,opts={}){const r=await fetch(path,{...opts,headers:{'content-type':'application/json',...(opts.headers||{})}});const d=await r.json().catch(()=>({}));if(r.status===401){loginView();throw new Error('انتهت الجلسة')}if(!r.ok)throw new Error(d.error||'تعذّر إكمال العملية');return d}
function toast(t){const x=document.getElementById('toast');x.textContent=t;x.style.display='block';setTimeout(()=>x.style.display='none',3200)}
function loginView(){app.innerHTML='<section class="login"><div class="eyebrow">PRINCE ANAS / PRIVATE STUDIO</div><h1>مساحة التحكم.</h1><p class="notice">إدارة القناة، المنشورات، وجدول الإصدارات من مكان واحد.</p><form id="login-form"><div class="field"><label>كلمة مرور الإدارة</label><input id="password" type="password" autocomplete="current-password" required></div><button class="btn primary" style="width:100%;justify-content:center">دخول آمن</button><p id="login-error" class="notice"></p></form></section>';document.getElementById('login-form').onsubmit=async e=>{e.preventDefault();const p=document.getElementById('password').value;try{await api('/api/auth/login',{method:'POST',body:JSON.stringify({password:p})});await shell()}catch(err){document.getElementById('login-error').textContent=err.message}}}
async function shell(){app.innerHTML='<div class="studio"><header class="studio-top"><a class="wordmark" href="/"><span class="sigil">P</span><span>PRINCE ANAS <span class="muted">/ STUDIO</span></span></a><button class="mini" id="logout">تسجيل الخروج</button></header><div class="studio-layout"><aside class="side"><button data-tab="overview" class="active">مركز القيادة</button><button data-tab="posts">المنشورات</button><button data-tab="compose">إنشاء منشور</button><button data-tab="releases">الإصدارات</button><button data-tab="settings">القناة والبوت</button></aside><main class="work" id="work"><div class="empty">جارٍ التحميل…</div></main></div></div>';document.getElementById('logout').onclick=async()=>{await api('/api/auth/logout',{method:'POST'});loginView()};document.querySelectorAll('[data-tab]').forEach(b=>b.onclick=()=>{document.querySelectorAll('[data-tab]').forEach(x=>x.classList.remove('active'));b.classList.add('active');current=b.dataset.tab;render()});await render()}
async function render(){const w=document.getElementById('work');if(!w)return;try{if(current==='overview'){
const [d,health]=await Promise.all([api('/api/admin/overview'),api('/api/admin/system/status').catch(()=>({database:{ok:false},telegram:{connected:false},automation:{scheduled:false,lastRun:null}}))]);
const counts=Object.fromEntries(d.posts.map(x=>[x.status,x.count]));
const status=(label,value,ok)=>'<div class="ops-card"><span>'+label+'</span><strong class="'+(ok?'ok':'bad')+'">'+value+'</strong></div>';
w.innerHTML='<div class="dashboard-heading"><div><div class="eyebrow">PRINCE ANAS / COMMAND CENTER</div><h1>مركز القيادة</h1><p>إدارة النشر والتحديثات والبوت من مساحة واحدة.</p></div><button class="mini gold" id="overview-refresh">تحديث البيانات ↻</button></div><div class="metric-grid"><div class="metric-card"><span>مسودات المنشورات</span><strong>'+(counts.draft||0)+'</strong><small>بانتظار المراجعة</small></div><div class="metric-card"><span>منشورات مجدولة</span><strong>'+(counts.scheduled||0)+'</strong><small>في قائمة النشر</small></div><div class="metric-card"><span>إصدارات مرصودة</span><strong>'+d.releases+'</strong><small>من GitHub Releases</small></div><div class="metric-card"><span>عمليات مسجلة</span><strong>'+d.activity.length+'</strong><small>آخر سجل نشاط</small></div></div><section class="panel"><div class="panel-heading"><div><span class="eyebrow">LIVE STATUS</span><h2>صحة الخدمات</h2></div><button class="mini" id="overview-health">فحص الآن</button></div><div class="ops-grid" id="overview-status">'+status('قاعدة البيانات',health.database&&health.database.ok?'متصلة':'غير متاحة',Boolean(health.database&&health.database.ok))+status('Telegram',health.telegram&&health.telegram.connected?'متصل':'غير متصل',Boolean(health.telegram&&health.telegram.connected))+status('Webhook',health.telegram&&health.telegram.webhook&&health.telegram.webhook.configured?'نشط':'غير مضبوط',Boolean(health.telegram&&health.telegram.webhook&&health.telegram.webhook.configured))+status('الأتمتة',health.automation&&health.automation.scheduled?'مجدولة':'غير مؤكدة',Boolean(health.automation&&health.automation.scheduled))+'</div></section><section class="panel"><div class="panel-heading"><div><span class="eyebrow">QUICK ACTIONS</span><h2>أدوات التشغيل السريع</h2></div></div><div class="quick-tools"><button class="tool-card" id="quick-bot"><span class="tool-icon">⌁</span><strong>اختبار البوت</strong><small>التحقق من اتصال Telegram</small></button><button class="tool-card" id="quick-channel"><span class="tool-icon">◉</span><strong>فحص القناة</strong><small>العضوية وصلاحية النشر</small></button><button class="tool-card" id="quick-automation"><span class="tool-icon">↻</span><strong>تشغيل الأتمتة</strong><small>تنفيذ دورة الفحص الآن</small></button><button class="tool-card" id="quick-compose"><span class="tool-icon">＋</span><strong>إنشاء منشور</strong><small>إعلان أو اختصار أو تحديث</small></button></div><div id="quick-result" class="result-box">نتائج الاختبارات والإجراءات ستظهر هنا.</div></section><section class="panel"><div class="panel-heading"><div><span class="eyebrow">ACTIVITY STREAM</span><h2>آخر العمليات</h2></div><button class="mini" id="open-activity">عرض السجل</button></div>'+(d.activity.length?'<div class="activity-list">'+d.activity.map(x=>'<div class="activity-row"><span class="activity-dot"></span><div><strong>'+esc(x.action)+'</strong><small>'+esc(x.detail||'—')+'</small></div><time>'+new Date(x.created_at).toLocaleString('ar')+'</time></div>').join('')+'</div>':'<div class="empty">لا توجد عمليات مسجلة بعد.</div>')+'</section>';
document.getElementById('overview-refresh').onclick=()=>render();
document.getElementById('overview-health').onclick=()=>render();
document.getElementById('open-activity').onclick=()=>{current='settings';document.querySelector('[data-tab="settings"]').click()};
document.getElementById('quick-compose').onclick=()=>{current='compose';document.querySelector('[data-tab="compose"]').click()};
document.getElementById('quick-bot').onclick=async()=>{const p=document.getElementById('quick-result');p.textContent='جارٍ اختبار البوت…';try{const x=await api('/api/admin/bot/test',{method:'POST',body:'{}'});p.textContent='نجح الاتصال بالبوت @'+x.bot+'. افحص القناة بشكل مستقل للتأكد من صلاحية النشر.'}catch(e){p.textContent=e.message}};
document.getElementById('quick-channel').onclick=async()=>{const p=document.getElementById('quick-result');p.textContent='جارٍ فحص القناة…';try{const x=await api('/api/admin/bot/channel-test',{method:'POST',body:'{}'});p.textContent='القناة: '+(x.channel.username?'@'+x.channel.username:x.channel.title)+' | حالة البوت: '+x.bot.status+' | صلاحية النشر: '+(x.bot.canPost?'متاحة':'غير متاحة')}catch(e){p.textContent=e.message}};
document.getElementById('quick-automation').onclick=async()=>{if(!confirm('قد تنشر هذه العملية المنشورات المجدولة المستحقة وتعلن عن إصدار جديد. متابعة؟'))return;const p=document.getElementById('quick-result');p.textContent='جارٍ تشغيل الأتمتة…';try{const x=await api('/api/admin/automation/run',{method:'POST',body:'{}'});p.textContent=x.message;await render()}catch(e){p.textContent=e.message}};
}
else if(current==='compose'){w.innerHTML='<div class="eyebrow">EDITORIAL DESK / 02</div><h1 style="font-size:30px">اكتب شيئاً يستحق النشر.</h1><section class="panel"><form id="compose"><div class="formrow"><div class="field"><label>عنوان داخلي</label><input name="title" maxlength="140" required placeholder="مثلاً: اختصار جديد"></div><div class="field"><label>نوع المنشور</label><select name="kind"><option value="announcement">إعلان</option><option value="shortcut">اختصار</option><option value="notice">تنويه</option><option value="release">تحديث</option></select></div></div><div class="field"><label>نص المنشور</label><textarea name="body" maxlength="3500" required placeholder="اكتب نصاً واضحاً ومختصراً…"></textarea></div><div class="field"><label>جدولة النشر (اختياري)</label><input type="datetime-local" name="scheduledAt"></div><div class="actions"><button class="btn primary">حفظ المنشور</button><span class="notice">اترك الموعد فارغاً لحفظه كمسودة.</span></div></form></section>';document.getElementById('compose').onsubmit=async e=>{e.preventDefault();const f=new FormData(e.target);try{await api('/api/admin/posts',{method:'POST',body:JSON.stringify({title:f.get('title'),body:f.get('body'),kind:f.get('kind'),scheduledAt:f.get('scheduledAt')||null})});toast('تم حفظ المنشور');current='posts';document.querySelector('[data-tab="posts"]').click()}catch(err){toast(err.message)}}}
else if(current==='posts'){const d=await api('/api/admin/posts');w.innerHTML='<div class="eyebrow">PUBLISHING QUEUE / 03</div><h1 style="font-size:30px">مكتب النشر.</h1><div class="actions" style="margin:0 0 20px"><button class="btn primary" id="new-post">منشور جديد +</button></div><section class="panel table-wrap"><table class="table"><thead><tr><th>العنوان</th><th>الحالة</th><th>موعد النشر</th><th>الإجراء</th></tr></thead><tbody>'+d.posts.map(p=>'<tr><td><strong>'+esc(p.title)+'</strong><div class="muted">'+esc(p.kind)+'</div></td><td><span class="pill '+p.status+'">'+esc(p.status)+'</span></td><td>'+ (p.scheduled_at?new Date(p.scheduled_at).toLocaleString('ar'):'—') +'</td><td>'+(p.status!=='published'?'<button class="mini gold" data-publish="'+p.id+'">انشر الآن</button> <button class="mini" data-delete="'+p.id+'">حذف</button>':'تم النشر')+'</td></tr>').join('')+'</tbody></table>'+(d.posts.length?'':'<div class="empty">لا توجد منشورات. ابدأ بإنشاء أول منشور.</div>')+'</section>';document.getElementById('new-post').onclick=()=>{current='compose';document.querySelector('[data-tab="compose"]').click()};w.querySelectorAll('[data-publish]').forEach(b=>b.onclick=async()=>{if(!confirm('نشر هذا المنشور الآن على القناة؟'))return;try{await api('/api/admin/posts/'+b.dataset.publish+'/publish',{method:'POST'});toast('تم النشر على تيليجرام');render()}catch(e){toast(e.message)}});w.querySelectorAll('[data-delete]').forEach(b=>b.onclick=async()=>{if(!confirm('حذف المسودة؟'))return;try{await api('/api/admin/posts/'+b.dataset.delete,{method:'DELETE'});render()}catch(e){toast(e.message)}})}
else if(current==='releases'){const d=await api('/api/admin/releases');w.innerHTML='<div class="eyebrow">RELEASE ARCHIVE / 04</div><h1 style="font-size:30px">سجل الإصدارات.</h1><section class="panel table-wrap"><table class="table"><thead><tr><th>الإصدار</th><th>تاريخ النشر</th><th>رابط التنزيل</th></tr></thead><tbody>'+d.releases.map(x=>'<tr><td><strong>'+esc(x.name)+'</strong><div class="muted">'+esc(x.tag)+'</div></td><td>'+new Date(x.published_at).toLocaleDateString('ar')+'</td><td><a class="mini gold" href="'+esc(x.apk_url||x.html_url)+'" target="_blank">فتح ↗</a></td></tr>').join('')+'</tbody></table>'+(d.releases.length?'':'<div class="empty">ستظهر الإصدارات هنا بعد رصدها ونشرها.</div>')+'</section>'}
else if(current==='settings'){
w.innerHTML='<div class="eyebrow">SYSTEM CONTROL / 05</div><h1 style="font-size:30px;margin:10px 0 8px">مركز التشغيل.</h1><p class="notice">اختبارات مستقلة للخدمة والبوت والقناة، دون إرسال رسالة تجريبية إلى المشتركين.</p><section class="panel"><div class="section-head"><div><h2>حالة الخدمة</h2><p class="notice">قاعدة البيانات والاتصال وWebhook وآخر تشغيل للأتمتة.</p></div><button class="mini gold" id="refresh-status">تحديث الحالة</button></div><div id="health-grid" class="health-grid"><div class="empty">جارٍ فحص الخدمة…</div></div></section><section class="panel"><h2>اختبارات Telegram</h2><div class="tool-row"><button class="btn primary" id="test-bot">اختبار اتصال البوت</button><button class="btn" id="test-channel">اختبار القناة والصلاحيات</button><button class="btn" id="connect-bot">إعداد Webhook</button></div><div id="bot-result" class="result-box" aria-live="polite">لم يتم إجراء اختبار بعد.</div><p class="notice">اختبار القناة لا ينشر أي رسالة. يتحقق من وجود القناة ومن حالة البوت وصلاحية النشر فقط.</p></section><section class="panel"><h2>الأتمتة والتحديثات</h2><p class="notice">تعمل المراجعة المجدولة كل خمس دقائق لرصد الإصدارات الجديدة وتنفيذ المنشورات المستحقة. التشغيل اليدوي قد ينشر المنشورات التي حان موعدها.</p><div class="tool-row"><button class="btn primary" id="run-automation">تشغيل دورة الأتمتة الآن</button><a class="btn" href="'+RELEASES_PAGE+'" target="_blank" rel="noreferrer">فتح إصدارات GitHub ↗</a><a class="btn" href="'+CHANNEL+'" target="_blank" rel="noreferrer">فتح القناة ↗</a></div><div id="automation-result" class="result-box">لم يتم تشغيل الأتمتة يدوياً بعد.</div></section>';
async function loadStatus(){const grid=document.getElementById('health-grid');if(!grid)return;grid.innerHTML='<div class="empty">جارٍ الفحص…</div>';try{const d=await api('/api/admin/system/status');const item=(label,value,ok)=>'<div class="health-item"><span class="notice">'+label+'</span><strong class="'+(ok?'status-good':'status-bad')+'">'+value+'</strong></div>';grid.innerHTML=item('قاعدة البيانات',d.database.ok?'متصلة':'غير متاحة',d.database.ok)+item('اتصال Telegram',d.telegram.connected?'متصل — @'+esc(d.telegram.bot||'bot'):'غير متصل',d.telegram.connected)+item('Webhook',d.telegram.webhook&&d.telegram.webhook.configured?'مُعدّ':'غير مُعدّ',Boolean(d.telegram.webhook&&d.telegram.webhook.configured))+item('التحديثات المعلقة',String(d.telegram.webhook?d.telegram.webhook.pendingUpdates:'—'),true)+item('الأتمتة المجدولة',d.automation.scheduled?'مفعّلة حسب Cron':'غير مؤكدة',d.automation.scheduled)+item('آخر دورة أتمتة',d.automation.lastRun?new Date(d.automation.lastRun).toLocaleString('ar'):'لم تسجل بعد',Boolean(d.automation.lastRun));if(d.telegram.webhook&&d.telegram.webhook.lastError)grid.innerHTML+='<div class="result-box status-bad">آخر خطأ Webhook: '+esc(d.telegram.webhook.lastError)+'</div>'}catch(e){grid.innerHTML='<div class="empty">'+esc(e.message)+'</div>'}}
document.getElementById('refresh-status').onclick=loadStatus;
document.getElementById('test-bot').onclick=async()=>{const p=document.getElementById('bot-result');p.textContent='جارٍ اختبار رمز البوت…';try{const d=await api('/api/admin/bot/test',{method:'POST',body:'{}'});p.textContent='نجح الاتصال. البوت: @'+d.bot+'. هذا الاختبار لا يثبت صلاحية النشر في القناة.'}catch(e){p.textContent=e.message}};
document.getElementById('test-channel').onclick=async()=>{const p=document.getElementById('bot-result');p.textContent='جارٍ فحص القناة وحقوق البوت…';try{const d=await api('/api/admin/bot/channel-test',{method:'POST',body:'{}'});p.textContent='القناة: '+(d.channel.username?'@'+d.channel.username:d.channel.title)+' — حالة البوت: '+d.bot.status+' — مشرف: '+(d.bot.isAdmin?'نعم':'لا')+' — صلاحية النشر: '+(d.bot.canPost?'متاحة':'غير متاحة')+(d.readyToPublish?' — جاهز للنشر.':' — لا يمكن النشر حالياً.')}catch(e){p.textContent=e.message}};
document.getElementById('connect-bot').onclick=async()=>{const p=document.getElementById('bot-result');p.textContent='جارٍ إعداد Webhook…';try{await api('/api/admin/bot/connect',{method:'POST',body:'{}'});p.textContent='أُرسل طلب إعداد Webhook بنجاح. أعد فحص حالة الخدمة للتأكد من ظهوره.';await loadStatus()}catch(e){p.textContent=e.message}};
document.getElementById('run-automation').onclick=async()=>{if(!confirm('قد تنشر هذه العملية المنشورات المجدولة المستحقة وتعلن عن إصدار جديد. هل تريد المتابعة؟'))return;const p=document.getElementById('automation-result');p.textContent='جارٍ تشغيل دورة الأتمتة…';try{const d=await api('/api/admin/automation/run',{method:'POST',body:'{}'});p.textContent=d.message;await loadStatus()}catch(e){p.textContent=e.message}};
await loadStatus();
}
}catch(e){w.innerHTML='<div class="empty">'+esc(e.message)+'</div>'}}
function esc(s){return String(s||'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
loginView();fetch('/api/admin/overview').then(()=>shell()).catch(()=>{});
</script></body></html>`;
}
