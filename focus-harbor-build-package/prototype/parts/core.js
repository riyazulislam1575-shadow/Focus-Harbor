/* =================== Focus Harbor — working prototype ===================
   Docs: 01_PRD / 02_AppFlow / 03_UI_Spec / 04_TRD / 05_Schema / 06_Plan / 07_BugFixes
   Local-first: everything lives in localStorage. Android-side behaviour is simulated. */

const t = (en, bn) => (langNow() === 'bn' && bn) ? bn : en;
const $ = s => document.querySelector(s);
const $$ = s => Array.from(document.querySelectorAll(s));
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const svgRaw = n => `<svg viewBox="0 0 24 24" aria-hidden="true">${ICONS[n] || ''}</svg>`;
/* every icon carries .ic so the stroke/size rules apply: svg(name, cls, style) */
const svg = (n, cls = '', style = '') => `<svg class="ic ${cls}" viewBox="0 0 24 24" aria-hidden="true"${style ? ` style="${style}"` : ''}>${ICONS[n] || ''}</svg>`;
const ic = (n, cls = '', style = '') => `<i class="ic ${cls}"${style ? ` style="${style}"` : ''}>${svgRaw(n)}</i>`;
const uid = () => Math.random().toString(36).slice(2, 9);
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const pad = n => String(n).padStart(2, '0');
const now = () => Date.now();
const DAYN = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
const DAYN_BN = ['রবিবার', 'সোমবার', 'মঙ্গলবার', 'বুধবার', 'বৃহস্পতিবার', 'শুক্রবার', 'শনিবার'];
const DAY1 = ['S', 'M', 'T', 'W', 'T', 'F', 'S'];
function fmtDur(sec) { sec = Math.max(0, Math.round(sec)); const h = Math.floor(sec / 3600), m = Math.floor((sec % 3600) / 60), s = sec % 60; if (h) return `${h}h ${pad(m)}m`; if (m) return `${m}m ${pad(s)}s`; return `${s}s`; }
function fmtHM(sec) { const h = Math.floor(sec / 3600), m = Math.round((sec % 3600) / 60); if (h && m) return `${h}h ${m}m`; if (h) return `${h}h`; return `${m}m`; }
function fmtClock(sec) { sec = Math.max(0, Math.ceil(sec)); const h = Math.floor(sec / 3600); return h ? `${h}:${pad(Math.floor(sec / 60) % 60)}:${pad(sec % 60)}` : `${pad(Math.floor(sec / 60))}:${pad(sec % 60)}`; }
const fmtCs = s => `${pad(Math.floor(s / 60))}:${pad(Math.floor(s % 60))}.${pad(Math.floor((s % 1) * 100))}`; /* v79 (D-074): mm:ss.cc as plain text (lap chips, the laps sheet) */
const timerSecs = () => (UI.timerMin ? UI.timerMin * 60 : (UI.timerSet || 600));
let _flipDy; function flipDy() { /* v81 (D-076): how far (em) the flip digits must move down to sit exactly on the split line in THIS browser's font — the line box is centred, but the glyph's ink centre sits (ascent − descent)/2 − ink/2 off it, which differs per font (0.1em on some fallbacks); measured once with canvas (a real canvas only — jsdom has none → 0) */ if (_flipDy !== undefined) return _flipDy; _flipDy = 0; try { const PR = window.HTMLCanvasElement && HTMLCanvasElement.prototype; if (!PR || !/\[native code\]/.test(String(PR.getContext))) return _flipDy; const c = document.createElement('canvas').getContext('2d'); if (!c) return _flipDy; c.font = '800 100px ' + (getComputedStyle(document.body).fontFamily || 'sans-serif'); const m = c.measureText('0'); const a = m.fontBoundingBoxAscent, d = m.fontBoundingBoxDescent; if (!(a > 0) || !(d >= 0)) return _flipDy; const half = ((m.actualBoundingBoxAscent || 72) - (m.actualBoundingBoxDescent || 0)) / 2; const dy = +((half - (a - d) / 2) / 100).toFixed(4); return (_flipDy = (Number.isFinite(dy) && Math.abs(dy) < 0.5 ? dy : 0)); /* v82 (D-077): a browser without fontBoundingBox* (older Safari) or an odd font gives NaN/nonsense → 0, never a broken transform */ } catch (e) { return _flipDy; } } /* v79 (D-074): the timer's chosen length in seconds — a custom value in minutes (UI.timerMin, the inline stepper) wins over the preset (UI.timerSet) */
const CLOCK_STYLES = { clock: ['digital', 'analog', 'flip'], timer: ['digital', 'ring', 'flip'], stopwatch: ['digital', 'analog', 'flip'] }; /* v76 (D-071) · v77 (D-072): the style cycle of each Clock-screen mode — long-press on the face, or Clock settings */
const clockStyleNow = m => m === 'timer' ? (S.clock.timer || 'ring') : m === 'stopwatch' ? (S.clock.stopwatch || 'digital') : (S.clock.style || 'digital');
function fmtTime(ts) { return new Date(ts).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }); }
function todayKey(d = new Date()) { return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; }
function studyDayKey(d = new Date()) { return todayKey(new Date(d.getTime() - 4 * 3600e3)); }
const hmToMin = hm => { const [h, m] = hm.split(':').map(Number); return h * 60 + m; };
const minToHM = m => `${pad(Math.floor(m / 60) % 24)}:${pad(Math.floor(m % 60))}`;
const dayName = d => langNow() === 'bn' ? DAYN_BN[d] : DAYN[d];

