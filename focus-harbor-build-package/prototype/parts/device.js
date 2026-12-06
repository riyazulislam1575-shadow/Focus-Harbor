/* =================== SIMULATED ANDROID DEVICE ===================
   Everything Android would do (launcher, system settings, permissions, other apps) is simulated here so the
   app's Android-only behaviour can be exercised. It is not a real device. */
const DeviceViews = {};
const DEV = { page: 'top', hist: [], app: null, url: '', tab: 'home', urlDraft: '', calc: '0' };
const MS = { scrolls: 0, first: 0, last: 0, hiddenUntil: 0 };
const STRIKES = { n: 0, app: null };
UI.timeScale = UI.timeScale || 60;

/* ---------- Blocking decisions ---------- */
function endLabel(sc) { const e = hmToMin(sc.end); return minToLabel(e) + (e <= hmToMin(sc.start) ? t(' (tomorrow)', ' (আগামীকাল)') : ''); }
function showBlock(o) {
  const el = $('#blockov');
  const btns = (o.btns || []).map(([label, act, a, style]) => `<button class="btn ${style || 'secondary'}" data-act="${act}" data-a="${a || ''}">${label}</button>`).join('');
  el.innerHTML = `<div class="bigico">${svg(o.icon || 'lock')}</div><h2>${esc(o.title)}</h2><p>${o.text}</p>${o.strike ? `<div class="xs muted mt8" style="font-weight:700">${t('Attempt', 'চেষ্টা')} ${o.strike} ${t('of', '/')} 3</div>` : ''}<div class="btns">${btns}</div>`;
  el.classList.add('show');
}
function hideBlock() { $('#blockov').classList.remove('show', 'lock', 'aod'); } /* v101 (D-101): 'lock' = the Lock My Phone lock state; v102 (D-102): 'aod' = its always-on display */
function goHome() { hideBlock(); DEV.app = null; go('launcher'); }
function toStudy() { hideBlock(); DEV.app = null; if (S.pomodoro && !S.pomodoro.demo) sessionOpen(); else tab('study'); } /* v73 (D-068): "Back to the session" opens the session screen for a real strict session */
function whitelisted(id) { return S.whitelist.includes(id); }
function enforced() { return S.protection && !pausedNow() && serviceRunning(); }
function blockingAllowed(id) {
  if (isSystemApp(id)) return true; /* v101 (D-101, standing rule): the dialer, contacts, messages and camera are never blocked — by anything */
  if (S.pomodoro && S.pomodoro.strict && S.pomodoro.phase === 'focus') { const st = S.pomodoro.standalone; /* v100 (D-100): the standalone Strict Focus mode has its own text; the once-a-day bypass (fingerprint or Self-Lock PIN) is offered here too */ showBlock({ icon: 'crosshair', title: t('Strict Focus', 'স্ট্রিক্ট ফোকাস'), text: st ? t('Strict Focus is on. No other app can be used until the timer ends — Phone, Contacts, Messages and Camera stay open.', 'স্ট্রিক্ট ফোকাস চালু আছে। টাইমার শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না — শুধু Phone, Contacts, Messages ও Camera খোলা থাকবে।') : t('A Strict Focus session is running. No other app can be used until the timer ends — Phone, Contacts, Messages and Camera stay open.', 'স্ট্রিক্ট ফোকাস সেশন চলছে। টাইমার শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না — শুধু Phone, Contacts, Messages ও Camera খোলা থাকবে।'), btns: S.pomodoro.demo ? [[t('End the demo · back to Strict Focus', 'ডেমো শেষ · স্ট্রিক্ট ফোকাসে ফিরে যান'), 'strictDemoEnd', '', '']] : [[t('Back to the session', 'সেশনে ফিরে যান'), 'toStudy', '', ''], [t('End once a day', 'দিনে একবার শেষ করা যায়'), 'strictBypassOpen', '', 'danger']] }); return false; }
  if (S.pomodoro && !S.study.allowed.includes(id)) {
    showBlock({ icon: 'book-open', title: t('Study Mode', 'স্টাডি মোড'), text: S.pomodoro.phase === 'focus' ? t('A Focus session is running. Only your Allowed Apps can be used until the session ends — Phone, Contacts, Messages and Camera are always allowed.', 'ফোকাস সেশন চলছে। সেশন শেষ না হওয়া পর্যন্ত শুধু Allowed Apps ব্যবহার করা যাবে — Phone, Contacts, Messages ও Camera সবসময় খোলা থাকে।') : t('A study break is running. Only your Allowed Apps can be used until it ends — Phone, Contacts, Messages and Camera are always allowed.', 'পড়ার বিরতি চলছে। শেষ না হওয়া পর্যন্ত শুধু Allowed Apps ব্যবহার করা যাবে — Phone, Contacts, Messages ও Camera সবসময় খোলা থাকে।'), btns: S.pomodoro.phase === 'focus' ? [[t('Back to Study', 'স্টাডিতে ফিরুন'), 'toStudy', '', ''], [t('Go home', 'হোমে যান'), 'goHome', '', 'ghost']] : [[t('Back to Study', 'স্টাডিতে ফিরুন'), 'toStudy', '', ''], [t('End break with PIN', 'PIN দিয়ে বিরতি শেষ করুন'), 'breakExit', '', 'ghost'], [t('Go home', 'হোমে যান'), 'goHome', '', 'ghost']] }); // §9a: a deliberate, PIN-confirmed bypass of the Break restriction
    return false;
  }
  if (lockphoneActive() && !lockphoneAllows(id)) { bumpBlocked('apps'); showLockScreen(id); return false; } // §3i Lock My Phone (D-101) — before the protection gate: the phone lock holds on its own (as a strict session does) and a whitelist or a Temporary Unlock does not lift it; it closes everything except the system apps, the chosen apps and Focus Harbor
  if (!enforced() || whitelisted(id) || appUnlockedUntil(id) > now()) return true;
  if (safetyActive() && (S.tools.safety.apps || []).includes(id)) { bumpBlocked('apps'); showBlock({ icon: 'eye-off', title: t('Safety Mode is on', 'Safety Mode চালু'), text: APPS[id].name + t(' stays closed while Safety Mode is on (until ', ' Safety Mode চালু থাকা পর্যন্ত বন্ধ থাকবে (') + untilLabel(S.tools.safety.until) + t(').', ')।'), btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Open Calm Space', 'Calm Space খুলুন'), 'safetyCalm', '', 'ghost']] }); return false; } // §3d Safety Mode (D-015)
  const km = keepOutFor(id); if (km) { bumpBlocked('apps'); showBlock({ icon: 'door-closed', title: t('Keep Me Out', 'কিপ মি আউট'), text: APPS[id].name + t(' stays closed until ', ' বন্ধ থাকবে ') + untilLabel(km.until) + (km.source === 'panic' ? t(' · Panic Mode', ' · Panic Mode') : '') + t('. Release with your Self-Lock PIN draws from the Emergency Allowance.', '। Self-Lock PIN দিয়ে ছাড়লে জরুরি সময় থেকে মিনিট কাটে।'), btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Release with PIN', 'PIN দিয়ে ছাড়ুন'), 'keepoutRelease', id, 'ghost']] }); return false; } // §3c Keep Me Out (D-015)
  const sc = scheduleBlocks(id);
  if (sc) { bumpBlocked('schedule'); showBlock({ icon: 'layers', title: t('Blocked by Focus Profile', 'Focus Profile এই অ্যাপ ব্লক করেছে'), text: t('“', '“') + esc(sc.name) + t('” is active until ', '” চালু আছে ') + endLabel(sc) + t('. ', '. ') + APPS[id].name + t(' stays closed until the window ends.', ' ওই সময় শেষ না হওয়া পর্যন্ত বন্ধ থাকবে।') + (sc.notif ? t(' Notifications are muted while it runs.', ' এই সময়ে নোটিফিকেশন নীরব থাকবে।') : ''), btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Bypass with PIN', 'PIN দিয়ে এখনই খুলুন'), 'scheduleBypass', id, 'ghost']] }); return false; } // §7 Temporary Bypass
  const cfg = S.apps[id];
  if (cfg && cfg.mode === 'block') { bumpBlocked('apps'); showBlock({ icon: 'apps-off', title: t('Blocked by App Blocker', 'App Blocker এই অ্যাপ ব্লক করেছে'), text: APPS[id].name + t(' is blocked entirely. Limits and blocks reset only when you change them.', ' পুরো ব্লক। লিমিট ও ব্লক শুধু আপনি বদলালে বদলায়।'), btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Unlock with PIN', 'PIN দিয়ে আনলক করুন'), 'tempUnlockApp', id, 'ghost']] }); return false; }
  if (cfg && cfg.mode === 'limit' && (usageToday()[id] || 0) >= cfg.limit * 60) { bumpBlocked('limit'); showBlock({ icon: 'clock', title: t('Daily limit reached', 'আজকের লিমিট শেষ'), text: APPS[id].name + ' · ' + fmtHM(usageToday()[id] || 0) + ' ' + t('of', 'এর মধ্যে') + ' ' + cfg.limit + ' ' + t('min today. The limit resets at midnight.', 'মিনিট আজ। লিমিট মাঝরাতে আবার শুরু হয়।'), btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Unlock with PIN', 'PIN দিয়ে আনলক করুন'), 'tempUnlockApp', id, 'ghost']] }); return false; }
  return true;
}
function tempUnlockApp(id) { // §6 Temporary Unlock — Self-Lock PIN, minutes drawn from the shared Emergency Allowance (§8)
  askPin('unlock', t('Temporary unlock', 'সাময়িক আনলক'), (APPS[id] ? APPS[id].name + ' · ' : '') + t('minutes drawn from the Emergency Allowance', 'জরুরি সময় থেকে নেওয়া মিনিট'), id, ok => {
    if (!ok) return;
    requestBypass({ sourceAction: 'app_blocker', scope: APPS[id] ? APPS[id].name : t('blocked apps', 'ব্লক করা অ্যাপ'), target: { type: 'app', id }, title: t('Temporary unlock', 'সাময়িক আনলক') + (APPS[id] ? ' · ' + APPS[id].name : '') });
  });
}
function scheduleBypass(appId) { // §7 Temporary Bypass — same Self-Lock PIN, draws from the shared pool, ends when the drawn time runs out
  const sc = scheduleBlocks(appId); if (!sc) return;
  askPin('schedule_bypass', t('Temporary Bypass', 'সাময়িক বাইপাস'), t('“', '“') + sc.name + t('” is active. Minutes you draw from the Emergency Allowance lift this profile.', '” চালু আছে। জরুরি সময় থেকে নেওয়া মিনিট পর্যন্ত এই প্রোফাইল সরিয়ে রাখা হবে।'), null, ok => {
    if (!ok) return;
    requestBypass({ sourceAction: 'schedule_blocker', scope: sc.name, target: { type: 'schedule', id: sc.id }, title: t('Temporary Bypass', 'সাময়িক বাইপাস') + ' · ' + sc.name });
  });
}
function reelsBypass() { // §4 Temporary Bypass — separate from the hard-lock countdown, which stays non-dismissible
  askPin('reels_bypass', t('Temporary Bypass', 'সাময়িক বাইপাস'), t('Lift Reels & Shorts blocking for the minutes you draw from the Emergency Allowance.', 'জরুরি সময় থেকে নেওয়া মিনিটের জন্য Reels & Shorts ব্লক সরিয়ে রাখা হবে।'), null, ok => {
    if (!ok) return;
    requestBypass({ sourceAction: 'reels_shorts', scope: t('Reels & Shorts', 'রিলস ও শর্টস'), target: { type: 'reels' }, title: t('Temporary Bypass', 'সাময়িক বাইপাস') + ' · ' + t('Reels & Shorts', 'রিলস ও শর্টস') });
  });
}
function reelsAttempt(app, surface) {
  if (!enforced() || whitelisted(app)) return true;
  if (reelsBypassActive()) return true; // §4 Temporary Bypass active → attempts are not counted
  if (STRIKES.app && STRIKES.app !== app) STRIKES.n = 0;
  STRIKES.app = app; STRIKES.n += 1; bumpBlocked('reels');
  if (STRIKES.n >= 3 || safetyActive()) { startHardlock(); return false; } // §3d: Safety Mode → first attempt locks
  showBlock({ icon: 'tv-minimal-play', title: surface + t(' is paused', ' এখন বিরতিতে'), text: t('Focus Harbor is protecting your focus. Reels & Shorts stay closed — the rest of ', 'Focus Harbor আপনার ফোকাস রক্ষা করছে। Reels ও Shorts বন্ধ থাকবে — ') + APPS[app].name + t(' keeps working.', ' বাকি সব চলবে।'), strike: STRIKES.n, btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Bypass with PIN', 'PIN দিয়ে এখনই খুলুন'), 'reelsBypass', '', 'ghost']] });
  return false;
}
function startHardlock() {
  UI.hardlock = { until: now() + 10000, app: DEV.app }; hideBlock(); $('#hardlock').classList.add('show'); disp.classList.add('immersive');
  $('#hlN').textContent = '10'; const p = $('#hlP'); if (p) p.textContent = safetyActive() ? t('Safety Mode is on — the first attempt locks. No other app can be used until the countdown ends.', 'Safety Mode চালু — প্রথম চেষ্টাতেই লক। কাউন্টডাউন শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না।') : t('Third attempt. No other app can be used until the countdown ends.', 'তৃতীয় চেষ্টা। কাউন্টডাউন শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না।'); HardlockTick();
}
function HardlockTick() {
  if (!UI.hardlock) return;
  const left = Math.max(0, Math.ceil((UI.hardlock.until - now()) / 1000));
  const n = $('#hlN'); if (n) n.textContent = String(left);
  if (left <= 0) { UI.hardlock = null; $('#hardlock').classList.remove('show'); STRIKES.n = 0; bumpBlocked('hardlocks'); DEV.app = null; go('launcher'); toast(t('Lock finished — you\'re back on Home', 'লক শেষ — আপনি আবার হোমে')); }
}
function launchApp(id, afterPause) {
  if (UI.hardlock || UI.panic) return;
  if (!blockingAllowed(id)) return;
  if (!afterPause && honestyApplies(id)) { startHonestyPause(id); return; } // §3e (D-044): the Honesty Reminder = the pause screen first (full-screen, outside the app), then the question card below
  if (afterPause && honestyApplies(id)) { if (tools().honesty.after === 'auto') honestyShown(id); else { UI.honestyApp = id; UI.modal = 'honesty'; renderOverlays(); return; } } // §3e Honesty Reminder (D-015) — reached after the pause through launchApp(id, true); v51 (D-050): After the pause = 'auto' → the app opens by itself (counted as shown), otherwise the question card
  if (id === 'tiktok' && S.reels.tiktok_full && !reelsAttempt('tiktok', 'TikTok')) return;
  if (STRIKES.app && STRIKES.app !== id) { STRIKES.n = 0; STRIKES.app = null; }
  openFakeApp(id);
}
function openFakeApp(id) { DEV.app = id; DEV.tab = 'home'; DEV.url = ''; DEV.ytComments = false; DEV.scrolls = 0; MS.scrolls = 0; MS.first = 0; MS.last = 0; go('app', { id }); }
function mindfulScroll() {
  if (isSystemApp(DEV.app)) return; /* v101 (D-101) */
  const M = S.mindful; const SF = safetyActive(); if (SF ? !(S.tools.safety.apps || []).includes(DEV.app) : (!M.enabled || !M.apps[DEV.app])) return; // §3d: Safety Mode → lowest thresholds on every Safety List app
  const ts = now();
  if (ts - MS.last > 2000) { MS.scrolls = 0; MS.first = ts; }
  MS.last = ts; MS.scrolls += 1;
  if (MS.scrolls >= (SF ? 3 : M.count) && (ts - MS.first) >= (SF ? 10 : M.duration) * 1000 && ts > MS.hiddenUntil) {
    MS.hiddenUntil = ts + 8000; MS.scrolls = 0; MS.first = 0;
    const el = $('#msov'); el.classList.add('show'); setTimeout(() => el.classList.remove('show'), 2000);
  }
}
/* Usage accrues while a fake app is open (accelerated ×UI.timeScale for the demo) */
function DeviceTick(dt) {
  if (R.name !== 'app' || !DEV.app) return;
  const id = DEV.app; const sec = dt * UI.timeScale; const k = todayKey();
  usageToday()[id] = (usageToday()[id] || 0) + sec;
  if (!S.usageHourly[k]) S.usageHourly[k] = {}; const h = String(new Date().getHours()); S.usageHourly[k][h] = (S.usageHourly[k][h] || 0) + sec;
  if (!S.tickSave || now() - S.tickSave > 5000) { S.tickSave = now(); save(); }
  const cfg = S.apps[id];
  if (enforced() && !whitelisted(id) && !(appUnlockedUntil(id) > now())) {
    if (cfg && cfg.mode === 'limit' && usageToday()[id] >= cfg.limit * 60) { bumpBlocked('limit'); showBlock({ icon: 'clock', title: t('Daily limit reached', 'আজকের লিমিট শেষ'), text: APPS[id].name + ' · ' + cfg.limit + ' ' + t('min today. The limit resets at midnight.', 'মিনিট আজ। লিমিট মাঝরাতে আবার শুরু হয়।'), btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Unlock 10 min with PIN', 'PIN দিয়ে ১০ মিনিট আনলক'), 'tempUnlockApp', id, 'ghost']] }); DEV.app = null; return; }
    const sc = scheduleBlocks(id);
    if (sc) { bumpBlocked('schedule'); showBlock({ icon: 'layers', title: t('Blocked by Focus Profile', 'Focus Profile এই অ্যাপ ব্লক করেছে'), text: t('“', '“') + esc(sc.name) + t('” just started — it runs until ', '” শুরু হয়েছে — চলবে ') + endLabel(sc) + '.' + (sc.notif ? t(' Notifications are muted while it runs.', ' এই সময়ে নোটিফিকেশন নীরব থাকবে।') : ''), btns: [[t('Got it', 'বুঝেছি'), 'goHome', '', ''], [t('Bypass with PIN', 'PIN দিয়ে এখনই খুলুন'), 'scheduleBypass', id, 'ghost']] }); DEV.app = null; return; }
  }
  if (S.pomodoro && !isSystemApp(id) && !S.study.allowed.includes(id)) { DEV.app = null; blockingAllowed(id); return; } /* v101 (D-101) */
}

/* ---------- Launcher ---------- */
const FH_LOGO = () => { const im = document.querySelector('#splash .sp-logo'); return im ? im.src : ''; }; /* v61 (D-060): the app's one logo — the launcher icon is the same picture as the splash */
function appIcon(id, label) { const a = APPS[id]; return `<button class="appic" data-act="launch" data-a="${id}"><span class="sq" style="background:${a.color};color:${id === 'snapchat' || id === 'tiktok' ? '#fff' : '#fff'}">${isSystemApp(id) ? svg(SYS_ICON[id], '', 'width:26px;height:26px') : a.abbr}</span><span>${label || a.name}</span></button>`; }
DeviceViews.launcher = () => {
  const d = new Date();
  const grid = ['instagram', 'facebook', 'fblite', 'youtube', 'tiktok', 'x', 'reddit', 'linkedin', 'snapchat', 'whatsapp', 'browser', 'calculator', 'notion', 'ludo', 'phone', 'contacts', 'messages', 'camera'].map(id => appIcon(id)).join(''); /* v101 (D-101): the four system apps are on the simulated phone */
  return `<div class="launcher"><div class="stime nums">${pad(d.getHours())}:${pad(d.getMinutes())}</div><div class="sdate">${d.toLocaleDateString([], { weekday: 'long', day: 'numeric', month: 'long' })}</div>
    <div class="appgrid" style="margin-top:34px">${grid}<button class="appic" data-act="fhOpen"><span class="sq fhlogo" style="background:transparent;box-shadow:none;padding:0;overflow:hidden">${FH_LOGO() ? `<img src="${FH_LOGO()}" alt="" width="56" height="56" style="display:block;width:100%;height:100%;object-fit:cover">` : svg('shield-check', '', 'width:28px;height:28px')}</span><span>Focus Harbor</span></button></div>
    <div class="dock"><button class="appic" data-act="launch" data-a="browser"><span class="sq" style="background:#5A6B5E">W</span></button><button class="appic" data-act="launch" data-a="instagram"><span class="sq" style="background:#E1306C">IG</span></button><button class="appic" data-act="launch" data-a="youtube"><span class="sq" style="background:#FF0000">▶</span></button><button class="appic" data-act="android" data-a="top"><span class="sq" style="background:#5F6368">${svg('settings', '', 'width:28px;height:28px')}</span></button></div></div>`;
};

/* ---------- v101 (D-101): the four system apps (small stand-ins — enough to show they open while everything else is locked) and the Lock My Phone lock screen ---------- */
function sysAppBody(id) {
  if (id === 'phone') return `<div class="fbody" style="padding-top:56px"><div class="sysdial nums" id="sysDial"></div><div class="cgrid syspad">${['1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '0', '#'].map(k => `<button class="ck" data-act="sysKey" data-a="${k}">${k}</button>`).join('')}</div><div class="syscall"><button class="ck call" data-act="sysKey" data-a="call" aria-label="Call">${svg('phone')}</button></div></div>`;
  if (id === 'contacts') return `<div class="fbody" style="padding-top:60px">${[['Amma', '#78947B'], ['Abbu', '#405D46'], ['Nusrat', '#B57F6A'], ['Rafi', '#5B7C99'], ['Study group', '#8E7CC3']].map(([n, c]) => `<div class="post sysrow"><span class="sysav" style="background:${c}">${n[0]}</span><b>${n}</b></div>`).join('')}</div>`;
  if (id === 'messages') return `<div class="fbody" style="padding-top:60px">${[['Amma', 'Dinner is ready 🍛'], ['Rafi', 'Notes sent — check Notion'], ['Nusrat', 'Library at 5?']].map(([n, m]) => `<div class="post sysrow"><span class="sysav">${n[0]}</span><div><b>${n}</b><div class="xs muted">${m}</div></div></div>`).join('')}</div>`;
  return `<div class="fbody syscam"><div class="sysvf"><span></span></div><div class="sysshutter"><button class="ck" data-act="sysKey" data-a="shutter" aria-label="Shutter"></button></div></div>`;
}
const lockLeft = ms => { const ms0 = Math.max(0, ms); if (ms0 < 60e3) return `${Math.ceil(ms0 / 1000)}s`; const m = Math.ceil(ms0 / 60e3), h = Math.floor(m / 60); return h ? `${h}h${m % 60 ? ' ' + (m % 60) + 'm' : ''}` : `${m}m`; }; /* v101 (D-101): the lock screen's remaining time — a countdown (ceil), seconds under a minute */
function showLockScreen(id) { /* v102 (D-102): modelled on the human's two photos (the structure, not a copy): our app's name on top · a clock card with the remaining time to the second and "ends hh:mm" · the parachute key (one a day) and the Self-Lock PIN · SLIDE TO EXIT · the apps that open from here (the dialer always beside the chosen ones); after 10 s without a touch → the always-on display (LockphoneTick) */
  const L = tools().lockphone; const el = $('#blockov'); UI.lkId = id || UI.lkId || null; UI.lkTouch = now();
  const chosen = (L.apps || []).filter(a => APPS[a]); const others = ['contacts', 'messages', 'camera']; const tiles = ['phone', ...others, ...chosen]; const key = lockKeyLeft(); /* v104 (D-104): the apps block = one even grid of same-size tiles — Phone · Contacts · Messages · Camera · the chosen apps · Focus Harbor */
  const tile = a => `<span class="sq" style="background:${APPS[a].color}">${isSystemApp(a) ? svg(SYS_ICON[a], '', 'width:20px;height:20px') : APPS[a].abbr}</span>`;
  el.innerHTML = `<div class="lk">
    <div class="lk-brand">${svg('shield-check', '', 'width:16px;height:16px')}<span>Focus Harbor</span></div>
    <div class="lk-main">
    <div class="lk-closed">${UI.lkId && APPS[UI.lkId] ? `${esc(APPS[UI.lkId].name)} ${t('stays closed while the phone is locked', 'ফোন লক থাকা অবস্থায় বন্ধ থাকে')}` : '&nbsp;'}</div>
    <div class="lk-clock"><div class="lk-time nums" id="lkTime">${fmtClock((L.until - now()) / 1000)}</div><div class="lk-ends">${t('ends', 'শেষ')}<b class="nums">${untilLabel(L.until)}</b></div><i class="lk-bar" id="lkBar"></i></div>
    <div class="lk-mid">
      <div class="lk-key${key ? '' : ' none'}"><span class="par">${svg('parachute')}</span><b class="nums" id="lkKeyN">${key ? 1 : 0}</b><span>${key ? t('key left today', 'আজ ১টি কী বাকি') : t('keys left · next tomorrow', 'আর কী নেই · পরেরটি আগামীকাল')}</span></div>
      <button type="button" class="lk-wave" data-lkwave aria-label="${t('Wave preset', 'Wave প্রিসেট')}"><span class="lab">${t('Wave preset', 'Wave প্রিসেট')}</span><b id="lkWaveName"></b><span class="lk-dots" id="lkWaveDots"></span></button> <!-- v104 (D-104): the Wave preset card takes the Self-Lock PIN card's place — the preset's photo fills it, no control button, dimmed while off (.on = full opacity); tap = play / pause, swipe left / right = the next / previous of the 13 -->
    </div>
    <button type="button" class="lk-pin" data-act="lockphoneEndFromBlock">${svg('lock')}${t('End early · Self-Lock PIN', 'আগেই শেষ করুন · Self-Lock PIN')}</button> <!-- v104 (D-104): the PIN as a small dimmed button of its own (the same action as before) -->
    <div class="lk-slide${key ? '' : ' off'}" data-lkslide role="slider" aria-valuemin="0" aria-valuemax="1" aria-valuenow="0" aria-label="${t('Slide to exit — spends today’s parachute key', 'স্লাইড করে বের হান — আজকের প্যারাসুট কী খরচ হবে')}"><span class="lk-slidetxt">${t('SLIDE TO EXIT', 'স্লাইড করে বের হান')}</span><div class="lk-knob" data-lkknob>${svg('parachute')}</div></div>
    </div>
    <div class="lk-apps"><div class="lk-grid${tiles.length > 5 ? ' many' : ''}">${tiles.map(a => `<button type="button" class="lk-tile" data-act="launch" data-a="${a}" aria-label="${APPS[a].name}">${tile(a)}<span>${esc(APPS[a].name)}</span></button>`).join('')}<button type="button" class="lk-tile" data-act="fhOpen"><span class="sq" style="background:#2E4A3A">${svg('shield-check', '', 'width:20px;height:20px')}</span><span>Focus Harbor</span></button></div></div></div>`;
  el.classList.remove('aod'); el.classList.add('show', 'lock'); lkWavePaint(); LockphoneTick();
  const nf = $('#notif'); if (nf) nf.classList.remove('show'); /* v104 (D-104): no notification while the phone is locked — one already up is cleared with the lock screen */
  const wv = el.querySelector('[data-lkwave]'); if (wv) wv.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); lkWaveToggle(); } else if (e.key === 'ArrowRight') { e.preventDefault(); lkWaveStep(1); } else if (e.key === 'ArrowLeft') { e.preventDefault(); lkWaveStep(-1); } }); /* keyboard: Enter / Space = play / pause, ← → = previous / next */
}
const lockKeyLeft = () => S.meta.lockKeyDay !== todayKey(); /* v102 (D-102): one parachute key a day — an unused key is not carried over (the human's choice); the day is remembered in S.meta.lockKeyDay */
function lockphoneGuard() { /* v102 (D-102): called from core.js onRoute — while the phone is locked no device screen is reachable (the launcher = the home screen, Android settings, a closed app): the lock screen comes back over it; inside Focus Harbor everything works */ if (!lockphoneActive()) return; const n = R.name; if (n === 'launcher' || n === 'android') { showLockScreen(UI.lkId); return; } if (n === 'app' && R.params && R.params.id && !lockphoneAllows(R.params.id)) { UI.lkId = R.params.id; DEV.app = null; replace('launcher'); } }
/* v103 (D-103): the Wave preset card on the lock screen — the 13 presets only (no mix, My Audio, Quran or shuffle is offered here): a tap = play / pause, a swipe left / right = the next / previous preset in a ring (while the shown preset is playing the next one plays in its place; otherwise a swipe only browses — nothing plays until a tap). The card shows the browsed preset (UI.lkPreset), else the playing / last preset, else the first one. */
function lkWaveName() { return UI.lkPreset || (S.wave.preset && !S.wave.mix ? S.wave.preset : '') || PRESETS[0].name; }
function lkWaveOn(name) { return !!(S.wave.playing && !S.wave.mix && S.wave.preset === name); }
function lkWavePaint() {
  const el = document.querySelector('#blockov.lock [data-lkwave]'); if (!el) return;
  const name = lkWaveName(); const i = Math.max(0, PRESETS.findIndex(p => p.name === name)); const on = lkWaveOn(name);
  const u = PRESET_ART[name] || PRESET_ART_THUMB[name]; if (u) el.style.backgroundImage = `url("${u}")`; /* v104 (D-104): the preset's photo fills the card (the embedded 320 px tile photo — no new bytes) */
  const nm = el.querySelector('#lkWaveName'); if (nm) nm.textContent = name;
  /* v105 (D-105): no "n / 13" counter on the card any more — the 13 dots are the only position marker */
  const dots = el.querySelector('#lkWaveDots'); if (dots) dots.innerHTML = PRESETS.map((p, k) => `<i class="${k === i ? 'on' : ''}"></i>`).join('');
  el.classList.toggle('on', on); /* v104 (D-104): full opacity only while the shown preset plays — dimmed while off */
  el.setAttribute('aria-label', `${t('Wave preset', 'Wave প্রিসেট')}: ${name} — ${t('tap to play, swipe left or right to change', 'প্লে করতে ট্যাপ, বদলাতে বাঁয়ে বা ডানে সোয়াইপ')}`);
}
function lkWaveToggle() {
  if (!document.querySelector('#blockov.lock [data-lkwave]')) return; const name = lkWaveName();
  if (lkWaveOn(name)) { S.wave.playing = false; if (AE.ctx) AE.ctx.suspend(); save(); } /* pause the mix only — the Quran / My Audio (not offered here) keep their own state */
  else { waveLoadPreset(name, true); UI.lkPreset = null; }
  lkWavePaint();
}
function lkWaveStep(dir) {
  if (!document.querySelector('#blockov.lock [data-lkwave]')) return; const cur = lkWaveName(); const n = PRESETS.length; const i = Math.max(0, PRESETS.findIndex(p => p.name === cur)); const next = PRESETS[(i + dir + n) % n].name;
  if (lkWaveOn(cur)) { waveLoadPreset(next, true); UI.lkPreset = null; } else UI.lkPreset = next; /* browsing only — nothing plays until a tap */
  lkWavePaint();
}
function LockphoneTick() { const el = $('#blockov'); const L = tools().lockphone; if (!L || !L.on) { if (el && el.classList.contains('lock')) hideBlock(); return; } /* v102 (D-102): the lock may have been ended by another caller of lockphoneActive() in the same tick — the screen follows */ if (!lockphoneActive()) { if (el && el.classList.contains('lock')) hideBlock(); return; } if (!el || !el.classList.contains('lock')) return; const left = Math.max(0, L.until - now()); const tm = $('#lkTime'); if (tm) tm.textContent = fmtClock(left / 1000); const bar = $('#lkBar'); if (bar) { const total = Math.max(60e3, L.until - (L.startedAt || L.until - 3600e3)); bar.style.width = `${Math.min(100, 100 * left / total).toFixed(1)}%`; } const key = lockKeyLeft(); const kn = $('#lkKeyN'); if (kn && (+kn.textContent === 1) !== key) { showLockScreen(UI.lkId); return; } /* the day turned over while the screen was up: the key count follows */ el.classList.toggle('aod', now() - (UI.lkTouch || 0) > 10000); /* v102 (D-102): 10 s without a touch → the always-on display (the dim clock only); a touch (actions.js pointerdown) restores the full view */ }

/* ---------- Android Settings ---------- */
const ANDROID_PAGES = {
  top: () => `<div class="ahead">Settings</div><div class="alist">
    <div class="agroup"><div class="aitem" data-act="android" data-a="network"><i class="ic" data-i="wifi"></i><div>Network &amp; internet<div class="sub">Private DNS</div></div><div class="val">${dnsOk() ? 'family.adguard-dns.com' : esc(S.device.dns)}</div></div></div>
    <div class="agroup"><div class="aitem" data-act="android" data-a="overlay"><i class="ic" data-i="monitor"></i><div>Display over other apps<div class="sub">Special app access</div></div><div class="val">${S.device.displayOver ? '1 app' : 'Off'}</div></div>
    <div class="aitem" data-act="android" data-a="usage"><i class="ic" data-i="bar-chart"></i><div>Usage access<div class="sub">Special app access</div></div></div>
    <div class="aitem" data-act="android" data-a="notif"><i class="ic" data-i="bell"></i><div>Notification access<div class="sub">Device &amp; apps</div></div></div>
    <div class="aitem" data-act="android" data-a="accessibility"><i class="ic" data-i="accessibility"></i><div>Accessibility<div class="sub">Services</div></div><div class="val">${S.device.accessibility ? '1 on' : 'Off'}</div></div></div>
    <div class="agroup"><div class="aitem" data-act="android" data-a="battery"><i class="ic" data-i="battery-charging"></i><div>Battery<div class="sub">App launch management</div></div></div>
    <div class="aitem" data-act="android" data-a="security"><i class="ic" data-i="shield-check"></i><div>Security &amp; privacy<div class="sub">Device admin apps</div></div></div>
    <div class="aitem" data-act="android" data-a="about"><i class="ic" data-i="smartphone"></i><div>About phone</div></div></div></div>`,
  network: () => `<div class="ahead">Network &amp; internet</div><div class="alist"><div class="agroup"><div class="aitem"><i class="ic" data-i="wifi"></i><div>Wi‑Fi<div class="sub">Home_5G · connected</div></div><div class="val">On</div></div><div class="aitem"><i class="ic" data-i="signal"></i><div>Mobile network<div class="sub">Banglalink</div></div></div><div class="aitem" data-act="android" data-a="dns"><div>Private DNS<div class="sub">${S.device.dns === 'auto' ? 'Automatic' : S.device.dns === 'off' ? 'Off' : esc(S.device.dns)}</div></div><div class="val">›</div></div></div></div>`,
  dns: () => { const v = S.device.dns; const mode = v === 'off' ? 'off' : v === 'auto' ? 'auto' : 'host'; return `<div class="ahead">Private DNS</div><div class="alist">
    <div class="agroup">${[['off', 'Off'], ['auto', 'Automatic'], ['host', 'Private DNS provider hostname']].map(([k, l]) => `<div class="aitem" data-act="dnsMode" data-a="${k}"><div>${l}</div>${mode === k ? `` : ''}<div class="val">${mode === k ? '●' : '○'}</div></div>`).join('')}</div>
    ${mode === 'host' ? `<div class="agroup"><div class="aitem" style="flex-direction:column;align-items:stretch;gap:8px"><div class="sub">Hostname</div><input id="dnsHost" value="${esc(v === 'auto' || v === 'off' ? '' : v)}" placeholder="dns.example.com" style="height:42px;border:1.5px solid #d1d1d6;border-radius:10px;padding:0 12px;font:inherit;font-size:14px;background:#fff;color:#111" data-model="dnsHost"><div class="row" style="justify-content:flex-end;gap:8px"><button class="abtn" data-act="dnsSave">Save</button></div></div></div><div class="xs" style="color:#666;padding:0 8px">Tip: family.adguard-dns.com is the hostname Focus Harbor verifies.</div>` : ''}
  </div>`; },
  overlay: () => `<div class="ahead">Display over other apps</div><div class="alist"><div class="agroup"><div class="aitem"><span class="sq" style="width:36px;height:36px;border-radius:10px;background:#405D46;color:#fff;display:flex;align-items:center;justify-content:center">${svg('shield-check', '', 'width:20px;height:20px')}</span><div>Focus Harbor<div class="sub">${S.device.displayOver ? 'Allowed to display over other apps' : 'Not allowed'}</div></div><span class="aswitch ${S.device.displayOver ? 'on' : ''}" data-act="devSwitch" data-a="displayOver"></span></div></div></div>`,
  accessibility: () => `<div class="ahead">Accessibility</div><div class="alist"><div class="agroup"><div class="aitem" style="align-items:flex-start"><div class="row" style="gap:12px;align-items:center"><span class="sq" style="width:36px;height:36px;border-radius:10px;background:#405D46;color:#fff;display:flex;align-items:center;justify-content:center">${svg('shield-check', '', 'width:20px;height:20px')}</span><div>Focus Harbor<div class="sub">${S.device.accessibility ? (S.device.accDead ? 'Service stopped by the system' : 'Service running') : 'Off'}</div></div></div><span class="aswitch ${S.device.accessibility ? 'on' : ''}" data-act="accSwitch"></span></div>
    ${S.device.accessibility ? `<div class="aitem" style="flex-direction:column;align-items:stretch;gap:8px"><div class="sub">Simulate the OEM stopping the service (battery policy) to see Protection Health react.</div><button class="abtn" data-act="devKill" ${S.device.accDead ? 'disabled' : ''}>${S.device.accDead ? 'Service already stopped' : 'Stop the service'}</button></div>` : ''}</div></div>`,
  usage: () => `<div class="ahead">Usage access</div><div class="alist"><div class="agroup"><div class="aitem"><span class="sq" style="width:36px;height:36px;border-radius:10px;background:#405D46;color:#fff;display:flex;align-items:center;justify-content:center">${svg('shield-check', '', 'width:20px;height:20px')}</span><div>Focus Harbor<div class="sub">${S.device.usageAccess ? 'Permitted' : 'Not permitted'}</div></div><span class="aswitch ${S.device.usageAccess ? 'on' : ''}" data-act="devSwitch" data-a="usageAccess"></span></div></div></div>`,
  notif: () => `<div class="ahead">Notification access</div><div class="alist"><div class="agroup"><div class="aitem"><span class="sq" style="width:36px;height:36px;border-radius:10px;background:#405D46;color:#fff;display:flex;align-items:center;justify-content:center">${svg('shield-check', '', 'width:20px;height:20px')}</span><div>Focus Harbor<div class="sub">${S.device.notifAccess ? 'Allowed' : 'Not allowed'}</div></div><span class="aswitch ${S.device.notifAccess ? 'on' : ''}" data-act="notifSwitch"></span></div></div></div>`,
  security: () => `<div class="ahead">Security &amp; privacy</div><div class="alist"><div class="agroup"><div class="aitem" data-act="android" data-a="deviceadmin"><i class="ic" data-i="shield-check"></i><div>Device admin apps<div class="sub">${S.device.deviceAdmin ? '1 active' : 'None active'}</div></div><div class="val">›</div></div><div class="aitem" data-act="screenLockToggle"><i class="ic" data-i="lock"></i><div>Screen lock<div class="sub">${S.device.screenLock === false ? 'None · no device credential or fingerprint' : 'Fingerprint + Pattern'}</div></div><div class="val">${S.device.screenLock === false ? 'Off' : 'On'}</div></div></div></div>`,
  deviceadmin: () => `<div class="ahead">Device admin apps</div><div class="alist"><div class="agroup"><div class="aitem" data-act="devAdminTap"><span class="sq" style="width:36px;height:36px;border-radius:10px;background:#405D46;color:#fff;display:flex;align-items:center;justify-content:center">${svg('shield-check', '', 'width:20px;height:20px')}</span><div>Focus Harbor<div class="sub">${S.device.deviceAdmin ? 'Active · tap to deactivate' : 'Inactive · tap to activate'}</div></div><div class="val">${S.device.deviceAdmin ? 'On' : 'Off'}</div></div></div></div>`,
  battery: () => `<div class="ahead">Battery</div><div class="alist"><div class="agroup"><div class="aitem" data-act="android" data-a="applaunch"><i class="ic" data-i="refresh-cw"></i><div>App launch management<div class="sub">Autostart · background running</div></div><div class="val">›</div></div></div>
    <div class="agroup"><div class="aitem"><span class="sq" style="width:36px;height:36px;border-radius:10px;background:#405D46;color:#fff;display:flex;align-items:center;justify-content:center">${svg('shield-check', '', 'width:20px;height:20px')}</span><div>Focus Harbor<div class="sub">${S.device.batteryOpt ? 'Unrestricted' : 'Optimized'}</div></div><div class="val">${S.device.batteryOpt ? 'Unrestricted' : 'Optimized'}</div></div>
    ${['restricted', 'optimized', 'unrestricted'].map(k => `<div class="aitem" data-act="batteryMode" data-a="${k}"><div style="text-transform:capitalize">${k}</div><div class="val">${(S.device.batteryOpt ? 'unrestricted' : 'optimized') === k ? '●' : '○'}</div></div>`).join('')}</div></div>`,
  applaunch: () => `<div class="ahead">App launch management</div><div class="alist"><div class="agroup"><div class="aitem"><span class="sq" style="width:36px;height:36px;border-radius:10px;background:#405D46;color:#fff;display:flex;align-items:center;justify-content:center">${svg('shield-check', '', 'width:20px;height:20px')}</span><div>Focus Harbor<div class="sub">Manage manually</div></div></div>
    <div class="aitem">Autostart<span class="aswitch ${S.device.autostart ? 'on' : ''}" data-act="devSwitch" data-a="autostart"></span></div>
    <div class="aitem">Secondary launch<span class="aswitch ${S.device.bgRunning ? 'on' : ''}" data-act="devSwitch" data-a="bgRunning"></span></div>
    <div class="aitem">Background running<span class="aswitch ${S.device.bgRunning ? 'on' : ''}" data-act="devSwitch" data-a="bgRunning"></span></div></div></div>`,
  about: () => `<div class="ahead">About phone</div><div class="alist"><div class="agroup"><div class="aitem"><div>Device name<div class="sub">Honor 90 (simulated)</div></div></div><div class="aitem"><div>Android version<div class="sub">14 · MagicOS 8 (simulated)</div></div></div><div class="aitem"><div>Focus Harbor<div class="sub">Prototype build · data stays in this browser</div></div></div></div><div class="agroup"><div class="aitem" data-act="devRestart"><i class="ic" data-i="refresh-cw"></i><div>Restart phone<div class="sub">Simulated power menu · a full restart clears app process state</div></div><div class="val">›</div></div></div></div>`,
};
const ANDROID_BACK = { top: null, network: 'top', dns: 'network', overlay: 'top', accessibility: 'top', usage: 'top', notif: 'top', security: 'top', deviceadmin: 'security', battery: 'top', applaunch: 'battery', about: 'top' };
DeviceViews.android = (p) => {
  const page = p.page || DEV.page || 'top'; DEV.page = page;
  const back = ANDROID_BACK[page];
  return `<div class="android"><div class="ahead" style="display:flex;align-items:center;gap:10px">${back ? `<button class="abtn" data-act="android" data-a="${back}" style="padding:6px 8px">${svg('arrow-left', '', 'width:20px;height:20px')}</button>` : ''}<span>${page === 'top' ? 'Settings' : ''}</span></div><div class="alist">${(ANDROID_PAGES[page] || ANDROID_PAGES.top)()}</div><div class="abar"><span data-act="back">◁</span><span data-act="back">○</span><span data-act="back">□</span></div></div>`;
};
function androidSet(key, val) {
  const prev = S.device[key]; S.device[key] = val; save();
  if (key === 'accessibility' || key === 'displayOver' || key === 'dns') protectionCheck();
  render();
}

/* ---------- Fake apps ---------- */
/* v109 (D-109): YouTube's comments panel in the simulated app — shown when Reels & Shorts → YouTube → Comments off is NOT on; with it on, the Comments button opens the block card instead (actions.js ytComments) */
const YT_COMMENTS = [['rifa.codes', 'This chapter finally makes sense 🙏'], ['nabila_reads', 'Watching at 2x before the exam 😅'], ['dhaka.frames', 'Timestamps would help a lot']].map(([n, c], i) => `<div class="post"><div class="who"><span class="av" style="width:28px;height:28px;border-radius:50%;background:linear-gradient(135deg,#78947B,#B58B70)"></span>${n}<span style="margin-left:auto;font-weight:400;opacity:.6">•••</span></div><p><b>${n}</b> ${c}</p><p style="opacity:.55;font-size:11.5px">${['2h', '5h', '1d'][i]} · ${[48, 201, 12][i]} likes · Reply</p></div>`).join('');
const CAPTIONS = ['Golden hour from the roof ☀️', 'New café in Dhanmondi — thread 🧵', 'Study vlog day 12 📚', 'POV: you finally finished the chapter', 'Sunday biryani hit different', 'Mindful minute 🌿', 'Which one are you this exam season? 😅', 'Little things, Dhaka edition 🌧️'];
function post(i, dark, video) { return `<div class="post${dark ? ' dark' : ''}"><div class="who"><span class="av" style="width:28px;height:28px;border-radius:50%;background:linear-gradient(135deg,#78947B,#B58B70)"></span>${['rifa.codes', 'tanvir.edits', 'nabila_reads', 'dhaka.frames', 'sadia.sketches'][i % 5]}<span style="margin-left:auto;font-weight:400;opacity:.6">•••</span></div><div class="ph">${video ? '▶ ' + (12 + (i * 7) % 48) + ' s' : 'photo'}</div><p><b>${['rifa.codes', 'tanvir.edits', 'nabila_reads', 'dhaka.frames', 'sadia.sketches'][i % 5]}</b> ${CAPTIONS[i % CAPTIONS.length]}</p><p style="opacity:.55;font-size:11.5px">${['2h', '5h', '1d', '3d'][i % 4]} · ${['12 likes', '48 likes', '201 likes', '1.2K likes'][i % 4]} · tap ▾ to scroll</p></div>`; }
function feedHtml(n, dark, video) { return Array.from({ length: n }, (_, i) => post(i, dark, video)).join(''); }
function surface(app, key, label) { return S.reels[key] ? reelsAttempt(app, label) : true; }
function openSurface(app, key, label) { if (surface(app, key, label)) { DEV.tab = key; render(); } }
DeviceViews.app = (p) => {
  const id = p.id || DEV.app; const a = APPS[id]; if (!a) return DeviceViews.launcher();
  const dark = id === 'tiktok' || id === 'youtube';
  const tabs = { instagram: [['home', 'home'], ['search', 'search'], ['ig_reels', 'tv-minimal-play'], ['ig_stories', 'circle'], ['user', 'user']], facebook: [['home', 'home'], ['fb_short', 'tv-minimal-play'], ['fb_full', 'youtube'], ['fb_stories', 'circle'], ['menu', 'menu']], fblite: [['home', 'home'], ['fbl_short', 'tv-minimal-play'], ['fbl_full', 'youtube'], ['menu', 'menu']], youtube: [['home', 'house'], ['yt_shorts', 'tv-minimal-play'], ['subs', 'plus'], ['you', 'user']], x: [['home', 'house'], ['search', 'search'], ['notif', 'bell'], ['dm', 'mail']], reddit: [['home', 'house'], ['popular', 'flame'], ['inbox', 'mail'], ['me', 'user']], linkedin: [['home', 'house'], ['mynet', 'users'], ['jobs', 'briefcase'], ['notif', 'bell']], snapchat: [['chat', 'message-circle'], ['camera', 'camera'], ['spot', 'play']] };
  const reelKeys = { ig_reels: 'Instagram Reels', yt_shorts: 'YouTube Shorts', fb_short: 'Facebook Reels & short videos', fb_full: 'Facebook full-length videos', fbl_short: 'Facebook Lite Reels & short videos', fbl_full: 'Facebook Lite full-length videos', ig_stories: 'Instagram Stories', fb_stories: 'Facebook Stories' };
  const TABN = { home: a.name, search: 'Search', user: 'You', menu: 'Menu', subs: 'Subscriptions', you: 'You', notif: 'Notifications', dm: 'Messages', popular: 'Popular', inbox: 'Inbox', me: 'Me', mynet: 'My Network', jobs: 'Jobs', chat: 'Chat', camera: 'Camera', spot: 'Spotlight', ig_reels: 'Reels', ig_stories: 'Stories', fb_short: 'Reels', fb_full: 'Videos', fb_stories: 'Stories', fbl_short: 'Reels', fbl_full: 'Videos', yt_shorts: 'Shorts' };
  let body = '';
  if (id === 'tiktok') body = `<div class="tk">${feedHtml(3, true, true)}</div>`;
  else if (id === 'browser') {
    const url = DEV.url; let page = '';
    if (!url) page = `<div class="page"><h4>Where to?</h4><p>Try a distracting site from your list, a normal site, or the demo adult domain. Blocked sites redirect in place; adult domains are stopped at the DNS level when Private DNS is set.</p><div class="row" style="flex-wrap:wrap;gap:6px;margin-top:10px">${['example.com', 'hadithbd.com', ...S.websites.list, 'example-adult.com'].map(u => `<span class="chip" data-act="browse" data-a="${esc(u)}" style="border-color:#ddd">${esc(u)}${u === 'example-adult.com' ? ' (demo)' : ''}</span>`).join('')}</div></div>`;
    else if (enforced() && S.websites.list.some(w => url.includes(w))) { bumpBlocked('websites'); page = `<div class="page blocked"><h4>${t('Redirected in place', 'পেজ বদলে দেওয়া হয়েছে')}</h4><p>${esc(url)} ${t('is on your blocked list. The browser stays open — this tab now shows your redirect site instead.', 'আপনার ব্লক তালিকায় আছে। ব্রাউজার খোলা থাকে — এই ট্যাবে এখন আপনার রিডাইরেক্ট সাইট দেখাচ্ছে।')}</p><hr style="border:none;border-top:1px solid #ddd;margin:12px 0"><h4>${esc(S.websites.redirect.replace(/^https?:\/\//, '').replace(/\/$/, ''))}</h4><p>${t('A page from your redirect site would load here.', 'আপনার রিডাইরেক্ট সাইটের একটি পেজ এখানে লোড হতো।')}</p></div>`; DEV.url = S.websites.redirect; }
    else if (ADULT_DEMO.some(w => url.includes(w))) { if (dnsOk()) page = `<div class="page blocked"><h4>${t('This site can\'t be reached', 'সাইটটি খোলা যাচ্ছে না')}</h4><p>${esc(url)} ${t('is blocked by AdGuard Family DNS (Private DNS). Nothing was loaded — the request never left your phone with a result.', 'AdGuard Family DNS (Private DNS) এই সাইট ব্লক করেছে। কিছুই লোড হয়নি।')}</p></div>`; else if (S.nsfw.enabled && S.nsfw.apps.browser) page = S.nsfw.mode === 'exit' ? `<div class="page blocked"><h4>${t('Closed immediately', 'সঙ্গে সঙ্গে বন্ধ করা হয়েছে')}</h4><p>${t('On-device detection flagged this page. Focus Harbor exited it.', 'ফোনেই করা পরীক্ষায় এই পেজ ধরা পড়েছে। Focus Harbor এটি বন্ধ করে দিয়েছে।')}</p></div>` : `<div class="page"><h4>${esc(url)}</h4><div class="ph" style="height:160px;border-radius:10px;background:linear-gradient(135deg,#cfd8cf,#9fb3a3);display:flex;align-items:center;justify-content:center;filter:blur(14px);font-size:12px;color:rgba(0,0,0,.4)">image</div><p style="margin-top:10px">${t('Blurred by on-device detection · tap to reveal', 'ফোনেই করা পরীক্ষায় ঝাপসা করা হয়েছে · দেখতে ট্যাপ করুন')}</p></div>`; else page = `<div class="page"><h4>${esc(url)}</h4><p>${t('Loads normally — nothing blocks this site.', 'স্বাভাবিকভাবে লোড হয় — এই সাইট কিছুই ব্লক করে না।')}</p></div>`; }
    else page = `<div class="page"><h4>${esc(url.replace(/^https?:\/\//, '').replace(/\/$/, ''))}</h4><p>${t('Loads normally — nothing blocks this site.', 'স্বাভাবিকভাবে লোড হয় — এই সাইট কিছুই ব্লক করে না।')}</p></div>`;
    body = `<div class="addr"><div class="url">${url ? svg('lock', 'sm') + esc(url) : svg('search', 'sm') + t('Search or type URL', 'খুঁজুন বা URL লিখুন')}</div><button class="abtn" data-act="urlPick" style="padding:6px 10px">${t('URL', 'URL')}</button></div><div class="fbody" style="padding-top:4px">${page}</div>`;
  } else if (id === 'calculator') {
    body = `<div class="calc"><div class="expr nums" id="calcExpr">${esc(DEV.calc)}</div><div class="cgrid">${['C', '(', ')', '÷', '7', '8', '9', '×', '4', '5', '6', '−', '1', '2', '3', '+', '±', '0', '.', '='].map(k => `<button class="ck ${k === '=' ? 'eq' : ''}" data-act="calcKey" data-a="${k}">${k}</button>`).join('')}</div></div>`;
  } else if (id === 'notion') {
    body = `<div class="fbody" style="padding-top:60px"><div class="post" style="background:#fff;border:1px solid #eee"><b>Physics · Ch. 4 notes</b><p>Newton's laws — problems 1–10 done ✅</p></div><div class="post" style="background:#fff;border:1px solid #eee"><b>Weekly plan</b><p>Sat–Wed 9–11 PM: Exam Prep block</p></div></div>`;
  } else if (id === 'ludo') { body = `<div class="fbody" style="padding-top:80px;text-align:center"><div class="ph" style="height:200px;background:linear-gradient(135deg,#8E44AD,#344139);color:#fff">Ludo King · Play</div><button class="bigbtn" style="justify-content:center">▶ Play</button></div>`; }
  else if (isSystemApp(id)) { body = sysAppBody(id); } /* v101 (D-101) */
  else {
    const tb = tabs[id] || [['home', 'house']];
    const cur = DEV.tab; const label = TABN[cur] || a.name;
    let content = '';
    if (cur === 'ig_reels' || cur === 'yt_shorts' || cur === 'fb_short' || cur === 'fbl_short') content = `<div class="ph" style="height:360px;margin:10px 0">${label} · vertical feed</div>`;
    else if (cur === 'fb_full' || cur === 'fbl_full') content = feedHtml(3, dark, true);
    else if (cur === 'ig_stories' || cur === 'fb_stories') content = `<div class="row" style="gap:10px;overflow:auto;padding:10px 0">${Array.from({ length: 6 }, (_, i) => `<div style="width:64px;height:96px;border-radius:12px;background:linear-gradient(135deg,#cfd8cf,#9fb3a3);flex:none"></div>`).join('')}</div>`;
    else content = feedHtml(4, dark, id === 'youtube' || id === 'facebook');
    const cmtBtn = id === 'youtube' ? `<button class="abtn" data-act="ytComments" title="${t('Comments', 'কমেন্ট')}" aria-label="${t('Comments', 'কমেন্ট')}">${svg('message', '', 'width:18px;height:18px')}</button>` : ''; /* v109 (D-109): the Comments button on the fake YouTube */
    body = `<div class="fhead"><span style="font-size:17px;letter-spacing:-.3px">${a.name}</span><span style="margin-left:auto;opacity:.85;display:flex;align-items:center;gap:10px">${cmtBtn}${svg('heart', '', 'width:20px;height:20px')}</span></div><div class="fbody" id="fakeFeed" data-feed="${id}">${content}${id === 'youtube' && DEV.ytComments ? YT_COMMENTS : ''}</div><div class="fbottom">${tb.map(([k, i]) => `<button class="ftab ${cur === k ? 'on' : ''}" data-act="fakeTab" data-a="${k}" style="background:none;border:none;color:inherit;opacity:${cur === k ? 1 : .55};padding:6px;cursor:pointer">${svg(i, '', 'width:22px;height:22px')}</button>`).join('')}</div>`;
  }
  const social = !(id === 'browser' || id === 'calculator' || id === 'notion' || id === 'ludo') && !isSystemApp(id);
  const xbtn = social || id === 'browser' || isSystemApp(id) ? `<button class="xbtn" data-act="goHome" title="${t('Close app', 'অ্যাপ বন্ধ')}">${svg('x')}</button>` : '';
  return `<div class="fakeapp${dark ? ' dark' : ''}">${body}${xbtn}${social ? `<button class="swipebtn" data-act="swipe" title="${t('Swipe (scroll)', 'সোয়াইপ (স্ক্রল)')}">▾</button>` : ''}</div>`;
};