/* ---------- Simulated installed apps ---------- */
const APPS = {
  instagram: { name: 'Instagram', color: '#E1306C', abbr: 'IG', cat: 'social' },
  facebook: { name: 'Facebook', color: '#1877F2', abbr: 'f', cat: 'social' },
  fblite: { name: 'Facebook Lite', color: '#6FA8C9', abbr: 'f', cat: 'social' },
  youtube: { name: 'YouTube', color: '#FF0000', abbr: '▶', cat: 'video' },
  tiktok: { name: 'TikTok', color: '#111111', abbr: 'tt', cat: 'video' },
  x: { name: 'X', color: '#1D9BF0', abbr: 'X', cat: 'social' },
  reddit: { name: 'Reddit', color: '#FF4500', abbr: 'r', cat: 'social' },
  linkedin: { name: 'LinkedIn', color: '#0A66C2', abbr: 'in', cat: 'social' },
  snapchat: { name: 'Snapchat', color: '#F5C400', abbr: 'S', cat: 'social' },
  whatsapp: { name: 'WhatsApp', color: '#25D366', abbr: 'Wa', cat: 'msg' },
  browser: { name: 'Browser', color: '#5A6B5E', abbr: 'W', cat: 'tool' },
  calculator: { name: 'Calculator', color: '#344139', abbr: 'C', cat: 'tool' },
  notion: { name: 'Notion', color: '#111111', abbr: 'N', cat: 'tool' },
  gmail: { name: 'Gmail', color: '#EA4335', abbr: 'Gm', cat: 'msg' },
  ludo: { name: 'Ludo King', color: '#8E44AD', abbr: 'L', cat: 'game' },
  phone: { name: 'Phone', color: '#2F7A5A', abbr: 'P', cat: 'system' }, contacts: { name: 'Contacts', color: '#3B6EA5', abbr: 'C', cat: 'system' }, messages: { name: 'Messages', color: '#4C8DD1', abbr: 'M', cat: 'system' }, camera: { name: 'Camera', color: '#555E6B', abbr: 'Cam', cat: 'system' }, /* v101 (D-101): the phone's own dialer / contacts / messages / camera — simulated, and NEVER blocked */
};
/* v101 (D-101, standing rule): the default dialer, contacts, messages and camera are never blocked by anything — not selectable in any blocker list, and blockingAllowed() lets them through first */
const SYSTEM_APPS = ['phone', 'contacts', 'messages', 'camera'];
const SYS_ICON = { phone: 'phone', contacts: 'users', messages: 'message', camera: 'camera' };
const isSystemApp = id => SYSTEM_APPS.includes(id);
const BLOCKABLE_APPS = Object.keys(APPS).filter(id => !isSystemApp(id));
const SOCIAL = ['instagram', 'facebook', 'fblite', 'x', 'reddit', 'linkedin', 'snapchat'];
const VIDEO = ['youtube', 'tiktok'];
const PROFILE_APPS = { student: [...SOCIAL, ...VIDEO, 'ludo'], productivity: [...SOCIAL, ...VIDEO], night: [...SOCIAL, ...VIDEO, 'ludo', 'whatsapp', 'browser'], custom: [] };
const PROFILES = [['student', 'Student Focus', 'graduation-cap'], ['productivity', 'Productivity', 'briefcase'], ['night', 'Night Detox', 'moon'], ['custom', 'Custom', 'sliders']];
/* v85 (D-080): a Focus Profile IS the schedule — name + time + Active Days + the apps it blocks (stored in S.schedules; the UI says "profile"). The three that come with the app are FIXED: their names stay and they can't be deleted, but their time, days and apps can be changed. Profiles the user creates can be deleted. v84's separate "user profiles" (S.profiles) are superseded and gone. */
const FIXED_PROFILES = [['pf-student', 'Student Focus', 'student', '21:00', '23:00', [6, 0, 1, 2, 3]], ['pf-productivity', 'Productivity', 'productivity', '09:00', '17:00', [1, 2, 3, 4, 5]], ['pf-night', 'Night Detox', 'night', '23:30', '06:00', [0, 1, 2, 3, 4, 5, 6]]]; /* id · name (fixed) · app template · default start · end · days — the defaults; everything but the name is editable; they arrive switched off */
const isFixedProfile = id => FIXED_PROFILES.some(p => p[0] === id);
const profileApps = sc => sc.profile === 'custom' ? (sc.customApps || []) : (PROFILE_APPS[sc.profile] || []); /* the apps a profile blocks */
function ensureFixedProfiles() { let changed = false; for (const [id, name, tpl, start, end, days] of FIXED_PROFILES) { let p = S.schedules.find(x => x.id === id); if (!p) { p = { id, fixed: true, name, type: 'regular', start, end, days: [...days], day: todayKey(), profile: tpl, customApps: [], enabled: false }; S.schedules.push(p); changed = true; } /* switched off until the user turns them on — three wide windows blocking by default would break the rest of the prototype's demos */ if (!p.fixed) { p.fixed = true; changed = true; } if (p.name !== name) { p.name = name; changed = true; } } if (!S.meta.v85profiles) { const dup = S.schedules.filter(x => !x.fixed && x.profile === 'night' && x.name === 'Night Detox'); if (dup.length) { S.schedules = S.schedules.filter(x => !dup.includes(x)); changed = true; } S.meta.v85profiles = true; changed = true; } return changed; } /* the three are always there; once: the prototype's old demo "Night Detox" schedule (seeded before v85) is dropped because the fixed Night Detox takes its place */
const profileList = () => [...FIXED_PROFILES.map(f => S.schedules.find(x => x.id === f[0])).filter(Boolean), ...S.schedules.filter(x => !isFixedProfile(x.id))]; /* display order: the three fixed first, then the user's own */


const REELS_SURFACES = [
  ['ig_reels', 'Instagram Reels', 'instagram', 0], ['yt_shorts', 'YouTube Shorts', 'youtube', 0],
  ['fb_short', 'Facebook Reels & short videos (<3 min)', 'facebook', 1], ['fb_full', 'Facebook full-length videos', 'facebook', 0],
  ['fbl_short', 'Facebook Lite Reels & short videos (<3 min)', 'fblite', 1], ['fbl_full', 'Facebook Lite full-length videos', 'fblite', 0],
  ['tiktok_full', 'TikTok (full app block)', 'tiktok', 0], ['ig_stories', 'Instagram Stories', 'instagram', 0], ['fb_stories', 'Facebook Stories', 'facebook', 0],
];
const ADULT_DEMO = ['example-adult.com', 'adult.example', 'nsfw.example'];

/* ---------- State ---------- */
const KEY = 'focus-harbor-v3';
const DEFAULTS = {
  v: 3, lang: 'en', theme: 'light', splashAnim: true, // D-007: boot-splash animation (05_Schema AppPreferences.splashAnimationEnabled)
  boot: { firstDone: false }, // D-007/D-009: the first launch after install always plays the scene — once (AppPreferences.firstBootDone)
  tools: { strictFocus: false, keepout: [], safety: { on: false, until: null, apps: ['instagram', 'facebook', 'fblite', 'youtube', 'tiktok', 'x', 'reddit', 'linkedin', 'snapchat'], lockphone: { on: false, until: null, apps: [], startedAt: null } } /* v101 (D-101): Lock My Phone state */, honesty: { on: false, freq: 'always', apps: ['instagram', 'facebook', 'youtube', 'tiktok', 'x', 'reddit'], day: null, n: 0, last: {}, seconds: 5, after: 'question', text: '', opens: {}, pauses: 0, pausedMs: 0 }, panic: { calmSeconds: 60, blockMinutes: 10, lastAt: null } }, // D-015 focus tools (05_Schema §2.1 strictFocusDefault / keepMeOutJson / safetyModeJson / honestyReminderJson / panicModeJson). D-013: tutorialRead removed.
  setup: { step: 1, batteryAck: false, done: false },
  device: { dns: 'auto', displayOver: false, accessibility: false, accDead: false, usageAccess: false, notifAccess: false, notifPermission: false, deviceAdmin: false, batteryOpt: false, autostart: false, bgRunning: false, oem: 'Honor', screenLock: true },
  protection: false, tamper: null,
  pin: { hash: null, fingerprint: true, retry: 0, lockUntil: null },
  pause: { dailyMin: 30, resetTime: '00:00', remainingSec: 1800, grant1Used: false, grant2Used: false, lastResetDay: null, until: 0, pausedFor: 0, history: [], active: [] },
  reels: { ig_reels: true, yt_shorts: true, fb_short: true, fb_full: false, fbl_short: true, fbl_full: false, tiktok_full: true, ig_stories: false, fb_stories: false, yt_comments: false } /* v109 (D-109): YouTube Comments off — optional, off by default like the other optional surfaces */,
  apps: {}, whitelist: ['gmail', 'notion'],
  websites: { list: ['reddit.com', 'twitter.com'], redirect: 'https://www.hadithbd.com/' },
  schedules: [],
  mindful: { enabled: false, count: 3, duration: 15, apps: { instagram: true, facebook: true, x: true, tiktok: true, reddit: true, linkedin: true, snapchat: true } },
  nsfw: { enabled: true, mode: 'blur', freq: 'balanced', browser: true, apps: { facebook: true, instagram: true, youtube: true } },
  notif: { duringFocus: true, apps: { reddit: true, x: true }, own: { focus: { sound: true, vibe: true }, study: { sound: true, vibe: true }, timer: { sound: true, vibe: true } } },
  study: { goalMin: 240, /* v93 (D-092): 4 h */ subjects: [{ id: 'ph', name: 'Physics', color: '#405D46' }, { id: 'ma', name: 'Math', color: '#78947B' }, { id: 'ch', name: 'Chemistry', color: '#B58B70' }], sessions: [], todos: [{ id: 't1', text: 'Ch. 4 problems 1–10', done: true }, { id: 't2', text: 'Revise thermodynamics notes', done: false }], allowed: ['calculator', 'notion'], pomo: { focus: 25, short: 5, long: 15, every: 4 }, breaks: [] },
  pomodoro: null, pomodoroLog: [],
  wave: { active: {}, loved: [], master: 80, playing: false, preset: null, mix: false, editing: null, shuffle: false, mixes: [], quran: { surah: 67, reciter: 'alafasy', pos: {}, playing: false, pct: 0, loaded: false, src: 'stream' }, myVol: 80, crossfade: true, myRecent: { files: [], folders: [] } }, /* v95 (D-094): My Audio → Recent — the last 10 audios + 3 folders (names + times; File objects live for the session) */
  clock: { style: 'digital', timer: 'ring', stopwatch: 'digital' }, timer: null, stopwatch: null, /* v77 (D-072): each Clock-screen mode keeps its own style — the Clock (digital | analog | flip), the Timer (ring | digital | flip), the Stopwatch (digital | analog | flip) */
  calm: { thought: true, worry: true, worryTime: '18:00', worryDur: 15, worryReminder: true, journal: [], worries: [] },
  commitment: { uninstall: false, mode: false },
  dashboard: { hero: true, top: 'hero', greet: { text: '', name: '' } /* v96 (D-095): an empty name = the preset "Guest" / "অতিথি" by language (was the fixed রফিক) */, qa: ['schedule', 'reels', 'clock', 'appblocker', 'calm', 'tutorial'] }, /* v54 (D-053): top = what Home shows under the header — 'hero' (the stat row) or 'greet'; greet = the greeting line + the user's name (empty text = the default line by language) */
  usage: {}, usageHourly: {}, blocked: {}, saved: {}, notifSilenced: {}, focusDays: [],
  meta: { firstRun: now(), warned: {} },
};
function merge(a, b) { if (!b || typeof b !== 'object') return a; for (const k in b) { if (b[k] && typeof b[k] === 'object' && !Array.isArray(b[k]) && a[k] && typeof a[k] === 'object' && !Array.isArray(a[k])) merge(a[k], b[k]); else a[k] = b[k]; } return a; }
const clone = o => (typeof structuredClone === 'function') ? structuredClone(o) : JSON.parse(JSON.stringify(o));
const QA_DEFAULT = ['schedule', 'reels', 'clock', 'appblocker', 'calm', 'tutorial']; /* v96 (D-095): the six Quick Access cards — always ALL on Home; only the order can change (the hide toggle is gone) */
function normaliseQa() { const d = S.dashboard; if (!d) return; const cur = (Array.isArray(d.qa) ? d.qa : []).filter(k => QA_DEFAULT.includes(k)); const seen = new Set(cur); d.qa = cur.concat(QA_DEFAULT.filter(k => !seen.has(k))); } /* keeps the stored order, drops unknown keys, brings back any card a pre-v96 state had hidden */
function migrateDashboard96() { /* v96 (D-095), once per stored state: the greeting name — the old fixed default রফিক becomes the empty preset (a typed name is never touched); Quick Access — hidden cards come back */ const G = S.dashboard && S.dashboard.greet; if (G && !S.meta.guestName96 && (G.name || '').trim() === 'রফিক') G.name = ''; if (S.meta) S.meta.guestName96 = true; normaliseQa(); }
function load() { try { const raw = localStorage.getItem(KEY); if (raw) return merge(clone(DEFAULTS), JSON.parse(raw)); } catch (e) { console.warn('state load failed, using defaults', e); } return clone(DEFAULTS); }
let S = load();
(function migrateFirstBoot() { // v14 (D-009): a stored state from before this field existed has already booted → not a first boot
  try { const raw = localStorage.getItem(KEY); if (raw && !('boot' in JSON.parse(raw))) S.boot = { firstDone: true }; } catch (e) {}
})();
(function migratePause() { // pre-2026-12-01 pause state → PauseLog shape (05_Schema.md §2.10)
  const P = S.pause; if (!P) return;
  if (P.usedMin !== undefined || P.date !== undefined) {
    P.history = (P.history || []).map(h => ({ id: uid(), durationMinutes: h.min || 0, actualUsedSeconds: (h.min || 0) * 60, scopeDescription: h.label || 'Protection pause', sourceAction: 'protection_pause', drawnFrom: 'shared_pool', target: null, startedAt: h.at || now(), endedAt: h.at || now() }));
    P.remainingSec = Math.max(0, (P.dailyMin || 30) * 60 - (P.usedMin || 0) * 60); if (P.date && (P.resetTime || '00:00') === '00:00') P.lastResetDay = P.date; // keep today's usage across the upgrade
    delete P.usedMin; delete P.date;
  }
  if (!Array.isArray(P.active)) P.active = [];
})();
migrateDashboard96(); /* v96 (D-095) — runs once at boot, after the state is loaded */
let saveT = null;
function save() { clearTimeout(saveT); saveT = setTimeout(() => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch (e) { } }, 120); }
const UI = { modal: null, sheet: null, pin: { purpose: 'unlock', entry: '', err: '', app: null }, review: { subject: null }, notifSim: true, lastRoute: null, dlg: null };

/* ---------- Router ---------- */
const TAB_FOR = { home: 'home', focus: 'focus', study: 'study', wave: 'wave', settings: 'settings', manual: 'study', studysettings: 'study', schedule: 'home', reels: 'home', appblocker: 'home', websites: 'home', whitelist: 'home', pause: 'home', calm: 'home', breathe: 'home', mindfulpause: 'home', grounding: 'home', braindump: 'home', thoughts: 'home', worrytime: 'home', calmsettings: 'home', clock: 'home', reports: 'home', setup: 'home', health: 'focus', mindful: 'focus', notifications: 'settings', permissions: 'settings', appearance: 'settings', commitment: 'settings', dashboard: 'home', nsfw: 'settings', datastorage: 'settings', privacy: 'settings' } /* v109 (D-109): Data & Storage + Privacy Policy live under the Settings tab */;
const IMMERSIVE = { clock: 1, session: 1 };
const NO_ISLAND = { session: 1 }; /* v97 (D-096) → v98 (D-098): only the session full screen shows no player bar — it has the calm-sound icon instead; the Study tab, Manual Log and Study settings keep the island like every other screen (the human, 2026-12-05) */
const ROTATABLE = { session: 1, clock: 1 }; /* v82 (D-077): autoLand — on a real phone (touch, no fine pointer) held sideways the mock IS the phone, so the two rotatable screens go landscape by themselves, no rotate tap needed */ const autoLand = () => ROTATABLE[R.name] && !!window.matchMedia && matchMedia('(pointer: coarse) and (orientation: landscape)').matches; /* v75 (D-070): the phone rotates only on these two screens; leaving them turns it back (onRoute) */ /* v73 (D-068): the Study session screen is full-screen like the Clock */
const DEVICE_ROUTES = { launcher: 1, android: 1, app: 1 };
let R = { name: 'home', params: {} }, STACK = [{ name: 'home', params: {} }];
function go(name, params = {}) { R = { name, params }; STACK.push(R); if (STACK.length > 40) STACK.shift(); onRoute(); }
function replace(name, params = {}) { R = { name, params }; STACK[STACK.length - 1] = R; onRoute(); }
function back() { if (UI.modal === 'pinset' && UI.pinset && UI.pinset.mode === 'recovery') return; if (STACK.length > 1) STACK.pop(); else STACK = [{ name: 'home', params: {} }]; R = STACK[STACK.length - 1]; onRoute(); }
function tab(name) { STACK = [{ name, params: {} }]; R = STACK[0]; onRoute(); }
function onRoute() { if (UI.landscape && !ROTATABLE[R.name]) UI.landscape = false; /* v75 (D-070): rotation is allowed on the session screen and the Clock only */ if (S.pomodoro && S.pomodoro.demo && !DEVICE_ROUTES[R.name]) { S.pomodoro = null; save(); toast(t('Strict Focus demo session ended', 'স্ট্রিক্ট ফোকাস ডেমো সেশন শেষ')); } /* v46 (D-045): the 1-minute try-out session lives only while the user is outside the app — coming back (Back to the session, the Focus Harbor icon, any tab) ends it, so Study Mode never shows a countdown nobody started */ UI.modal = null; UI.sheet = null; UI.ts = null; UI.fp = null; /* v100 (D-100): the timer sheet / bypass sheet close with the route */ UI.waveMixer = false; /* v28 (D-027): the floating mixer closes on navigation */ UI.recErr = false; UI.recTry = false; UI.waveQ = ''; hideBlock(); if (typeof lockphoneGuard === 'function') lockphoneGuard(); /* v102 (D-102): while the phone is locked no device screen is reachable — the launcher, Android settings, a closed app: the lock screen comes back */ if (R.name === 'clock') { UI.clockHide = true; UI.timerDone = false; } if (R.name === 'setup') setTimeout(() => { if (R.name === 'setup') render(); }, 1300); render(); const a = $('#app'); if (a) a.scrollTop = 0; }

/* v57 (D-056): Home is a fixed screen. #app is overflow:hidden on Home (see CSS), so nothing can scroll; the flexible gaps normally take the slack. v91 (D-090): the body is never zoomed down any more (the human asked for the auto-zoom to go) — instead the few lines that could wrap are fitted after every render: the status row and the Protection subtitle keep one line (their type shrinks in ½ px steps, floors 10.5 / 11.5 px), and a Quick Access card whose title needs two lines (Bengali on a wider font) gets .t2, so its description shows one line and the row keeps the English height. Only if the content is nevertheless taller than the display does Home scroll (.home-over) rather than clip */
function fitHome() {
  const appEl = $('#app'); const body = appEl && appEl.querySelector('.body.home'); if (!body) return;
  body.style.zoom = ''; body.style.minHeight = '';
  const lines = el => el.offsetHeight > (parseFloat(getComputedStyle(el).lineHeight) || 17) * 1.5;
  const fitLine = (el, floor) => { if (!el) return; el.style.fontSize = ''; let fs = parseFloat(getComputedStyle(el).fontSize), guard = 0; while (lines(el) && fs > floor + 0.01 && guard++ < 10) { fs = Math.max(floor, fs - 0.5); el.style.fontSize = fs + 'px'; } };
  const row = body.querySelector('.statusrow');
  if (row) { const items = Array.from(row.querySelectorAll('.stitem')); items.forEach(el => fitLine(el, 10.5)); let fs = items.length ? parseFloat(getComputedStyle(items[0]).fontSize) : 12.5, guard = 0; while (row.scrollWidth > row.clientWidth + 1 && fs > 10.5 + 0.01 && guard++ < 10) { fs = Math.max(10.5, fs - 0.5); items.forEach(el => { el.style.fontSize = fs + 'px'; }); } }
  fitLine(body.querySelector('.prot .grow .sm'), 11.5);
  body.querySelectorAll('.qacard').forEach(c => { c.classList.remove('t2'); const b = c.querySelector('b'); if (b && lines(b)) c.classList.add('t2'); });
  const over = appEl.clientHeight ? appEl.scrollHeight - appEl.clientHeight : 0; appEl.classList.toggle('home-over', over > 0); /* no measurement (hidden display) → no scroll fallback */
}
function render() {
  applyTheme();
  const ph = $('.phone'); if (ph) ph.classList.toggle('landscape', !!(UI.landscape || autoLand())); landscapeLabel(); /* v74 (D-069)/v75 (D-070): simulated device rotation — the side panel's button, the session screen's or the Clock's rotate button; only two screens allow it */
  const name = R.name, dev = DEVICE_ROUTES[name]; const appEl = $('#app'); const keepScroll = UI.lastRoute === name ? appEl.scrollTop : 0;
  const keepX = UI.lastRoute === name ? Array.from(appEl.querySelectorAll('.chiprow,.wv-chips,.tabs')).map(e => e.scrollLeft) : []; /* v66 (D-063): the chip bars keep their horizontal position across a re-render (category tap, sound toggle, search) */
  let html = ''; try { html = dev ? DeviceViews[name](R.params) : (Views[name] || Views.home)(R.params); } catch (err) { console.error('render error', name, err); html = `<div class="screen active"><div class="body" style="padding:60px 16px"><div class="banner error">${ic('alert-triangle')}<div><b>This screen failed to render.</b> ${esc(err.message)}</div></div><button class="btn secondary block mt12" data-act="tab" data-a="home">Back to Home</button></div></div>`; }
  $('#app').innerHTML = dev ? '' : html;
  $('#dev').innerHTML = dev ? html : '';
  $('#chrome').innerHTML = dev ? '' : chromeFor(name);
  appEl.classList.toggle('has-island', !dev && !!TAB_FOR[name] && !NO_ISLAND[name] && !!(Object.keys(S.wave.active).length || MY.files[MY.idx] || S.wave.quran.loaded) && (name === 'wave' || waveLive())); /* v97 (D-096): no room is kept for a bar that is not shown */ /* v42 (D-041): the room under the content follows the player — shown on Wave while anything is loaded, elsewhere only while playing (the chromeFor rule) */
  disp.classList.toggle('immersive', !!IMMERSIVE[name] || $('#hardlock').classList.contains('show') || $('#appPause').classList.contains('show')); /* v43 (D-042): the App Opening Pause screen is full-screen like the hard-lock */
  $('#hills').classList.toggle('show', name === 'home');
  appEl.scrollTop = keepScroll;
  appEl.querySelectorAll('.chiprow,.wv-chips,.tabs').forEach((e, i) => { if (keepX[i] !== undefined && keepX[i] > 0) e.scrollLeft = keepX[i]; }); /* v66 (D-063) */
  appEl.classList.toggle('home-fixed', !dev && name === 'home'); fitHome(); /* v57 (D-056): Home is a fixed screen — #app never scrolls there */
  renderOverlays(); renderIcons(document);
  if (typeof pomoRuleInit === 'function') pomoRuleInit(); /* v92 (D-091): the minute dial centres its current tick after every render */
  if (typeof waveBandInit === 'function') waveBandInit(); /* v94 (D-093): the Wave heading tint follows the hero (hidden once the hero has scrolled under the header) */
  $$('.side button[data-nav],.side button[data-go]').forEach(b => b.classList.toggle('on', b.dataset.nav === name || b.dataset.go === name));
  renderSidePerms(); renderSideTiles();
  if (UI.lastRoute !== name) { if (UI.lastRoute === 'manual' && UI.manualEdit) { UI.manualEdit = null; UI.manualMin = 45; UI.manualSubject = ''; UI.manualDate = ''; } /* v94 (D-093): leaving the Manual Log screen by any route (back arrow, tab, go) ends its edit mode */ if (UI.lastRoute === 'grounding') { UI.groundStep = 0; UI.groundMark = 0; } /* v96 (D-095): leaving Grounding — finished or not — starts a fresh session next time */ UI.lastRoute = name; const a = $('#app'); if (a) a.scrollTop = 0; }
}
function renderIcons(root) { (root || document).querySelectorAll('i[data-i]').forEach(el => { if (!el.classList.contains('ic')) el.classList.add('ic'); const n = el.dataset.i; if (ICONS[n]) el.innerHTML = svgRaw(n); }); }
function applyTheme() { const sys = (typeof matchMedia === 'function' && matchMedia('(prefers-color-scheme: dark)').matches) ? 'dark' : 'light'; document.body.dataset.theme = S.theme === 'system' ? sys : S.theme; }

/* ---------- Chrome: bottom nav + island player ---------- */
const NAV = [['home', 'house', 'Home', 'হোম'], ['focus', 'target', 'Focus', 'ফোকাস'], ['study', 'book-open', 'Study', 'পড়াশোনা'], ['wave', 'audio-lines', 'Wave', 'ওয়েভ'], ['settings', 'settings', 'Settings', 'সেটিংস']];
function chromeFor(name) {
  const tabName = TAB_FOR[name]; let h = '';
  if (tabName) {
    h += `<nav class="bottomnav">${NAV.map(([id, icon, en, bn]) => `<button class="tab ${tabName === id ? 'on' : ''}" data-act="tab" data-a="${id}"><span class="pill">${ic(icon)}</span><span>${t(en, bn)}</span></button>`).join('')}</nav>`;
    if (NO_ISLAND[name] || (name !== 'wave' && !waveLive()) || !(Object.keys(S.wave.active).length || MY.files[MY.idx] || S.wave.quran.loaded)) UI.waveMixer = false; else h += waveIslandHtml(); /* v97 (D-096): NO_ISLAND — Study mode never gets the bar */ /* v36 (D-035): a loaded Quran (playing or paused) counts like a paused mix */ /* v34 (D-033): a loaded My Audio file counts like a paused mix — the player shows on Wave; playing shows it everywhere */ /* v33 (D-032): idle (nothing in the mix) → no player anywhere; paused → Wave only; playing → every tab */ /* v30 (D-029): off-Wave the player is shown only while playing — stop hides it */ /* v24 (D-023) island · v28 (D-027): the same player on every tab while a mix is loaded — tapping it opens the mixer right there */
  }
  return h;
}

/* ---------- Overlays: modal / sheet / toast / scrim ---------- */
function renderOverlays() {
  const o = $('#overlays'); let h = '';
  const open = !!(UI.modal || UI.sheet);
  if (UI.modal === 'pin') h += pinModal();
  else if (UI.modal === 'pinset') h += pinSetModal();
  else if (UI.modal === 'review') h += reviewModal();
  else if (UI.modal === 'honesty') h += honestyModal(); // D-015 §3e
  else if (UI.modal === 'honestyoff') h += honestyOffModal(); // D-044 §3e — the breath before the Honesty Reminder is turned off (30 s since v46 D-045)
  else if (UI.modal === 'confirm') h += `<div class="modal show" data-act="modalClose"><div class="box" data-stop><div class="h3">${esc(UI.confirm.title)}</div><div class="sm muted mt8">${esc(UI.confirm.text || '')}</div><div class="row mt16" style="gap:8px"><button class="btn ghost" style="flex:1" data-act="modalClose">${t('Cancel', 'বাতিল')}</button><button class="btn ${UI.confirm.danger ? 'danger' : ''}" style="flex:1" data-act="confirmOk">${esc(UI.confirm.ok || t('Confirm', 'নিশ্চিত'))}</button></div></div></div>`;
  if (UI.sheet) h += `<div class="scrim show${UI.sheet.over ? ' over' : ''}" data-act="sheetClose"></div><div class="sheet show ${UI.sheet.wide ? 'wide' : ''}${UI.sheet.over ? ' over' : ''}" data-stop><div class="grab"></div>${UI.sheet.gen ? UI.sheet.gen() : UI.sheet.html}</div>`;
  else if (UI.modal) h += `<div class="modal-bg"></div>`;
  if (UI.tp) h += tpLayer(); /* D-088: the time picker rides above the profile sheet */
  if (UI.dp) h += dpLayer(); /* D-089: the date picker — the same wheel modal */
  if (UI.recErr) h += `<div class="recbox">${ic('alert-triangle')}<span>${t('Device authentication failed', 'পরিচয় যাচাই হয়নি')}</span></div>`;
  else if (UI.recTry) h += `<div class="recbox"><span>${t('Device authentication failed', 'পরিচয় যাচাই হয়নি')}</span><button class="btn sm" style="margin-left:auto;background:#fff;color:var(--error)" data-act="pinRetryAuth">${t('Try Again', 'আবার চেষ্টা করুন')}</button></div>`;
  o.innerHTML = h;
  if (UI.ts && typeof tsRuleInit === 'function') tsRuleInit(); /* v101 (D-101): the timer sheet's ruler centres its tick and listens for the scroll after every overlay render */
}
function toast(msg) { const el = $('#toast'); el.textContent = msg; el.classList.add('show'); clearTimeout(toast._t); toast._t = setTimeout(() => el.classList.remove('show'), 2400); }
function confirmBox(title, text, ok, danger, cb) { UI.confirm = { title, text, ok, danger, cb }; UI.modal = 'confirm'; renderOverlays(); }
function sheetOpen(html, wide, gen) { UI.sheet = { html, wide, gen }; renderOverlays(); }
function sheetClose() { UI.sheet = null; UI.tp = null; UI.dp = null; UI.ts = null; UI.fp = null; renderOverlays(); } /* v100 (D-100): the timer sheet and the bypass sheet live in UI.ts / UI.fp */
function modalOpen(name) { UI.modal = name; renderOverlays(); }
function modalClose() { if (UI.modal === 'pinset' && UI.pinset && UI.pinset.mode === 'recovery') return; UI.modal = null; renderOverlays(); }
/* Simulated Android system dialog */
function sysDialog({ title, text, ok = 'Allow', cancel = 'Deny', onOk, onCancel, neutral }) {
  UI.dlg = { onOk, onCancel, neutral }; // neutral (e.g. "Fail (demo)") must reach the caller too
  $('#dlg').innerHTML = `<h4>${esc(title)}</h4><p>${esc(text)}</p><div class="acts">${neutral ? `<button data-act="sysNeutral">${esc(neutral)}</button>` : ''}<button data-act="sysCancel">${esc(cancel)}</button><button data-act="sysOk">${esc(ok)}</button></div>`;
  $('#dlg').classList.add('show');
}
function sysClose() { $('#dlg').classList.remove('show'); UI.dlg = null; }

/* ---------- Status bar / home bar ---------- */
function updateStatusbar() { const d = new Date(); $('#sbTime').textContent = `${d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`; }

/* ---------- PIN hashing (Keystore-backed in the real app; SHA-256 here) ---------- */
async function hashPin(p) {
  try { if (window.crypto && crypto.subtle) { const b = await crypto.subtle.digest('SHA-256', new TextEncoder().encode('focus-harbor:' + p)); return Array.from(new Uint8Array(b)).map(x => x.toString(16).padStart(2, '0')).join(''); } } catch (e) { }
  let h = 2166136261; for (const c of 'focus-harbor:' + p) { h ^= c.charCodeAt(0); h = Math.imul(h, 16777619); } return 'fnv:' + (h >>> 0).toString(16);
}
function pinSet() { return !!S.pin.hash; }
/* Ask for the PIN. cb(ok) is called with the result. */
function askPin(purpose, title, sub, app, cb) {
  if (!pinSet()) { toast(t('Set a Self-Lock PIN first (Settings → Commitment & Security)', 'আগে Self-Lock PIN সেট করুন')); go('commitment'); return; }
  UI.pin = { purpose, title, sub, app, entry: '', err: '', cb }; UI.modal = 'pin'; renderOverlays();
}
/* Self PIN Lockout Policy — 02_AppFlow.md §16a, 05_Schema.md pinRetryCount / pinLockoutUntil */
const PIN_LOCK_MS = 15000;
function pinLocked() { return !!(S.pin.lockUntil && now() < S.pin.lockUntil); }
function pinLockLeft() { return pinLocked() ? Math.ceil((S.pin.lockUntil - now()) / 1000) : 0; }
function pinLockText() { return `${t('Too many attempts · try again in', 'অনেকবার ভুল হয়েছে · আবার চেষ্টা করুন')} ${pinLockLeft()} ${t('s', 'সে')}`; }
function pinResetCounter() { S.pin.retry = 0; S.pin.lockUntil = null; save(); } // correct PIN / fingerprint / saved Recovery PIN
function pinModal() {
  const p = UI.pin; const locked = pinLocked();
  const dots = [0, 1, 2, 3, 4].map(i => `<i class="${i < p.entry.length ? 'f' : ''}"></i>`).join('');
  const recover = (S.pin.retry || 0) >= 9; // 9th wrong attempt → Recovery option is shown
  return `<div class="modal show pinmodal" data-act="modalClose"><div class="box" data-stop> <!-- v100 (D-100): the PIN pad also opens above the bypass sheet -->
    <div class="row between"><div class="row tight">${ic('lock')}<div><b class="sm">${esc(p.title)}</b><div class="xs muted">${esc(p.sub || '')}</div></div></div><button class="iconbtn sm" data-act="modalClose">${svg('x')}</button></div>
    <div class="pindots">${dots}</div><div class="pinerr">${locked ? `<span class="nums" id="pinLock">${pinLockText()}</span>` : esc(p.err)}</div>
    <div class="keypad">${[1, 2, 3, 4, 5, 6, 7, 8, 9].map(n => `<button data-act="pinKey" data-a="${n}"${locked ? ' disabled' : ''}>${n}</button>`).join('')}<button class="alt" data-act="pinBio"${(S.pin.fingerprint && !locked) ? '' : ' disabled style="opacity:.3"'}>${svg('fingerprint')}</button><button data-act="pinKey" data-a="0"${locked ? ' disabled' : ''}>0</button><button class="alt" data-act="pinKey" data-a="del"${locked ? ' disabled' : ''}>${svg('delete')}</button></div>
    <div class="xs muted" style="text-align:center;margin-top:10px">${t('5-digit Self-Lock PIN', '৫ সংখ্যার Self-Lock PIN')}${S.pin.fingerprint ? ' · ' + t('or fingerprint', 'বা ফিঙ্গারপ্রিন্ট') : ''}</div>
    ${recover ? `<button class="btn secondary block mt12" data-act="pinForgot"${locked ? ' disabled' : ''}>${svg('refresh-cw')} ${t('Forgot PIN? Recover access', 'PIN ভুলে গেছেন? অ্যাক্সেস ফিরে পান')}</button>` : ''}
  </div></div>`;
}
async function pinKey(k) {
  const p = UI.pin; if (!p || pinLocked()) return;
  if (k === 'del') { p.entry = p.entry.slice(0, -1); p.err = ''; renderOverlays(); return; }
  if (p.entry.length >= 5) return;
  p.entry += k; renderOverlays();
  if (p.entry.length === 5) {
    const h = await hashPin(p.entry); if (UI.pin !== p) return;
    if (h === S.pin.hash) { pinResetCounter(); UI.modal = null; renderOverlays(); const cb = p.cb; setTimeout(() => cb && cb(true), 50); }
    else pinWrong(p);
  }
}
function pinWrong(p) { // v109 (D-109): 1st–2nd wrong → 'Incorrect PIN' only (no lockout); 3rd–8th wrong → 15 s lockout each; 9th → Recovery option shown (02_AppFlow §16a)
  S.pin.retry = (S.pin.retry || 0) + 1;
  if (S.pin.retry >= 3 && S.pin.retry <= 8) S.pin.lockUntil = now() + PIN_LOCK_MS; save(); /* v109 (D-109): the lockout starts at the 3rd wrong attempt — was every wrong attempt */
  p.entry = ''; p.err = t('Incorrect PIN', 'ভুল PIN') + (S.pin.retry >= 9 ? t('. Forgot it? Recover below.', '. ভুলে গেছেন? নিচ থেকে ফিরে পান।') : ''); renderOverlays();
}
function pinBio() {
  const p = UI.pin; if (!p || !S.pin.fingerprint || pinLocked()) return;
  sysDialog({ title: t('Fingerprint', 'ফিঙ্গারপ্রিন্ট'), text: t('Touch the sensor (simulated Android BiometricPrompt)', 'সেন্সরে আঙুল রাখুন (Android BiometricPrompt-এর ডেমো)'), ok: t('Use fingerprint', 'ফিঙ্গারপ্রিন্ট দিন'), cancel: t('Cancel', 'বাতিল'), onOk: () => { pinResetCounter(); UI.modal = null; renderOverlays(); toast(t('Fingerprint recognised', 'ফিঙ্গারপ্রিন্ট মিলেছে')); const cb = p.cb; setTimeout(() => cb && cb(true), 50); } });
}
function PinTick() { // remaining-countdown is shown and persists across app close/reopen
  if (UI.modal !== 'pin') return;
  if (pinLocked()) { PinTick.was = true; const el = $('#pinLock'); if (el) el.textContent = pinLockText(); }
  else if (PinTick.was) { PinTick.was = false; if (UI.pin) { UI.pin.err = ''; renderOverlays(); } }
}

/* ---------- Notifications (in-app banner + system notification when permitted) ---------- */
function appNotify(title, body, color = '#405D46', abbr = 'FH') {
  if (lockphoneActive()) return; /* v104 (D-104): while Lock My Phone is on no notification shows — neither the banner nor the system notification */
  const el = $('#notif'); el.innerHTML = `<div class="app" style="background:${color}">${esc(abbr)}</div><div class="grow"><b>${esc(title)}</b><span>${esc(body)}</span></div><small>${fmtTime(now())}</small>`;
  el.classList.add('show'); clearTimeout(appNotify._t); appNotify._t = setTimeout(() => el.classList.remove('show'), 4500);
  try { if (S.device.notifPermission && 'Notification' in window && Notification.permission === 'granted' && document.hidden) new Notification(title, { body }); } catch (e) { }
}
function ownNotify(kind, title, body) {
  const o = S.notif.own[kind] || { sound: true, vibe: true };
  appNotify(title, body);
  if (o.sound) beep(kind === 'timer' ? 'chime' : 'soft');
  if (o.vibe && navigator.vibrate) { try { navigator.vibrate(kind === 'timer' ? [300, 100, 300] : 120); } catch (e) { } }
}

/* ---------- Protection helpers ---------- */
function serviceRunning() { return S.device.accessibility && !S.device.accDead; }
function dnsOk() { return String(S.device.dns || '').toLowerCase().replace(/\.$/, '') === 'family.adguard-dns.com'; }
function protectionEffective() { return S.protection && dnsOk() && S.device.displayOver && serviceRunning(); }
function pausedNow() { return S.pause.until > now(); }
function protectionState() {
  if (!S.protection) return { key: 'off', label: t('Protection OFF', 'সুরক্ষা বন্ধ') };
  if (!dnsOk()) return { key: 'dns', label: t('Protection OFF', 'সুরক্ষা বন্ধ') };
  if (!serviceRunning() || !S.device.displayOver) return { key: 'perm', label: t('Protection OFF', 'সুরক্ষা বন্ধ') };
  if (pausedNow()) return { key: 'paused', label: t('Protection paused', 'সুরক্ষা এখন বিরতিতে') };
  return { key: 'on', label: t('Protection ON', 'সুরক্ষা চালু') };
}
/* Tamper detection: DNS changed / permission revoked while protection is on → flip OFF with a banner (§1) */
function protectionCheck() {
  if (S.protection && (!dnsOk() || !serviceRunning() || !S.device.displayOver)) {
    const cause = !dnsOk() ? 'dns' : (!serviceRunning() ? 'accessibility' : 'display');
    S.protection = false; S.tamper = cause; save();
    if (UI.lastRoute === 'home') render();
    toast(t('Protection turned itself off: ', 'সুরক্ষা নিজে থেকেই বন্ধ হয়ে গেছে: ') + (cause === 'dns' ? t('Private DNS changed', 'Private DNS বদলে গেছে') : cause === 'accessibility' ? t('Accessibility service not running', 'Accessibility সার্ভিস চলছে না') : t('Display-over permission revoked', 'অন্য অ্যাপের উপরে দেখানোর পারমিশন বাতিল হয়েছে')));
  }
}
function toggleProtection(fromCard) {
  if (S.protection) { if (S.commitment.mode) { askPin('off', t('Commitment Mode', 'Commitment Mode'), t('Turning protection off needs your Self-Lock PIN', 'সুরক্ষা বন্ধ করতে Self-Lock PIN লাগবে'), null, ok => { if (ok) go('pause'); }); return; } go('pause'); return; }
  if (!S.setup.done) { go('setup', { step: S.setup.step }); return; }
  if (!dnsOk() || !serviceRunning() || !S.device.displayOver) { S.tamper = !dnsOk() ? 'dns' : (!serviceRunning() ? 'accessibility' : 'display'); go('setup', { step: !dnsOk() ? 2 : (!S.device.displayOver ? 3 : 4) }); return; }
  S.protection = true; S.tamper = null; save(); render(); toast(t('Protection ON', 'সুরক্ষা চালু'));
}

/* ---------- Usage / blocked-attempt accounting ---------- */
function usageToday() { const k = todayKey(); if (!S.usage[k]) S.usage[k] = {}; return S.usage[k]; }
function bumpBlocked(kind) { const k = todayKey(); if (!S.blocked[k]) S.blocked[k] = { reels: 0, apps: 0, schedule: 0, websites: 0, breaks: 0, limit: 0, hardlocks: 0 }; S.blocked[k][kind] = (S.blocked[k][kind] || 0) + 1; save(); }
function screenTimeToday() { return Object.values(usageToday()).reduce((a, b) => a + b, 0); }
function timeSavedToday() { // estimate: locked time + 3 min per blocked attempt (documented in Reports)
  const b = S.blocked[todayKey()] || {}; const attempts = (b.reels || 0) + (b.apps || 0) + (b.schedule || 0) + (b.websites || 0);
  let locked = 0; const ts = now();
  for (const id in S.apps) { const a = S.apps[id]; if (a.mode === 'limit' && (usageToday()[id] || 0) >= a.limit * 60) { locked += Math.min((usageToday()[id] || 0) - a.limit * 60, 3 * 3600); } }
  return attempts * 180 + locked;
}
function studySessions(dayKey) { return S.study.sessions.filter(s => s.day === dayKey); }
function studySeconds(dayKey) { return studySessions(dayKey).reduce((a, s) => a + s.min * 60, 0); }

/* ---------- Theme / language ---------- */
function setTheme(th) { S.theme = th; save(); applyTheme(); render(); }
function setLang(l) { S.lang = l; save(); document.documentElement.lang = langNow(); render(); }
/* v53 (D-052): Language = English / বাংলা / System (a screen like Appearance). S.lang keeps the choice; langNow() is the language in use — 'system' follows the phone (navigator.language). */
function systemLang() { let nl = ''; try { nl = (navigator.languages && navigator.languages[0]) || navigator.language || ''; } catch (e) { nl = ''; } return /^bn\b/i.test(String(nl)) ? 'bn' : 'en'; }
function langNow() { const l = S.lang; return l === 'bn' ? 'bn' : l === 'system' ? systemLang() : 'en'; }
function langLabel() { return S.lang === 'bn' ? 'বাংলা' : S.lang === 'system' ? t('System', 'সিস্টেম') : 'English'; }

/* ---------- Master tick ---------- */
let lastTick = now();
setInterval(() => {
  const ts = now(), dt = Math.min(5, (ts - lastTick) / 1000); lastTick = ts;
  try {
    rollover(); updateStatusbar(); protectionCheck();
    if (DEVICE_ROUTES[R.name]) DeviceTick(dt); else { (Live[R.name] || (() => { }))(); }
    PomodoroTick(); LockphoneTick(); PauseTick(); AllowanceTick(); PinTick(); TimerTick(); HardlockTick(); PanicTick(); HonestyPauseTick(); WorryTick(); NotifSimTick(dt); /* v101 (D-101): LockphoneTick — the lock screen's countdown and the self-end */
    if (R.name !== 'clock' && S.wave.playing && (ts % 4 < 0.3)) { /* mini stays */ }
  } catch (e) { console.error(e); }
}, 250);
function rollover() {
  const k = todayKey();
  allowanceDailyReset(); // §8d — at the configured reset time, not calendar midnight
  if (S.meta.warned.date !== k) S.meta.warned = { date: k };
}

