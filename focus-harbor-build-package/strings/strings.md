# Focus Harbor — UI strings (English ↔ Bengali), extracted from the prototype source

> **`prototypeOnly`** — pairs marked with this flag belong to the prototype's phone simulation (fake launcher, simulated settings / biometrics / notifications, "Try it outside the app", demo sources — `02_AppFlow.md` §0b). The Android app never shows them; the string generator must skip them.


1289 unique pairs, pulled mechanically from `prototype/parts/*.js` (`t('EN', 'BN')` calls and the tutorial / Focus Hub `en`/`bn`, `sen`/`sbn` fields). This is the earlier prototype-only extraction, not the current Android catalogue in `strings/strings.json`; later product-specific wording (including the D-126 generic biometric labels) may differ. The Bengali is meaning-based with English feature names (the human's rule). This table is a convenience; `prototype/parts/` is the authority for the simulated browser prototype (it also has the few strings built with template literals, which a regex cannot catch).

| # | English | বাংলা | defined in |
|---|---|---|---|
| 1 | More | আরও | actions.js |
| 2 | Required Permissions Status | প্রয়োজনীয় পারমিশনের অবস্থা | actions.js |
| 3 | Dashboard Customization | ড্যাশবোর্ড কাস্টমাইজেশন | actions.js, views2.js |
| 4 | Tutorial | টিউটোরিয়াল | actions.js, views2.js |
| 5 | Protection Health | সুরক্ষার অবস্থা | actions.js, views1.js, views3.js |
| 6 | Android Settings (simulated) | Android সেটিংস (ডেমো) | actions.js |
| 7 | Worry Time reminder cancelled | Worry Time রিমাইন্ডার বাতিল | actions.js |
| 8 | Mindful Scroll active | Mindful Scroll চালু | actions.js |
| 9 | Mindful Scroll off | Mindful Scroll বন্ধ | actions.js |
| 10 | Commitment Mode | Commitment Mode | actions.js, core.js, views3.js |
| 11 | Turning this off needs your Self-Lock PIN | বন্ধ করতে আপনার Self-Lock PIN লাগবে | actions.js |
| 12 | Stop the running session first | আগে চলমান সেশনটি থামান | actions.js |
| 13 | Complete off | পুরো বন্ধ | actions.js, views3.js |
| 14 | Turning protection fully off needs your Self-Lock PIN | সুরক্ষা সম্পূর্ণ বন্ধ করতে Self-Lock PIN লাগবে | actions.js |
| 15 | Protection is off until you turn it back on | আপনি আবার না চালু করা পর্যন্ত সুরক্ষা বন্ধ থাকবে | actions.js |
| 16 | All Protection | পুরো সুরক্ষা | actions.js |
| 17 | Protection paused for | সুরক্ষা বিরতিতে | actions.js |
| 18 | min · | মিনিট · | actions.js |
| 19 | min left today | মিনিট আজ বাকি | actions.js, views3.js |
| 20 | Custom pause | নিজের মতো বিরতি | actions.js |
| 21 | Minutes (1– | মিনিট (১– | actions.js, views3.js |
| 22 | min of allowance left today | মিনিট সময় আজ বাকি | actions.js |
| 23 | Pause | বিরতি দিন | actions.js |
| 24 | min | মিনিট | actions.js, views1.js, views2.js, views3.js |
| 25 | Pause ended — protection is back on · only the time used was deducted | বিরতি শেষ — সুরক্ষা আবার চালু · শুধু যতটুকু খরচ হয়েছে ততটুকুই কাটা হয়েছে | actions.js |
| 26 | Clear pause history? | বিরতির ইতিহাস মুছে ফেলবেন? | actions.js |
| 27 | The remaining allowance stays the same. | বাকি সময় যেমন আছে তেমনই থাকবে। | actions.js |
| 28 | Clear | মুছুন | actions.js, views3.js |
| 29 | Temporary unlock | সাময়িক আনলক | actions.js, device.js, views2.js |
| 30 | Which app do you need? Unlock with your Self-Lock PIN; the minutes come out of the shared Emergency Allowance. | কোন অ্যাপ দরকার? Self-Lock PIN দিয়ে আনলক করুন; মিনিটগুলো মোট জরুরি সময় থেকে কাটা হবে। | actions.js |
| 31 | min left | মিনিট বাকি | actions.js, views1.js, views3.js |
| 32 | Activate Focus Harbor as device admin? | Focus Harbor-কে ডিভাইস অ্যাডমিন হিসেবে সক্রিয় করবেন? | actions.js |
| 33 | Lets the app add friction before an impulse uninstall. You can deactivate it any time from Device admin apps. | আবেগতান্ত্রিক আনইন্সটলের আগে অ্যাপটি একটু আটকায়। চাইলে Device admin apps থেকে যেকোনো সময় বন্ধ করতে পারবেন। | actions.js |
| 34 | Activate | সক্রিয় করুন | actions.js |
| 35 | Cancel | বাতিল | actions.js, core.js, views1.js, views3.js |
| 36 | Uninstall Protection on | আনইনস্টল সুরক্ষা চালু | actions.js |
| 37 | Deactivate device admin? | ডিভাইস অ্যাডমিন নিষ্ক্রিয় করবেন? | actions.js |
| 38 | Focus Harbor will no longer add friction before uninstalling. | Focus Harbor আর আনইন্সটলের আগে আটকাবে না। | actions.js |
| 39 | Deactivate | নিষ্ক্রিয় | actions.js |
| 40 | Turn Commitment Mode off before the period ends | মেয়াদ শেষ হওয়ার আগে Commitment Mode বন্ধ করা | actions.js |
| 41 | Commitment Mode off | Commitment Mode বন্ধ | actions.js |
| 42 | Commitment Mode · choose a period | Commitment Mode · কত দিন চালু থাকবে | actions.js |
| 43 | Settings changes that weaken protection will need your Self-Lock PIN until the period ends. | এই সময়ে সুরক্ষা দুর্বল করে এমন সেটিংস বদলাতে হলে Self-Lock PIN লাগবে। | actions.js |
| 44 | day | দিন | actions.js |
| 45 | days | দিন | actions.js, views3.js |
| 46 | Confirm with your Self-Lock PIN | আপনার Self-Lock PIN দিয়ে নিশ্চিত করুন | actions.js |
| 47 | Commitment Mode on for | Commitment Mode চালু | actions.js |
| 48 | Focus session started | ফোকাস সেশন শুরু হয়েছে | actions.js |
| 49 | min · only Allowed Apps are usable | মিনিট · শুধু Allowed Apps চলবে | actions.js |
| 50 | Strict Focus: no pausing — the session runs until the timer ends. | স্ট্রিক্ট ফোকাস: থামানো যাবে না — টাইমার শেষ না হওয়া পর্যন্ত সেশন চলবে। | actions.js |
| 51 | Strict Focus: this session ends when the timer ends. | স্ট্রিক্ট ফোকাস: সেশন শেষ হবে টাইমার শেষ হলে। | actions.js |
| 52 | Study session ended | পড়ার সেশন শেষ | actions.js |
| 53 | focus sessions completed | ফোকাস সেশন শেষ হয়েছে | actions.js |
| 54 | Session stopped — the running segment is logged as incomplete | সেশন থামানো — চলমান সেগমেন্ট অসম্পূর্ণ হিসেবে লগ হয়েছে | actions.js |
| 55 | Long break | বড় বিরতি | actions.js, views1.js |
| 56 | Short break | ছোট বিরতি | actions.js, views1.js |
| 57 | End break early | বিরতি আগেই শেষ করুন | actions.js |
| 58 | Only Allowed Apps are usable during the break. Ending it early draws  | বিরতিতে শুধু Allowed Apps চলে। আগেই শেষ করলে  | actions.js |
| 59 |  min from the Emergency Allowance. |  মিনিট Emergency Allowance থেকে কাটা হবে। | actions.js |
| 60 | Break restriction | বিরতির সীমা | actions.js |
| 61 | Strict Focus ended | স্ট্রিক্ট ফোকাস শেষ | actions.js, views3.js |
| 62 | The timer ended — other apps are usable again. | টাইমার শেষ — অন্য অ্যাপ আবার ব্যবহার করা যাবে। | actions.js |
| 63 | Strict Focus demo session finished | স্ট্রিক্ট ফোকাস ডেমো সেশন শেষ হয়েছে | actions.js |
| 64 | Focus complete — long break | ফোকাস শেষ — এবার বড় বিরতি | actions.js |
| 65 | Focus complete — short break | ফোকাস শেষ — এবার ছোট বিরতি | actions.js |
| 66 | Break over — focus session | বিরতি শেষ — এবার ফোকাস সেশন | actions.js |
| 67 | Pause ended — protection is back on | বিরতি শেষ — সুরক্ষা আবার চালু | actions.js |
| 68 | Commitment Mode period ended | Commitment Mode-এর সময় শেষ | actions.js |
| 69 | Subject | বিষয় | actions.js, views1.js |
| 70 | today | আজ | actions.js, views1.js, views3.js |
| 71 | No subject | বিষয় ছাড়া | actions.js, views1.js |
| 72 | Freeform session | বিষয় ছাড়া সেশন | actions.js |
| 73 | Add subject | বিষয় যোগ | actions.js |
| 74 | Name and colour | নাম ও রং | actions.js |
| 75 | New subject | নতুন বিষয় | actions.js |
| 76 | Subject name | বিষয়ের নাম | actions.js |
| 77 | Enter a subject name | বিষয়ের একটি নাম লিখুন | actions.js |
| 78 | Subject added | বিষয় যোগ হয়েছে | actions.js |
| 79 | Edit subject | বিষয় বদলান | actions.js, views1.js |
| 80 | Save | সেভ | actions.js, audio.js |
| 81 | Delete | মুছুন | actions.js, views1.js |
| 82 | Reset study settings? | পড়ার সেটিংস আগের মতো করবেন? | actions.js |
| 83 | The timer presets go back to 25 · 5 · 15 · every 4, the daily goal to 4 h and Allowed Apps to the default list. Sessions, subjects and to-dos stay. | টাইমার প্রিসেট ফিরে যাবে ২৫ · ৫ · ১৫ · প্রতি ৪-এ, দৈনিক লক্ষ্য ৪ ঘণ্টায় আর Allowed Apps ডিফল্ট তালিকায়। সেশন, বিষয় আর টু-ডু থাকবে। | actions.js |
| 84 | Reset | রিসেট | actions.js, views1.js, views3.js |
| 85 | Study settings reset | পড়ার সেটিংস আগের মতো হয়েছে | actions.js |
| 86 | Strict Focus: the session stays until the timer ends. | স্ট্রিক্ট ফোকাস: টাইমার শেষ না হওয়া পর্যন্ত সেশন চলবে। | actions.js |
| 87 | Rotation is available on the Study session and Clock screens only. | স্ক্রিন ঘোরানো যায় শুধু Study সেশন ও Clock স্ক্রিনে। | actions.js |
| 88 | No parachute key left today — the next one comes tomorrow, or end it inside Focus Harbor with the Self-Lock PIN. | আজ আর প্যারাসুট কী বাকি নেই — পরেরটি আগামীকাল, অথবা Focus Harbor-এর ভেতরে Self-Lock PIN দিয়ে শেষ করুন। | actions.js |
| 89 | Fingerprint recognised | ফিঙ্গারপ্রিন্ট মিলেছে | actions.js, core.js |
| 90 | A session is already running — end it first. | আগে থেকেই একটি সেশন চলছে — আগে সেটি শেষ করুন। | actions.js |
| 91 | Today’s bypass is already used — Strict Focus ends when the timer ends. | আজকের বাইপাস ব্যবহার হয়ে গেছে — স্ট্রিক্ট ফোকাস টাইমার শেষে শেষ হবে। | actions.js, views3.js |
| 92 | End Strict Focus | স্ট্রিক্ট ফোকাস শেষ করুন | actions.js |
| 93 | Once a day · the Self-Lock PIN ends it now | দিনে একবার · Self-Lock PIN দিলে এখনই শেষ হবে | actions.js |
| 94 | The date can't be in the future | তারিখ আগামী দিনের হতে পারে না | actions.js |
| 95 | Entry updated | এন্ট্রি আপডেট হয়েছে | actions.js |
| 96 | Saved as Manual | ম্যানুয়াল হিসেবে সেভ | actions.js |
| 97 | Delete this entry? | এই এন্ট্রি মুছে ফেলবেন? | actions.js |
| 98 | The entry you added today is removed. Timer-tracked sessions are never touched. | আজ আপনি যোগ করা এন্ট্রিটি মুছে যাবে। টাইমারে করা সেশন কখনো বদলায় না। | actions.js |
| 99 | Entry deleted | এন্ট্রি মুছে ফেলা হয়েছে | actions.js |
| 100 | Edit mix | মিক্স বদলান | actions.js |
| 101 | Change the name, or load the mix, adjust the sounds and save it back. | নাম বদলান, অথবা মিক্স খুলে সাউন্ড বদলে আবার সেভ করুন। | actions.js |
| 102 | Save name | নাম সেভ করুন | actions.js |
| 103 | Change sounds | সাউন্ড বদলান | actions.js |
| 104 | Delete this mix? | এই মিক্স মুছে ফেলবেন? | actions.js |
| 105 | This file is not loaded in this session — pick it again | এই ফাইল এই সেশনে লোড নেই — আবার বাছুন | actions.js |
| 106 | This folder is not loaded in this session — pick it again | এই ফোল্ডার এই সেশনে লোড নেই — আবার বাছুন | actions.js |
| 107 | Recent cleared | সাম্প্রতিক তালিকা মুছে ফেলা হয়েছে | actions.js |
| 108 | Turning a blocked surface off needs your PIN | ব্লক করা জায়গা বন্ধ করতে PIN লাগবে | actions.js |
| 109 | Block entirely · Daily limit (custom minutes) · Whitelist | পুরো ব্লক · দৈনিক লিমিট (নিজের মিনিট) · হুয়াইটলিস্ট | actions.js |
| 110 | Block entirely | পুরো ব্লক | actions.js |
| 111 | Daily limit | দৈনিক লিমিট | actions.js, views2.js |
| 112 | Whitelist (never limited) | হুয়াইটলিস্ট (কখনো লিমিট লাগবে না) | actions.js |
| 113 | Remove rule | নিয়ম সরান | actions.js |
| 114 | Rule removed | নিয়ম সরানো হয়েছে | actions.js |
| 115 | blocked entirely | পুরো ব্লক | actions.js |
| 116 | daily limit | দৈনিক লিমিট | actions.js |
| 117 | Add a website | ওয়েবসাইট যোগ | actions.js |
| 118 | Add | যোগ | actions.js |
| 119 | Enter a domain like example.com | example.com-এর মতো করে একটি ডোমেইন লিখুন | actions.js |
| 120 | added | যোগ হয়েছে | actions.js |
| 121 | Removed | সরানো | actions.js |
| 122 | Add app to whitelist | হুয়াইটলিস্টে অ্যাপ যোগ | actions.js |
| 123 | Change time | সময় বদলান | actions.js, views3.js |
| 124 | Start | শুরু | actions.js, views3.js |
| 125 | End | শেষ | actions.js |
| 126 | Close | বন্ধ | actions.js |
| 127 | Edit profile | প্রোফাইল বদলান | actions.js |
| 128 | New profile | নতুন প্রোফাইল | actions.js |
| 129 | Built-in profile | আগে থেকে থাকা প্রোফাইল | actions.js |
| 130 | — its name stays and it can't be deleted; change its time, days and apps any way you like. | — নাম একই থাকবে ও মুছে ফেলা যাবে না; সময়, দিন ও অ্যাপ যেভাবে খুশি বদলান। | actions.js |
| 131 | Profile name | প্রোফাইলের নাম | actions.js |
| 132 | Built-in profile — the name is fixed | আগে থেকে থাকা প্রোফাইল — নাম বদলানো যাবে না | actions.js |
| 133 | Duration | সময়সীমা | actions.js |
| 134 | Date | তারিখ | actions.js, views1.js |
| 135 | Change date | তারিখ বদলান | actions.js, views1.js |
| 136 | Active days | যে দিনগুলোতে চলবে | actions.js |
| 137 | Every day | প্রতিদিন | actions.js, views1.js |
| 138 | days selected | দিন বাছা | actions.js |
| 139 | Rules | নিয়ম | actions.js |
| 140 | App Block | অ্যাপ ব্লক | actions.js |
| 141 | apps blocked | অ্যাপ ব্লক হবে | actions.js |
| 142 | Selected | নির্বাচিত | actions.js, views1.js |
| 143 | Edit | বদলান | actions.js, views1.js |
| 144 | Schedule type | কেমন চলবে | actions.js |
| 145 | One date only | শুধু একদিন | actions.js |
| 146 | Repeats weekly | প্রতি সপ্তাহে | actions.js |
| 147 | Regular | নিয়মিত | actions.js |
| 148 | Temporary | এক দিনের | actions.js, views2.js |
| 149 | Notification Block | নোটিফিকেশন বন্ধ | actions.js, views1.js |
| 150 | Notifications are muted while this profile runs | প্রোফাইল চলাকালীন নোটিফিকেশন নীরব থাকবে | actions.js |
| 151 | Off — notifications arrive as usual | বন্ধ — নোটিফিকেশন আগের মতোই আসবে | actions.js |
| 152 | Honesty Reminder | Honesty Reminder | actions.js, views1.js (obj), views3.js |
| 153 | Runs while this profile is active — the pause, then the question (apps and timing from the Focus Hub) | প্রোফাইল চলাকালীন — আগে পজ, তারপর প্রশ্ন (কোন অ্যাপ ও কতক্ষণ, তা Focus Hub-এর সেটিং থেকে) | actions.js |
| 154 | Off — follows the Focus Hub setting | বন্ধ — Focus Hub-এর সেটিং অনুযায়ী চলবে | actions.js |
| 155 | Delete profile | প্রোফাইল মুছে ফেলুন | actions.js |
| 156 | Start Time | শুরুর সময় | actions.js |
| 157 | Worry Time | দুশ্চিন্তার সময় | actions.js, views3.js |
| 158 | End Time | শেষের সময় | actions.js |
| 159 | Hours | ঘণ্টা | actions.js |
| 160 | Minutes | মিনিট | actions.js, views1.js |
| 161 | Done | হয়ে গেছে | actions.js, views3.js |
| 162 | Pick a Date | তারিখ বাছুন | actions.js |
| 163 | Day | দিন | actions.js |
| 164 | Month | মাস | actions.js |
| 165 | Year | বছর | actions.js |
| 166 | The date can't be in the future | তারিখ ভবিষ্যতে হতে পারে না | actions.js |
| 167 | Pick today or a later date | আজ বা তার পরের কোনো তারিখ বাছুন | actions.js |
| 168 | Profile on | প্রোফাইল চালু হয়েছে | actions.js |
| 169 | Profile off — it never blocks while off | প্রোফাইল বন্ধ — বন্ধ থাকা অবস্থায় কিছুই ব্লক করে না | actions.js |
| 170 | Give the profile a name | প্রোফাইলের একটি নাম দিন | actions.js |
| 171 | Pick at least one app to block | কমপক্ষে একটি অ্যাপ বাছুন যেটা ব্লক হবে | actions.js |
| 172 | Pick at least one active day | কমপক্ষে একটি দিন বাছুন যেদিন প্রোফাইল চলবে | actions.js |
| 173 | Profile saved | প্রোফাইল সেভ হয়েছে | actions.js |
| 174 | This profile is built in and can't be deleted — you can change its time, days and apps | এই প্রোফাইলটি বিল্ট-ইন — মুছে ফেলা যাবে না; সময়, দিন ও অ্যাপ বদলানো যায় | actions.js |
| 175 | Deleting a profile needs your PIN | প্রোফাইল মুছতে PIN লাগবে | actions.js |
| 176 | Profile deleted | প্রোফাইল মুছে ফেলা হয়েছে | actions.js |
| 177 | Write something first | আগে কিছু লিখুন | actions.js |
| 178 | Saved on this phone | এই ফোনে সেভ হয়েছে | actions.js |
| 179 | Scheduled for | ঠিক করা হয়েছে | actions.js |
| 180 | Worry Time in 5 minutes | ৫ মিনিট পরে Worry Time | actions.js |
| 181 | Clock, Timer & Stopwatch | ঘড়ি, টাইমার ও স্টপওয়াচ | actions.js, views2.js (obj) |
| 182 | Laps | ল্যাপ | actions.js |
| 183 | Lap | ল্যাপ | actions.js, views3.js |
| 184 | total | মোট | actions.js |
| 185 | No laps yet — tap the flag while the stopwatch runs. | এখনো কোনো ল্যাপ নেই — স্টপওয়াচ চলাকালীন পতাকায় ট্যাপ করুন। | actions.js |
| 186 | Order saved | ক্রম সেভ হয়েছে | actions.js |
| 187 | Timer complete — was set for | টাইমার শেষ — দেওয়া ছিল | actions.js |
| 188 | Timer complete | টাইমার শেষ | actions.js, views3.js |
| 189 | Re-checked just now | এইমাত্র আবার যাচাই | actions.js |
| 190 | Listeners re-registered · re-checking… | লিসেনার আবার নিবন্ধিত · আবার যাচাই… | actions.js |
| 191 | Add app | অ্যাপ যোগ | actions.js, views3.js |
| 192 | Allow Focus Harbor to send you notifications? | Focus Harbor যেন আপনাকে নোটিফিকেশন পাঠাতে পারে? | actions.js |
| 193 | Focus session transitions, study completion and timer alerts. | ফোকাস সেশনের শুরু/শেষ, পড়া শেষ হওয়া ও টাইমার অ্যালার্ট। | actions.js |
| 194 | Allow | অনুমতি | actions.js |
| 195 | Don't allow | না | actions.js |
| 196 | Allow Focus Harbor to ignore battery optimizations? | Focus Harbor যেন ব্যাটারি সাশ্রয়ের বাইরে চলতে পারে? | actions.js |
| 197 | Keeps the Accessibility service alive in the background. | এতে Accessibility সার্ভিস ব্যাকগ্রাউন্ডে চালু থাকে। | actions.js |
| 198 | Deny | না | actions.js |
| 199 | Order reset | ক্রম আগের মতো হয়েছে | actions.js |
| 200 | Dashboard reset | ড্যাশবোর্ড আগের মতো হয়েছে | actions.js |
| 201 | Home shows the greeting | হোমে গ্রিটিংস দেখাবে | actions.js |
| 202 | Home shows the hero stat row | হোমে হিরো স্ট্যাট দেখাবে | actions.js |
| 203 | Locked out until  | আনলক হবে  | actions.js |
| 204 | Release early | আগেই ছেড়ে দিন | actions.js |
| 205 |  · minutes drawn from the Emergency Allowance |  · জরুরি সময় থেকে নেওয়া মিনিট | actions.js |
| 206 | Safety Mode on | Safety Mode চালু | actions.js |
| 207 | Strict Focus on | স্ট্রিক্ট ফোকাস চালু হয়েছে | actions.js |
| 208 | only Focus Harbor is usable | শুধু Focus Harbor চলবে | actions.js |
| 209 | ends | শেষ | actions.js, device.js, views1.js |
| 210 | Strict Focus on · ends  | স্ট্রিক্ট ফোকাস চালু · শেষ হবে  | actions.js |
| 211 | Safety Mode on · 1 hour | Safety Mode চালু · ১ ঘণ্টা | actions.js |
| 212 | End Safety Mode | Safety Mode শেষ করুন | actions.js |
| 213 | Safety Mode runs until  | Safety Mode চলবে  | actions.js |
| 214 | . The Self-Lock PIN ends it now. |  পর্যন্ত। Self-Lock PIN দিলে এখনই শেষ করা যাবে। | actions.js |
| 215 | End Safety Mode now? | Safety Mode এখনই শেষ করবেন? | actions.js |
| 216 | Blocking returns to your normal settings. | ব্লকিং আবার আপনার সাধারণ সেটিংসে ফিরে যাবে। | actions.js |
| 217 | End now | এখন শেষ | actions.js, views3.js |
| 218 | Keep it on | চালু রাখুন | actions.js |
| 219 | Safety Mode off | Safety Mode বন্ধ | actions.js |
| 220 | Up to 3 apps — deselect one first | সর্বোচ্চ ৩টি অ্যাপ — আগে একটি সরিয়ে দিন | actions.js |
| 221 | Phone locked · until  | ফোন লক · খুলবে  | actions.js |
| 222 | No parachute key left today — the next one comes tomorrow. | আজ আর প্যারাসুট কী বাকি নেই — পরেরটি আগামীকাল। | actions.js |
| 223 | Unlocked with the key — today’s key is used | কী দিয়ে আনলক হয়েছে — আজকের কী খরচ হয়ে গেছে | actions.js |
| 224 | End Lock My Phone | Lock My Phone শেষ করুন | actions.js |
| 225 | The phone stays locked until  | ফোন লক থাকবে  | actions.js |
| 226 | Unlock the phone now? | ফোন এখনই আনলক করবেন? | actions.js |
| 227 | Every app opens again — your other blocks stay as they are. | সব অ্যাপ আবার খুলবে — অন্য ব্লকগুলো আগের মতোই থাকবে। | actions.js |
| 228 | Unlock now | এখনই আনলক করুন | actions.js |
| 229 | Keep it locked | লক থাকুক | actions.js |
| 230 | Lock My Phone off | Lock My Phone বন্ধ | actions.js |
| 231 | Calling… (simulated) | কল হচ্ছে… (নকল) | actions.js |
| 232 | Photo taken (simulated) | ছবি তোলা হয়েছে (নকল) | actions.js |
| 233 | Honesty Reminder on | Honesty Reminder চালু | actions.js |
| 234 | Honesty Reminder off | Honesty Reminder বন্ধ | actions.js |
| 235 | Wait for the lock to finish. | লক শেষ হওয়া পর্যন্ত অপেক্ষা করুন। | actions.js |
| 236 |  stays closed for 10 minutes. Calm Space opens when the countdown ends. |  ১০ মিনিট বন্ধ থাকবে। কাউন্টডাউন শেষ হলে Calm Space খুলবে। | actions.js |
| 237 | Calm Space opens when the countdown ends. | কাউন্টডাউন শেষ হলে Calm Space খুলবে। | actions.js |
| 238 | Panic Mode finished — Calm Space is open | Panic Mode শেষ — Calm Space খোলা | actions.js |
| 239 | Verification must pass first | আগে যাচাই পাস করতে হবে | actions.js |
| 240 | Protection ON | সুরক্ষা চালু | actions.js, core.js, views2.js |
| 241 | Honesty Reminder turned on for the try | পরীক্ষার জন্য Honesty Reminder চালু হলো | actions.js |
| 242 | Main Protection is off — turn it on first | Main Protection বন্ধ আছে — আগে সেটি চালু করুন | actions.js |
| 243 | Instagram locked for 1 hour (for the try) | Instagram ১ ঘণ্টা লক হলো (পরীক্ষার জন্য) | actions.js |
| 244 | Safety Mode on · 1 hour (for the try) | সেফটি মোড চালু · ১ ঘণ্টা (পরীক্ষার জন্য) | actions.js |
| 245 | A session is already running — begin a Strict Focus session from Study to try it | একটি সেশন চলছে — পরীক্ষার জন্য Study থেকে Strict Focus সেশন শুরু করুন | actions.js |
| 246 | Strict Focus demo session · 1 minute | স্ট্রিক্ট ফোকাস ডেমো সেশন · ১ মিনিট | actions.js |
| 247 | Phone locked for 1 hour — Calculator, Notion and Ludo King stay open (for the try) | ফোন ১ ঘণ্টা লক — Calculator, Notion ও Ludo King খোলা থাকবে (পরীক্ষার জন্য) | actions.js |
| 248 | Use Focus Harbor? | Focus Harbor ব্যবহার করবেন? | actions.js |
| 249 | Focus Harbor wants to observe your actions and window contents to detect Reels & Shorts and blocked apps. It never stores what you type. | Reels ও Shorts এবং ব্লক করা অ্যাপ ধরতে Focus Harbor আপনার কাজ ও স্ক্রিনে কী আছে তা দেখতে চায়। আপনি যা লেখেন তা কখনো জমা রাখে না। | actions.js |
| 250 | Stop Focus Harbor? | Focus Harbor থামাবেন? | actions.js |
| 251 | Reels & Shorts, App Blocker and Focus Profile will stop working. | Reels ও Shorts, App Blocker ও Focus Profile আর কাজ করবে না। | actions.js |
| 252 | Stop | থামান | actions.js, views1.js |
| 253 | Allow notification access for Focus Harbor? | Focus Harbor যেন নোটিফিকেশন দেখতে পারে? | actions.js |
| 254 | Needed to silence notification banners from the apps you choose. | আপনার বাছা অ্যাপের নোটিফিকেশন ব্যানার দবাতে এটি লাগে। | actions.js |
| 255 | Enter a hostname | একটি হোস্টনেম লিখুন | actions.js |
| 256 | Private DNS set to | প্রাইভেট DNS সেট | actions.js |
| 257 | System stopped the Accessibility service | সিস্টেম Accessibility সার্ভিস থামিয়ে দিয়েছে | actions.js |
| 258 | Uninstall Protection is on. To deactivate the device admin, open Focus Harbor → Settings → Commitment & Security and turn it off first. | আনইনস্টল সুরক্ষা চালু আছে। ডিভাইস অ্যাডমিন বন্ধ করতে আগে Focus Harbor → Settings → Commitment & Security থেকে সেটি বন্ধ করুন। | actions.js |
| 259 | OK | ঠিক আছে | actions.js |
| 260 | Deactivate Focus Harbor? | Focus Harbor নিষ্ক্রিয় করবেন? | actions.js |
| 261 | YouTube Comments are off | ইউটিউব কমেন্ট বন্ধ | actions.js |
| 262 | Focus Harbor is protecting your focus. Comments stay closed — the video keeps playing. | Focus Harbor আপনার ফোকাস রক্ষা করছে। কমেন্ট বন্ধ থাকবে — ভিডিও চলতে থাকবে। | actions.js |
| 263 | Got it | বুঝেছি | actions.js, device.js |
| 264 | Clear cache? | ক্যাশ মুছে ফেলবেন? | actions.js |
| 265 | Temporary files (thumbnails, audio buffers, recent lists) are removed. Your settings, profiles, study log, mixes and pause history stay. | অস্থায়ী ফাইল (থাম্বনেইল, অডিও বাফার, সাম্প্রতিক তালিকা) মুছে যাবে। আপনার সেটিংস, প্রোফাইল, পড়ার হিসাব, মিক্স ও বিরতির ইতিহাস থাকবে। | actions.js |
| 266 | Clear cache | ক্যাশ ক্লিয়ার | actions.js, views2.js |
| 267 | Cache cleared | ক্যাশ মুছে ফেলা হয়েছে | actions.js |
| 268 | Go to | যান | actions.js |
| 269 | Go | যান | actions.js |
| 270 | Mindful Pause | মাইন্ডফুল বিরতি | actions.js, views3.js |
| 271 | Just stop · pick a length | শুধু থামুন · কতক্ষণ বাছুন | actions.js |
| 272 | minute | মিনিট | actions.js |
| 273 | Reset all data? | সব ডেটা রিসেট? | actions.js |
| 274 | Every setting, profile, session and mix stored in this browser is deleted. | এই ব্রাউজারে সংরক্ষিত সব সেটিংস, প্রোফাইল, সেশন ও মিক্স মুছে যাবে। | actions.js |
| 275 | Reset done | রিসেট শেষ | actions.js |
| 276 | No Extra Emergency Grant left today | আজ আর কোনো বাড়তি জরুরি সময় বাকি নেই | actions.js |
| 277 | Ended — only the time actually used was deducted | শেষ — শুধু যতটুকু খরচ হয়েছে ততটুকুই কাটা হয়েছে | actions.js |
| 278 | Self-Lock PIN | Self-Lock PIN | actions.js, views3.js |
| 279 | Enter your current PIN to set a new one | নতুন PIN সেট করতে বর্তমান PIN দিন | actions.js |
| 280 | Type RECOVERY exactly (uppercase) | ঠিক এভাবে লিখুন: RECOVERY (বড় হাতের অক্ষরে) | actions.js |
| 281 | Device authentication | ডিভাইস যাচাইকরণ | actions.js |
| 282 | Confirm it's you with your fingerprint or screen lock (Android BiometricPrompt, simulated). | আপনার ফিঙ্গারপ্রিন্ট বা স্ক্রিন লক দিয়ে নিশ্চিত করুন (Android BiometricPrompt, ডেমো)। | actions.js |
| 283 | Use fingerprint | ফিঙ্গারপ্রিন্ট দিন | actions.js, core.js |
| 284 | Fail (demo) | ব্যর্থ করান (ডেমো) | actions.js |
| 285 | Recovery | রিকভারি | actions.js |
| 286 | This phone has no screen lock or fingerprint to check. Type | এই ফোনে যাচাই করার মতো কোনো স্ক্রিন লক বা ফিঙ্গারপ্রিন্ট নেই। লিখুন | actions.js |
| 287 | to confirm you mean to proceed — this confirms intent, it is not an identity check. | — এতে শুধু নিশ্চিত হওয়া যায় যে আপনি সত্যিই এগোতে চান, এটা পরিচয় যাচাই নয়। | actions.js |
| 288 | Confirm | নিশ্চিত | actions.js, core.js |
| 289 | PIN saved | PIN সেভ হয়েছে | actions.js |
| 290 | Set New PIN | নতুন PIN সেট করুন | actions.js |
| 291 | show or hide | দেখান বা লুকান | actions.js |
| 292 | Choose a 5-digit PIN. Nothing is saved yet. | ৫ সংখ্যার একটি PIN বাছুন। এখনো কিছু সেভ হয়নি। | actions.js |
| 293 | Now enter the same 5 digits again. | এবার একই ৫ সংখ্যা আবার দিন। | actions.js |
| 294 | Saved. Your fingerprint preference was kept. | সেভ হয়েছে। আপনার ফিঙ্গারপ্রিন্ট পছন্দ অপরিবর্তিত আছে। | actions.js |
| 295 | New PIN | নতুন PIN | actions.js |
| 296 | Confirm PIN | PIN আবার দিন | actions.js |
| 297 | Backspace | মুছুন | actions.js |
| 298 | Saving… | সেভ হচ্ছে… | actions.js |
| 299 | Next | পরবর্তী | actions.js, views1.js, views3.js |
| 300 | 5 digits · copy/paste is off · you confirm them on the next step. | ৫ সংখ্যা · কপি/পেস্ট বন্ধ · পরের ধাপে আবার দিয়ে নিশ্চিত করবেন। | actions.js |
| 301 | 5 digits · copy/paste is off · nothing is saved until you tap Save. | ৫ সংখ্যা · কপি/পেস্ট বন্ধ · Save না চাপা পর্যন্ত কিছু সেভ হয় না। | actions.js |
| 302 | The two PINs don't match — start again with a new PIN | দুটো PIN মিলেনি — নতুন করে আবার দিন | actions.js |
| 303 | Phone restarted (simulated) — Self PIN retry counter and lockout cleared | ফোন রিস্টার্ট হয়েছে (ডেমো) — Self PIN-এর ভুলের হিসাব ও লক মুছে গেছে | actions.js |
| 304 | No audio files in that folder | ওই ফোল্ডারে কোনো অডিও ফাইল নেই | actions.js |
| 305 | Something went wrong — see console | কিছু একটা ভুল হয়েছে — কনসোল দেখুন | actions.js |
| 306 | Demo · offline | ডেমো · অফলাইন | audio.js, views1.js |
| 307 | Live stream | লাইভ স্ট্রিম | audio.js, views1.js |
| 308 | Limit reached — 3 mixes | সর্বোচ্চ ৩টি মিক্স — জায়গা নেই | audio.js |
| 309 | Replace or delete an existing mix before saving a new one. | নতুন মিক্স সেভ করতে আগে পুরোনো একটি বদলান বা মুছে ফেলুন। | audio.js |
| 310 | sounds | সাউন্ড | audio.js, views1.js |
| 311 | Save current mix | এই মিক্স সেভ করুন | audio.js |
| 312 | Mix name | মিক্সের নাম | audio.js |
| 313 | Update | আপডেট | audio.js |
| 314 | Save as a new mix | নতুন মিক্স হিসেবে সেভ করুন | audio.js |
| 315 | Demo audio could not be created | ডেমো অডিও তৈরি করা যায়নি | audio.js |
| 316 | Stream unavailable (offline or blocked) — switched to the demo audio | স্ট্রিম পাওয়া যাচ্ছে না (অফলাইন বা ব্লক) — ডেমো অডিওতে চলে এসেছে | audio.js |
| 317 | Quran audio could not be played | কুরআন অডিও চালানো যায়নি | audio.js |
| 318 | This file could not be decoded by the browser | এই ফাইলটি চালানো যায়নি | audio.js |
| 319 | Strict Focus demo session ended | স্ট্রিক্ট ফোকাস ডেমো সেশন শেষ | core.js |
| 320 | Device authentication failed | পরিচয় যাচাই হয়নি | core.js |
| 321 | Try Again | আবার চেষ্টা করুন | core.js |
| 322 | Set a Self-Lock PIN first (Settings → Commitment & Security) | আগে Self-Lock PIN সেট করুন | core.js |
| 323 | Too many attempts · try again in | অনেকবার ভুল হয়েছে · আবার চেষ্টা করুন | core.js |
| 324 | s | সে | core.js |
| 325 | 5-digit Self-Lock PIN | ৫ সংখ্যার Self-Lock PIN | core.js |
| 326 | or fingerprint | বা ফিঙ্গারপ্রিন্ট | core.js |
| 327 | Forgot PIN? Recover access | PIN ভুলে গেছেন? অ্যাক্সেস ফিরে পান | core.js |
| 328 | Incorrect PIN | ভুল PIN | core.js |
| 329 | . Forgot it? Recover below. | . ভুলে গেছেন? নিচ থেকে ফিরে পান। | core.js |
| 330 | Fingerprint | ফিঙ্গারপ্রিন্ট | core.js |
| 331 | Touch the sensor (simulated Android BiometricPrompt) | সেন্সরে আঙুল রাখুন (Android BiometricPrompt-এর ডেমো) | core.js |
| 332 | Protection OFF | সুরক্ষা বন্ধ | core.js |
| 333 | Protection paused | সুরক্ষা এখন বিরতিতে | core.js |
| 334 | Protection turned itself off:  | সুরক্ষা নিজে থেকেই বন্ধ হয়ে গেছে:  | core.js |
| 335 | Private DNS changed | Private DNS বদলে গেছে | core.js |
| 336 | Accessibility service not running | Accessibility সার্ভিস চলছে না | core.js |
| 337 | Display-over permission revoked | অন্য অ্যাপের উপরে দেখানোর পারমিশন বাতিল হয়েছে | core.js |
| 338 | Turning protection off needs your Self-Lock PIN | সুরক্ষা বন্ধ করতে Self-Lock PIN লাগবে | core.js |
| 339 | System | সিস্টেম | core.js |
| 340 |  (tomorrow) |  (আগামীকাল) | device.js |
| 341 | Attempt | চেষ্টা | device.js |
| 342 | of | / | device.js |
| 343 | Strict Focus | স্ট্রিক্ট ফোকাস | device.js, views1.js, views3.js |
| 344 | Strict Focus is on. No other app can be used until the timer ends — Phone, Contacts, Messages and Camera stay open. | স্ট্রিক্ট ফোকাস চালু আছে। টাইমার শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না — শুধু Phone, Contacts, Messages ও Camera খোলা থাকবে। | device.js |
| 345 | A Strict Focus session is running. No other app can be used until the timer ends — Phone, Contacts, Messages and Camera stay open. | স্ট্রিক্ট ফোকাস সেশন চলছে। টাইমার শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না — শুধু Phone, Contacts, Messages ও Camera খোলা থাকবে। | device.js |
| 346 | End the demo · back to Strict Focus | ডেমো শেষ · স্ট্রিক্ট ফোকাসে ফিরে যান | device.js |
| 347 | Back to the session | সেশনে ফিরে যান | device.js |
| 348 | End once a day | দিনে একবার শেষ করা যায় | device.js |
| 349 | Study Mode | স্টাডি মোড | device.js, views1.js, views2.js (obj) |
| 350 | A Focus session is running. Only your Allowed Apps can be used until the session ends — Phone, Contacts, Messages and Camera are always allowed. | ফোকাস সেশন চলছে। সেশন শেষ না হওয়া পর্যন্ত শুধু Allowed Apps ব্যবহার করা যাবে — Phone, Contacts, Messages ও Camera সবসময় খোলা থাকে। | device.js |
| 351 | A study break is running. Only your Allowed Apps can be used until it ends — Phone, Contacts, Messages and Camera are always allowed. | পড়ার বিরতি চলছে। শেষ না হওয়া পর্যন্ত শুধু Allowed Apps ব্যবহার করা যাবে — Phone, Contacts, Messages ও Camera সবসময় খোলা থাকে। | device.js |
| 352 | Back to Study | স্টাডিতে ফিরুন | device.js |
| 353 | Go home | হোমে যান | device.js |
| 354 | End break with PIN | PIN দিয়ে বিরতি শেষ করুন | device.js |
| 355 | Safety Mode is on | Safety Mode চালু | device.js |
| 356 |  stays closed while Safety Mode is on (until  |  Safety Mode চালু থাকা পর্যন্ত বন্ধ থাকবে ( | device.js |
| 357 | Open Calm Space | Calm Space খুলুন | device.js |
| 358 | Keep Me Out | কিপ মি আউট | device.js, views3.js |
| 359 |  stays closed until  |  বন্ধ থাকবে  | device.js |
| 360 |  · Panic Mode |  · Panic Mode | device.js |
| 361 | . Release with your Self-Lock PIN draws from the Emergency Allowance. | । Self-Lock PIN দিয়ে ছাড়লে জরুরি সময় থেকে মিনিট কাটে। | device.js |
| 362 | Release with PIN | PIN দিয়ে ছাড়ুন | device.js, views3.js |
| 363 | Blocked by Focus Profile | Focus Profile এই অ্যাপ ব্লক করেছে | device.js |
| 364 | ” is active until  | ” চালু আছে  | device.js |
| 365 |  stays closed until the window ends. |  ওই সময় শেষ না হওয়া পর্যন্ত বন্ধ থাকবে। | device.js |
| 366 |  Notifications are muted while it runs. |  এই সময়ে নোটিফিকেশন নীরব থাকবে। | device.js |
| 367 | Bypass with PIN | PIN দিয়ে এখনই খুলুন | device.js |
| 368 | Blocked by App Blocker | App Blocker এই অ্যাপ ব্লক করেছে | device.js |
| 369 |  is blocked entirely. Limits and blocks reset only when you change them. |  পুরো ব্লক। লিমিট ও ব্লক শুধু আপনি বদলালে বদলায়। | device.js |
| 370 | Unlock with PIN | PIN দিয়ে আনলক করুন | device.js |
| 371 | Daily limit reached | আজকের লিমিট শেষ | device.js |
| 372 | of | এর মধ্যে | device.js, views1.js, views3.js |
| 373 | min today. The limit resets at midnight. | মিনিট আজ। লিমিট মাঝরাতে আবার শুরু হয়। | device.js |
| 374 | minutes drawn from the Emergency Allowance | জরুরি সময় থেকে নেওয়া মিনিট | device.js |
| 375 | blocked apps | ব্লক করা অ্যাপ | device.js |
| 376 | Temporary Bypass | সাময়িক বাইপাস | device.js |
| 377 | ” is active. Minutes you draw from the Emergency Allowance lift this profile. | ” চালু আছে। জরুরি সময় থেকে নেওয়া মিনিট পর্যন্ত এই প্রোফাইল সরিয়ে রাখা হবে। | device.js |
| 378 | Lift Reels & Shorts blocking for the minutes you draw from the Emergency Allowance. | জরুরি সময় থেকে নেওয়া মিনিটের জন্য Reels & Shorts ব্লক সরিয়ে রাখা হবে। | device.js |
| 379 | Reels & Shorts | রিলস ও শর্টস | device.js, views1.js, views2.js |
| 380 |  is paused |  এখন বিরতিতে | device.js |
| 381 | Focus Harbor is protecting your focus. Reels & Shorts stay closed — the rest of  | Focus Harbor আপনার ফোকাস রক্ষা করছে। Reels ও Shorts বন্ধ থাকবে —  | device.js |
| 382 |  keeps working. |  বাকি সব চলবে। | device.js |
| 383 | Safety Mode is on — the first attempt locks. No other app can be used until the countdown ends. | Safety Mode চালু — প্রথম চেষ্টাতেই লক। কাউন্টডাউন শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না। | device.js |
| 384 | Third attempt. No other app can be used until the countdown ends. | তৃতীয় চেষ্টা। কাউন্টডাউন শেষ না হওয়া পর্যন্ত অন্য কোনো অ্যাপ ব্যবহার করা যাবে না। | device.js, views2.js |
| 385 | Lock finished — you're back on Home | লক শেষ — আপনি আবার হোমে | device.js |
| 386 | Unlock 10 min with PIN | PIN দিয়ে ১০ মিনিট আনলক | device.js, views2.js |
| 387 | ” just started — it runs until  | ” শুরু হয়েছে — চলবে  | device.js |
| 388 | stays closed while the phone is locked | ফোন লক থাকা অবস্থায় বন্ধ থাকে | device.js |
| 389 | key left today | আজ ১টি কী বাকি | device.js |
| 390 | keys left · next tomorrow | আর কী নেই · পরেরটি আগামীকাল | device.js |
| 391 | Wave preset | Wave প্রিসেট | device.js |
| 392 | End early · Self-Lock PIN | আগেই শেষ করুন · Self-Lock PIN | device.js |
| 393 | Slide to exit — spends today’s parachute key | স্লাইড করে বের হান — আজকের প্যারাসুট কী খরচ হবে | device.js |
| 394 | SLIDE TO EXIT | স্লাইড করে বের হান | device.js |
| 395 | tap to play, swipe left or right to change | প্লে করতে ট্যাপ, বদলাতে বাঁয়ে বা ডানে সোয়াইপ | device.js |
| 396 | Redirected in place | পেজ বদলে দেওয়া হয়েছে | device.js |
| 397 | is on your blocked list. The browser stays open — this tab now shows your redirect site instead. | আপনার ব্লক তালিকায় আছে। ব্রাউজার খোলা থাকে — এই ট্যাবে এখন আপনার রিডাইরেক্ট সাইট দেখাচ্ছে। | device.js |
| 398 | A page from your redirect site would load here. | আপনার রিডাইরেক্ট সাইটের একটি পেজ এখানে লোড হতো। | device.js |
| 399 | This site can't be reached | সাইটটি খোলা যাচ্ছে না | device.js |
| 400 | is blocked by AdGuard Family DNS (Private DNS). Nothing was loaded — the request never left your phone with a result. | AdGuard Family DNS (Private DNS) এই সাইট ব্লক করেছে। কিছুই লোড হয়নি। | device.js |
| 401 | Closed immediately | সঙ্গে সঙ্গে বন্ধ করা হয়েছে | device.js |
| 402 | On-device detection flagged this page. Focus Harbor exited it. | ফোনেই করা পরীক্ষায় এই পেজ ধরা পড়েছে। Focus Harbor এটি বন্ধ করে দিয়েছে। | device.js |
| 403 | Blurred by on-device detection · tap to reveal | ফোনেই করা পরীক্ষায় ঝাপসা করা হয়েছে · দেখতে ট্যাপ করুন | device.js |
| 404 | Loads normally — nothing blocks this site. | স্বাভাবিকভাবে লোড হয় — এই সাইট কিছুই ব্লক করে না। | device.js |
| 405 | Search or type URL | খুঁজুন বা URL লিখুন | device.js |
| 406 | URL | URL | device.js |
| 407 | Comments | কমেন্ট | device.js |
| 408 | Close app | অ্যাপ বন্ধ | device.js |
| 409 | Swipe (scroll) | সোয়াইপ (স্ক্রল) | device.js |
| 410 | Guest | অতিথি | views1.js, views3.js |
| 411 | Assalamu Alaikum | আসসালামু আলাইকুম | views1.js, views3.js |
| 412 | Good morning | শুভ সকাল | views1.js |
| 413 | Good afternoon | শুভ দুপুর | views1.js |
| 414 | Good evening | শুভ সন্ধ্যা | views1.js |
| 415 | Good night | শুভ রাত্রি | views1.js |
| 416 | Find your calm. Protect your focus. | শান্তি খুঁজুন। ফোকাস রক্ষা করুন। | views1.js |
| 417 | Language | ভাষা | views1.js, views2.js, views3.js |
| 418 | tap to switch | বদলাতে ট্যাপ করুন | views1.js |
| 419 | Theme | থিম | views1.js |
| 420 | Productivity Overview | প্রোডাক্টিভিটি ওভারভিউ | views1.js, views3.js |
| 421 | Screen time | স্ক্রিন টাইম | views1.js, views3.js |
| 422 | Enable Usage Access to see this | এটি দেখতে Usage Access দিন | views1.js |
| 423 | Your first day — stats appear as you use apps | আপনার প্রথম দিন — অ্যাপ ব্যবহার করলে পরিসংখ্যান আসবে | views1.js |
| 424 | No usage yesterday | গতকালের ব্যবহার নেই | views1.js |
| 425 | vs yesterday | গতকালের তুলনায় | views1.js, views3.js |
| 426 | Time saved | সময় সাশ্রয় | views1.js, views3.js |
| 427 | Paused for | বিরতি | views1.js |
| 428 | Your focus space is protected. | আপনার ফোকাস স্পেস সুরক্ষিত। | views1.js |
| 429 | Tap to start protecting your focus. | ফোকাস রক্ষা শুরু করতে ট্যাপ করুন। | views1.js |
| 430 | Private DNS not set | Private DNS এখনো বসানো হয়নি | views1.js |
| 431 | Private DNS active | Private DNS চালু আছে | views1.js |
| 432 | Permissions incomplete | সব পারমিশন দেওয়া হয়নি | views1.js |
| 433 | Permissions complete | সব পারমিশন দেওয়া আছে | views1.js |
| 434 | Private DNS was changed. | Private DNS বদলে গেছে। | views1.js |
| 435 | Accessibility service stopped. | Accessibility সার্ভিস বন্ধ হয়ে গেছে। | views1.js |
| 436 | Display-over permission was revoked. | অন্য অ্যাপের উপরে দেখানোর পারমিশন বাতিল হয়েছে। | views1.js |
| 437 | Protection turned itself off so it can't pretend to protect you. | তাই সুরক্ষা নিজে থেকেই বন্ধ হয়ে গেছে — যাতে ভুল বোঝানো না হয়। | views1.js |
| 438 | Fix now | এখনই ঠিক করুন | views1.js |
| 439 | Phone locked | ফোন লক | views1.js |
| 440 | until | পর্যন্ত | views1.js, views3.js |
| 441 | Lock screen | লক স্ক্রিন | views1.js, views3.js |
| 442 | Study Goal | পড়ার লক্ষ্য | views1.js |
| 443 | Set a study goal | পড়ার লক্ষ্য ঠিক করুন | views1.js |
| 444 | minutes remaining • Tap to open Study | মিনিট বাকি • পড়াশোনা খুলতে ট্যাপ করুন | views1.js |
| 445 | Quick Access | কুইক অ্যাক্সেস | views1.js |
| 446 | Customize | কাস্টমাইজ | views1.js |
| 447 | <b>Blocking is not working.</b> | <b>ব্লকিং কাজ করছে না।</b> | views1.js |
| 448 | Something needs attention. | কোথাও একটা সমস্যা আছে। | views1.js |
| 449 | Protection Overview | সুরক্ষা ওভারভিউ | views1.js, views2.js |
| 450 | live · verified state | লাইভ · যাচাই করা অবস্থা | views1.js |
| 451 | Main Protection | মূল সুরক্ষা | views1.js |
| 452 | Paused | বিরতিতে | views1.js, views3.js |
| 453 | Private DNS | Private DNS | views1.js, views2.js |
| 454 | Accessibility | Accessibility | views1.js, views2.js |
| 455 | Protection | সুরক্ষা | views1.js, views2.js |
| 456 | Pause protection | সুরক্ষা বিরতিতে দিন | views1.js |
| 457 | App Blocker | অ্যাপ ব্লকার | views1.js, views1.js (obj), views2.js |
| 458 | blocked | ব্লক | views1.js |
| 459 | with daily limits | দৈনিক লিমিট | views1.js |
| 460 | No apps configured yet | এখনো কোনো অ্যাপ বাছা হয়নি | views1.js |
| 461 | Limits reset at midnight | লিমিট মাঝরাতে আবার শুরু হয় | views1.js |
| 462 | Manage apps | অ্যাপ বাছুন | views1.js |
| 463 | Focus Profile | ফোকাস প্রোফাইল | views1.js |
| 464 | now | এখন | views1.js |
| 465 | No profiles yet | এখনো কোনো প্রোফাইল নেই | views1.js |
| 466 | profiles | প্রোফাইল | views1.js, views2.js, views3.js |
| 467 | Most restrictive rule wins | সবচেয়ে কঠোর নিয়মটিই খাটবে | views1.js |
| 468 | Edit profiles | প্রোফাইল বদলান | views1.js |
| 469 | surfaces | সারফেস | views1.js |
| 470 | strikes → 10s lock | বার চেষ্টা → ১০ সেকেন্ড লক | views1.js |
| 471 | All surfaces | সব জায়গা | views1.js |
| 472 | of 7 components need repair | এর মধ্যে ৭টি অংশ ঠিক করা দরকার | views1.js |
| 473 | Every required component is working | যা যা দরকার, সব ঠিকঠাক চলছে | views1.js |
| 474 | Healthy | সব ঠিক | views1.js, views3.js |
| 475 | Needs attention | খেয়াল দরকার | views1.js, views3.js |
| 476 | Error | ত্রুটি | views1.js |
| 477 | On | চালু | views1.js, views3.js |
| 478 | Default on | ডিফল্ট চালু | views1.js |
| 479 | Off | বন্ধ | views1.js, views2.js, views3.js |
| 480 | active | সক্রিয় | views1.js |
| 481 | None | নেই | views1.js |
| 482 | Active | চালু | views1.js, views2.js, views3.js |
| 483 | Permission | অনুমতি | views1.js |
| 484 | No card here — Customize moves one back | এখানে কোনো কার্ড নেই — Customize থেকে একটা আনুন | views1.js |
| 485 | Focus tools | ফোকাস টুলস | views1.js |
| 486 | More focus tools | আরও ফোকাস টুলস | views1.js |
| 487 | Focus Hub | ফোকাস হাব | views1.js |
| 488 | Hold and drag to reorder | ধরে টেনে সাজান | views1.js, views3.js |
| 489 | To More focus tools | আরও ফোকাস টুলসে | views1.js |
| 490 | To Focus tools | ফোকাস টুলসে | views1.js |
| 491 | The sliders icon on the Focus Hub opens this screen. Hold the 6-dot handle and drag a card to reorder; a card's button moves it between Focus tools and More focus tools. Reset brings the preset back. | ফোকাস হাবের স্লাইডারস আইকন থেকে এই স্ক্রিন খোলে। ৬-ডট হ্যান্ডেল ধরে টেনে কার্ডের ক্রম বদলান; কার্ডের বাটন সেটাকে Focus tools আর More focus tools-এর মধ্যে নেয়। Reset প্রিসেট ফেরত আনে। | views1.js |
| 492 | Card order | কার্ডের ক্রম | views1.js |
| 493 | Focus tools shows its cards first on the Focus Hub, More focus tools under them — each group keeps the order of this list. | ফোকাস হাবে আগে Focus tools-এর কার্ড, তার নিচে More focus tools — দুটো গ্রুপই এই তালিকার ক্রম রাখে। | views1.js |
| 494 | Customize Focus Hub | ফোকাস হাব কাস্টমাইজ | views1.js |
| 495 | Pomodoro | পোমোডোরো | views1.js |
| 496 | Focus minutes | কত মিনিট ফোকাস | views1.js |
| 497 | Freeform | নির্দিষ্ট বিষয় ছাড়া | views1.js |
| 498 | Focus | ফোকাস | views1.js |
| 499 | break | বিরতি | views1.js |
| 500 | Allowed apps | Allowed Apps | views1.js |
| 501 | usable during sessions and breaks | সেশন ও বিরতিতে ব্যবহারযোগ্য | views1.js |
| 502 | None yet — add them in Study settings | এখনো নেই — স্টাডি সেটিংসে যোগ করুন | views1.js |
| 503 | Muted during study sessions | পড়ার সেশনে নোটিফিকেশন বন্ধ থাকে | views1.js |
| 504 | Notifications still arrive while you study | পড়ার সময়ও নোটিফিকেশন আসে | views1.js |
| 505 | Start session | সেশন শুরু | views1.js |
| 506 | Study Timer · Pomodoro | স্টাডি টাইমার · Pomodoro | views1.js |
| 507 | Strict Focus mode | স্ট্রিক্ট ফোকাস মোড | views1.js, views3.js |
| 508 | Session | সেশন | views1.js |
| 509 | Resume | আবার শুরু | views1.js |
| 510 | Strict Focus · no pausing | স্ট্রিক্ট ফোকাস · থামানো যাবে না | views1.js |
| 511 | Pause | বিরতি | views1.js, views3.js |
| 512 | Strict Focus · ends with the timer | স্ট্রিক্ট ফোকাস · টাইমার শেষে | views1.js |
| 513 | Open session screen | সেশন স্ক্রিন খুলুন | views1.js |
| 514 | During the break only your Allowed Apps are usable. | বিরতিতে শুধু Allowed Apps ব্যবহার করা যাবে। | views1.js |
| 515 | No session running | এখন কোনো সেশন চলছে না | views1.js |
| 516 | Start one from the Study timer. | স্টাডি টাইমার থেকে একটি সেশন শুরু করুন। | views1.js |
| 517 | Back to Study | Study-এ ফিরে যান | views1.js |
| 518 | Focusing | ফোকাস চলছে | views1.js |
| 519 | Calm sound | শান্ত সাউন্ড | views1.js, views3.js |
| 520 | Paused | থামানো | views1.js |
| 521 | Today | আজ | views1.js, views3.js |
| 522 | Rotate the screen | স্ক্রিন ঘোরান | views1.js, views3.js |
| 523 | Hold 3 seconds to end the session | সেশন শেষ করতে ৩ সেকেন্ড ধরে রাখুন | views1.js |
| 524 | Minimize — back to Study | ছোট করে Study-তে ফিরে যান | views1.js |
| 525 | Minimize | ছোট করে রাখুন | views1.js |
| 526 | Before we start | শুরু করার আগে | views1.js |
| 527 | min focus | মিনিট ফোকাস | views1.js |
| 528 | long break | বড় বিরতি | views1.js |
| 529 | min after | মিনিট | views1.js |
| 530 | sessions. During breaks only these apps are usable: | সেশনের পর। বিরতিতে শুধু এই অ্যাপগুলো চলবে: | views1.js |
| 531 | No apps allowed yet | এখনো কোনো অ্যাপ চলবে না | views1.js |
| 532 | Strict Focus — no early end, no pause, no other apps · one bypass a day | স্ট্রিক্ট ফোকাস — আগে শেষ নয়, পজ নয়, অন্য অ্যাপ নয় · দিনে একবার বাইপাস | views1.js |
| 533 | Continue | এগিয়ে যান | views1.js |
| 534 | Begin | শুরু | views1.js |
| 535 | Study settings | স্টাডি সেটিংস | views1.js |
| 536 | stopped early | আগেই থামানো | views1.js |
| 537 | planned | পরিকল্পনা অনুযায়ী | views1.js |
| 538 | Break | বিরতি | views1.js |
| 539 | Edit entry | এন্ট্রি বদলান | views1.js |
| 540 | Delete entry | এন্ট্রি মুছে ফেলুন | views1.js |
| 541 | Manual | নিজে লগ করা | views1.js |
| 542 | Timed | টাইমারে | views1.js |
| 543 | Yesterday | গতকাল | views1.js |
| 544 | Today · resets at 4 AM | আজ · ভোর ৪টায় রিসেট | views1.js |
| 545 | You studied | আজ পড়েছেন | views1.js |
| 546 | Nothing studied yet today | আজ এখনো কিছু পড়া হয়নি | views1.js |
| 547 | Complete a Focus session or log time manually | একটি ফোকাস সেশন শেষ করুন, অথবা নিজে হাতে সময় লগ করুন | views1.js |
| 548 | Manual Log | নিজে লগ করা সময় | views1.js |
| 549 | Add study time without a timer. | টাইমার না চালিয়ে পড়ার সময় যোগ করুন। | views1.js |
| 550 | last 7 days | শেষ ৭ দিন | views1.js |
| 551 | last 30 days | শেষ ৩০ দিন | views1.js |
| 552 | Last 7 days | শেষ ৭ দিন | views1.js |
| 553 | Last 30 days | শেষ ৩০ দিন | views1.js |
| 554 | Study time | পড়ার সময় | views1.js, views3.js |
| 555 | timed | টাইমড | views1.js, views3.js |
| 556 | manual | ম্যানুয়াল | views1.js, views3.js |
| 557 | Weekly log | সাপ্তাহের হিসাব | views1.js |
| 558 | last 7 study days | শেষ ৭টি পড়ার দিন | views1.js |
| 559 | Subject share | বিষয় অনুযায়ী ভাগ | views1.js |
| 560 | No study time yet today | আজ এখনো পড়ার সময় নেই | views1.js |
| 561 | No study time in the last 7 days | শেষ ৭ দিনে কোনো পড়া হয়নি | views1.js |
| 562 | No study time in the last 30 days | শেষ ৩০ দিনে পড়ার সময় নেই | views1.js |
| 563 | Timeline | টাইমলাইন | views1.js |
| 564 | last 7 study days · sessions + breaks | শেষ ৭ স্টাডি দিন · সেশন + বিরতি | views1.js |
| 565 | Nothing logged in the last 7 days | শেষ ৭ দিনে কিছু লগ করা হয়নি | views1.js |
| 566 | Complete a Focus session or add a manual log. | একটি ফোকাস সেশন শেষ করুন বা ম্যানুয়াল লগ যোগ করুন। | views1.js |
| 567 | Daily goal | দৈনিক লক্ষ্য | views1.js |
| 568 | to go | বাকি | views1.js |
| 569 | about | প্রায় | views1.js |
| 570 | sessions of | সেশন | views1.js |
| 571 | Goal reached — every extra minute is a bonus. | লক্ষ্য পূরণ — এর পরের প্রতিটি মিনিট বোনাস। | views1.js |
| 572 | Change goal | লক্ষ্য বদলান | views1.js |
| 573 | Days you hit your goal | যে দিনগুলোতে লক্ষ্য পূরণ হয়েছে | views1.js |
| 574 | Weekly target = daily goal × 7. | সাপ্তাহিক লক্ষ্য = দৈনিক লক্ষ্য × ৭। | views1.js |
| 575 | Subjects this week | এই সপ্তাহের বিষয় | views1.js |
| 576 | Tap the pencil to rename a subject or pick its colour. | নাম বদলাতে বা রঙ বাছতে পেন্সিলে ট্যাপ করুন। | views1.js |
| 577 | No subjects yet | এখনো কোনো বিষয় নেই | views1.js |
| 578 | Add one, then pick it as the Subject before a session. | আগে একটি যোগ করুন, তারপর সেশন শুরুর আগে সেটিই Subject হিসেবে বাছুন। | views1.js |
| 579 | Add subject | বিষয় যোগ করুন | views1.js |
| 580 | Add a task… | নতুন কাজ লিখুন… | views1.js |
| 581 | New task | নতুন কাজ | views1.js |
| 582 | Add task | কাজ যোগ করুন | views1.js |
| 583 | done | হয়েছে | views1.js |
| 584 | Clear completed | শেষ হওয়াগুলো মুছুন | views1.js |
| 585 | Toggle task | কাজ টিক/আনটিক | views1.js |
| 586 | Delete task | কাজ মুছুন | views1.js |
| 587 | No tasks yet | এখনো কোনো কাজ নেই | views1.js |
| 588 | Add what you will study next. | পরে কী পড়বেন তা যোগ করুন। | views1.js |
| 589 | No subjects yet — saved as Freeform | এখনো কোনো বিষয় নেই — বিষয় ছাড়া সেভ হবে | views1.js |
| 590 | Duration | কতক্ষণ | views1.js |
| 591 | Study days run 4 AM to 4 AM. | পড়ার "দিন" গোনা হয় ভোর ৪টা থেকে পরের দিন ভোর ৪টা পর্যন্ত। | views1.js |
| 592 | You are editing an entry you added today — its minutes and subject can change. | আপনি আজ নিজে যোগ করা একটি এন্ট্রি বদলাচ্ছেন — মিনিট আর বিষয় বদলানো যাবে। | views1.js |
| 593 | Saved as | সেভ হবে | views1.js |
| 594 | Timeline and Insights always show it separately from timer-tracked time. | Timeline ও Insights-এ সবসময় টাইমার-ট্র্যাকড সময় থেকে আলাদা দেখানো হয়। | views1.js |
| 595 | Update entry | এন্ট্রি আপডেট করুন | views1.js |
| 596 | Save entry | সেভ করুন | views1.js |
| 597 | Today's manual entries | আজকের ম্যানুয়াল এন্ট্রি | views1.js |
| 598 | Log study time | পড়ার সময় যোগ করুন | views1.js |
| 599 | Daily Study Goal | দৈনিক পড়ার লক্ষ্য | views1.js |
| 600 | Study Timer | স্টাডি টাইমার | views1.js |
| 601 | running — stop first | চলছে — আগে থামান | views1.js |
| 602 | Long break every | বড় বিরতি | views1.js |
| 603 | sessions | সেশন | views1.js, views3.js |
| 604 | Allowed Apps | Allowed Apps | views1.js, views2.js |
| 605 | Apps usable during Study Mode sessions and breaks. | স্টাডি সেশন ও বিরতিতে ব্যবহারযোগ্য অ্যাপ। | views1.js |
| 606 | Phone, Contacts, Messages and Camera are always allowed — never blocked. | Phone, Contacts, Messages ও Camera সবসময় অনুমোদিত — কখনো ব্লক হয় না। | views1.js |
| 607 | Timer presets (25 · 5 · 15 · every 4), the daily goal (4h) and the Allowed Apps list go back to the defaults. Sessions, subjects and to-dos stay. | টাইমার প্রিসেট (২৫ · ৫ · ১৫ · প্রতি ৪), দৈনিক লক্ষ্য (৪ ঘণ্টা) আর Allowed Apps তালিকা ডিফল্টে ফিরে যাবে। সেশন, বিষয় আর টু-ডু থাকবে। | views1.js |
| 608 | Study Settings | স্টাডি সেটিংস | views1.js, views2.js |
| 609 | Nothing playing | কিছু বাজছে না | views1.js |
| 610 | My Audio volume | My Audio ভলিউম | views1.js |
| 611 | Play | চালান | views1.js |
| 612 | Remove from the player | প্লেয়ার থেকে সরান | views1.js |
| 613 | Quran | কুরআন | views1.js |
| 614 | volume | ভলিউম | views1.js |
| 615 | Remove | সরান | views1.js, views2.js |
| 616 | No sounds in the mix yet — add from the library. | মিক্সে এখনো কোনো সাউন্ড নেই — লাইব্রেরি থেকে যোগ করুন। | views1.js |
| 617 | paused | বিরতি | views1.js |
| 618 | My Audio | আমার অডিও | views1.js |
| 619 | tap a preset or any sound | একটি প্রিসেট বা যেকোনো সাউন্ডে ট্যাপ করুন | views1.js |
| 620 | Quran Audio — open | কুরআন অডিও — খুলুন | views1.js |
| 621 | My Audio — open | আমার অডিও — খুলুন | views1.js |
| 622 | In this mix | এই মিক্সে | views1.js |
| 623 | Save this mix | এই মিক্স সেভ করুন | views1.js |
| 624 | Clear all | সব মুছুন | views1.js |
| 625 | Master | মাস্টার | views1.js |
| 626 | Master volume | মাস্টার ভলিউম | views1.js |
| 627 | Quran Audio options | কুরআন অডিও অপশন | views1.js |
| 628 | Open the mixer | মিক্সার খুলুন | views1.js |
| 629 | Shuffle: a surprise mix of 2–3 random sounds | Shuffle: ২–৩টি এলোমেলো সাউন্ডের সারপ্রাইজ মিক্স | views1.js |
| 630 | Stop playback · the mix stays listed | প্লেব্যাক থামান · মিক্স তালিকায় থাকবে | views1.js |
| 631 | About the sources | উৎস সম্পর্কে | views1.js |
| 632 | Live stream: everyayah.com — a sample source for this prototype, needs internet. | লাইভ স্ট্রিম: everyayah.com — এই প্রোটোটাইপের নমুনা উৎস, ইন্টারনেট লাগবে। | views1.js |
| 633 | Demo: a placeholder tone generated on this device, for checking without internet; if the stream fails, the demo plays instead. | ডেমো: এই ডিভাইসে তৈরি একটি প্লেসহোল্ডার টোন, ইন্টারনেট ছাড়া চেক করার জন্য; স্ট্রিম না পেলে ডেমো বাজে। | views1.js |
| 634 | Quran Audio | কুরআন অডিও | views1.js |
| 635 | Resume | রিজিউম | views1.js |
| 636 | Previous surah | আগের সূরা | views1.js |
| 637 | Next surah | পরের সূরা | views1.js |
| 638 | Search surah by <i>name or number</i> | <i>নাম বা নম্বর</i> দিয়ে সূরা খুঁজুন | views1.js |
| 639 | Search surah by name or number | নাম বা নম্বর দিয়ে সূরা খুঁজুন | views1.js |
| 640 | Search surah | সূরা খুঁজুন | views1.js |
| 641 | No surah matches | কোনো সূরা মেলেনি | views1.js |
| 642 | Reciter | রিসাইটার | views1.js |
| 643 | Audio source | অডিও উৎস | views1.js |
| 644 | files | ফাইল | views1.js |
| 645 | Audio | অডিও | views1.js |
| 646 | pick again | আবার বাছুন | views1.js |
| 647 | File | ফাইল | views1.js |
| 648 | Folder | ফোল্ডার | views1.js |
| 649 | Recent | রিসেন্ট | views1.js |
| 650 | Only the files you pick (Storage Access Framework in the app). MP3 / WAV / M4A / OGG. Kept for this session only — files never leave your device. | শুধু আপনি যে ফাইলগুলো বাছবেন। MP3 / WAV / M4A / OGG। শুধু এই সেশনে থাকবে — ফাইল আপনার ডিভাইস ছাড়ে না। | views1.js |
| 651 | Loop | লুপ | views1.js |
| 652 | on | চালু | views1.js, views2.js |
| 653 | off | বন্ধ | views1.js |
| 654 | Nothing loaded — pick a file or a folder; it plays in the player with the mix. | কিছু লোড নেই — ফাইল বা ফোল্ডার বাছুন; মিক্সের সাথে প্লেয়ারে বাজবে। | views1.js |
| 655 | Clear recent | রিসেন্ট মুছুন | views1.js |
| 656 | Nothing played yet — what you play shows up here (10 audios, 3 folders). | এখনো কিছু বাজানো হয়নি — যা বাজাবেন এখানে থাকবে (১০ অডিও, ৩ ফোল্ডার)। | views1.js |
| 657 | my mix | আমার মিক্স | views1.js |
| 658 | preset | প্রিসেট | views1.js, views3.js |
| 659 | mix | মিক্স | views1.js |
| 660 | sound | সাউন্ড | views1.js |
| 661 | my audio | আমার অডিও | views1.js |
| 662 | idle | অপেক্ষমাণ | views1.js |
| 663 | pick a preset below or tap any sound | নিচ থেকে একটি প্রিসেট বাছুন বা যেকোনো সাউন্ডে ট্যাপ করুন | views1.js |
| 664 | Surah · reciter · live stream or demo | সূরা · রিসাইটার · লাইভ স্ট্রিম বা ডেমো | views1.js |
| 665 | Your own files · MP3 / WAV / M4A / OGG | নিজের ফাইল · MP3 / WAV / M4A / OGG | views1.js |
| 666 | My Audio — play your own files | My Audio — নিজের ফাইল চালান | views1.js |
| 667 | Now playing | এখন চলছে | views1.js |
| 668 | Playing | চলছে | views1.js |
| 669 | Idle | অপেক্ষমাণ | views1.js |
| 670 | Adjust in the mixer | মিক্সারে ঠিক করুন | views1.js |
| 671 | playing | চলছে | views1.js |
| 672 | Plays in the background · media notification controls | ব্যাকগ্রাউন্ডে চলে · নোটিফিকেশন কন্ট্রোল | views1.js |
| 673 | Sound Presets | সাউন্ড প্রিসেট | views1.js |
| 674 | Play preset | প্রিসেট চালান | views1.js |
| 675 | Play my mix | আমার মিক্স চালান | views1.js |
| 676 | Ambient Sound Library | অ্যাম্বিয়েন্ট সাউন্ড লাইব্রেরি | views1.js |
| 677 | Search sounds | সাউন্ড খুঁজুন | views1.js |
| 678 | All | সব | views1.js |
| 679 | Sounds you loved | আপনার পছন্দের সাউন্ড | views1.js |
| 680 | Loved | পছন্দ | views1.js |
| 681 | in mix | মিক্সে | views1.js |
| 682 | Love this sound | পছন্দের সাউন্ড | views1.js |
| 683 | Love | পছন্দ | views1.js |
| 684 | No sounds match | কোনো সাউন্ড মেলেনি | views1.js |
| 685 | Credits | ক্রেডিট | views1.js |
| 686 | Wave | ওয়েভ | views1.js |
| 687 | Your personal sound space | আপনার নিজের সাউন্ড স্পেস | views1.js |
| 688 | every day | প্রতিদিন | views1.js |
| 689 | Focus Profile | Focus Profile | views1.js (obj), views2.js, views2.js (obj) |
| 690 | Strict Focus | Strict Focus | views1.js (obj) |
| 691 | Calm Space | Calm Space | views1.js (obj), views2.js (obj), views3.js |
| 692 | Lock My Phone | Lock My Phone | views1.js (obj), views3.js |
| 693 | Study Mode | Study Mode | views1.js (obj) |
| 694 | Clock | ঘড়ি | views1.js (obj) |
| 695 | Keep Me Out | Keep Me Out | views1.js (obj), views2.js |
| 696 | Safety Mode | Safety Mode | views1.js (obj), views3.js |
| 697 | Mindful Scroll | Mindful Scroll | views1.js (obj), views2.js (obj) |
| 698 | Quick Fix | Quick Fix | views1.js (obj) |
| 699 | Live status of every blocker · Quick Fix | প্রতিটি ব্লকারের বর্তমান অবস্থা · দ্রুত মেরামত | views2.js |
| 700 | Protection Settings | সুরক্ষা সেটিংস | views2.js |
| 701 | Main protection · Private DNS · Pause allowance | মূল সুরক্ষা · Private DNS · বিরতির সময় | views2.js |
| 702 | Adult Content Protection | অ্যাডাল্ট কনটেন্ট সুরক্ষা | views2.js, views2.js (obj), views3.js |
| 703 | On-device · selected apps ·  | ফোনেই পরীক্ষা · বাছা অ্যাপ ·  | views2.js |
| 704 | Productivity | প্রোডাক্টিভিটি | views2.js |
| 705 | Goal | লক্ষ্য | views2.js |
| 706 | App Experience | অ্যাপ ব্যবহারের ধরন | views2.js |
| 707 | Appearance | দেখার ধরন | views2.js, views3.js |
| 708 | Splash animation | স্প্ল্যাশ অ্যানিমেশন | views2.js |
| 709 | Storm → shelter at start · Off = logo (light sweep) · first boot always | স্টার্টে ঝড় → আশ্রয় · বন্ধ হলে লোগো (আলোর ঝলক) · প্রথম বুটে সবসময় | views2.js |
| 710 | Notification Settings | নোটিফিকেশন সেটিংস | views2.js, views3.js |
| 711 | Silence apps · during Focus · own alerts | অ্যাপ নীরব · ফোকাসের সময় · নিজের অ্যালার্ট | views2.js |
| 712 | Reorder the Home cards | হোমের কার্ডগুলো সাজান | views2.js |
| 713 | Customize Focus Hub | ফোকাস হাব সাজান | views2.js |
| 714 | Reorder the Focus Hub cards | ফোকাস হাবের কার্ডগুলো সাজান | views2.js |
| 715 | Account & Security | অ্যাকাউন্ট ও নিরাপত্তা | views2.js |
| 716 | Permissions | পারমিশন | views2.js, views3.js |
| 717 | of 8 granted | এর মধ্যে ৮টি দেওয়া | views2.js, views3.js |
| 718 | Commitment & Security | কমিটমেন্ট ও নিরাপত্তা | views2.js, views3.js |
| 719 | Uninstall protection · Commitment Mode · Self-Lock PIN | আনইনস্টল সুরক্ষা · Commitment Mode · Self-Lock PIN | views2.js |
| 720 | Data & Privacy | ডেটা ও গোপনীয়তা | views2.js |
| 721 | Data & Storage | ডেটা ও স্টোরেজ | views2.js |
| 722 | Storage used · clear cache | কত জায়গা নিয়েছে · ক্যাশ মুছুন | views2.js |
| 723 | Privacy Policy | প্রাইভেসি পলিসি | views2.js |
| 724 | What stays on your phone · permissions · no tracking | ফোনে কী থাকে · পারমিশন · কোনো ট্র্যাকিং নেই | views2.js |
| 725 | Settings | সেটিংস | views2.js, views3.js |
| 726 | Storage used by Focus Harbor | Focus Harbor কত জায়গা নিয়েছে | views2.js |
| 727 | Settings, profiles, study log and mixes stay on this phone only — nothing is uploaded. | সেটিংস, প্রোফাইল, স্টাডি লগ ও মিক্স শুধু এই ফোনেই থাকে — কিছুই আপলোড হয় না। | views2.js |
| 728 | App data | অ্যাপের ডেটা | views2.js |
| 729 | Settings · profiles · study log · mixes · pause history | সেটিংস · প্রোফাইল · পড়ার হিসাব · মিক্স · বিরতির ইতিহাস | views2.js |
| 730 | Cache | ক্যাশ | views2.js |
| 731 | Thumbnails · audio buffers · recent lists · temporary files | থাম্বনেইল · অডিও বাফার · সাম্প্রতিক তালিকা · অস্থায়ী ফাইল | views2.js |
| 732 | Cleared | মুছে ফেলা হয়েছে | views2.js |
| 733 | Clearing the cache removes temporary files only — your settings, profiles, study log, mixes and pause history are never touched. The cache fills up again as you use the app. | ক্যাশ ক্লিয়ার করলে শুধু অস্থায়ী ফাইলগুলো মুছে যায় — আপনার সেটিংস, প্রোফাইল, পড়ার হিসাব, মিক্স ও বিরতির ইতিহাস কখনো বদলায় না। অ্যাপ ব্যবহার করতে থাকলে ক্যাশ আবার জমে। | views2.js |
| 734 | In short | সংক্ষেপে | views2.js |
| 735 | Last updated 6 December 2026 · this page is the complete policy | সর্বশেষ হালনাগাদ ৬ ডিসেম্বর ২০২৬ · এই পেজটিই পূর্ণ নীতি | views2.js |
| 736 | Main Protection blocks Reels & Shorts, apps you choose, and adult content — using Private DNS and the Accessibility service. Setup runs in seven steps and each step unlocks the next; nothing can be skipped. | Main Protection Reels ও Shorts, আপনার বাছাই করা অ্যাপ এবং অ্যাডাল্ট কনটেন্ট ব্লক করে — Private DNS ও Accessibility সার্ভিস ব্যবহার করে। সেটআপ চলে সাত ধাপে; একটি ধাপ শেষ না হলে পরেরটি খোলে না, কোনো ধাপ স্কিপ করা যায় না। | views2.js |
| 737 |  — instructions specific to your phone brand (Xiaomi, Oppo, Vivo, Honor…) |  — আপনার ফোনের ব্র্যান্ড অনুযায়ী নির্দেশনা (Xiaomi, Oppo, Vivo, Honor…) | views2.js |
| 738 | Where | কোথায় | views2.js |
| 739 | Home → Protection card → turn it on. If setup was left halfway, the same card resumes it. | Home → Protection কার্ড → চালু করুন। মাঝপথে থেমে থাকলে একই কার্ড থেকে আবার শুরু হয়। | views2.js |
| 740 | Everything the app does, explained plainly. Tap a topic to open it — each one has a button that takes you straight to its screen. | অ্যাপের প্রতিটি ফিচার এখানে সহজ করে লেখা। যেটি দেখতে চান সেটিতে ট্যাপ করুন — প্রতিটির নিচেই ওই স্ক্রিনে চলে যাওয়ার বাটন আছে। | views2.js |
| 741 | Search topics, English or বাংলা… | খুঁজুন — ইংরেজি বা বাংলায়… | views2.js |
| 742 | Try another word. | অন্য কোনো শব্দ দিয়ে খুঁজুন। | views2.js |
| 743 | topics | টি টপিক | views2.js |
| 744 | Protect Your Mind, Reclaim Your Time, Build Your Focus. | মন রক্ষা করুন, সময় ফিরে পান, মনোযোগ গড়ুন। | views2.js |
| 745 | Main Protection blocks Reels & Shorts, apps you choose, and adult content — using Private DNS and the Accessibility service. Setup takes six steps: | Main Protection Reels ও Shorts, আপনার বাছাই করা অ্যাপ এবং অ্যাডাল্ট কনটেন্ট ব্লক করে — Private DNS ও Accessibility সার্ভিস ব্যবহার করে। সেটআপে ছয়টি ধাপ: | views2.js |
| 746 | Permission | পারমিশন | views2.js |
| 747 | Device-specific guide | ফোন অনুযায়ী নির্দেশনা | views2.js |
| 748 | Continue | চালিয়ে যান | views2.js, views3.js |
| 749 | Set up protection | সুরক্ষা চালু করার সেটআপ | views2.js |
| 750 | Back | পেছনে | views2.js |
| 751 | Steps:  | ধাপ:  | views2.js |
| 752 | Open Android Settings (simulated device) | Android সেটিংস খুলুন (ডেমো ফোন) | views2.js |
| 753 | Points your phone at AdGuard Family DNS so adult sites are blocked at the DNS level. Focus Harbor can only verify this — Android doesn't let an app set it for you. | আপনার ফোন AdGuard Family DNS ব্যবহার করলে অ্যাডাল্ট সাইটগুলো DNS থেকেই ব্লক হয়ে যায়। Focus Harbor শুধু দেখতে পারে এটা চালু আছে কি না — Android কোনো অ্যাপকে এটা বদলাতে দেয় না। | views2.js |
| 754 | Open | খুলুন | views2.js |
| 755 | Choose | বেছে নিন | views2.js |
| 756 | Enter | লিখুন | views2.js |
| 757 | and save | এবং সেভ করুন | views2.js |
| 758 | Come back here — we check automatically | এরপর এখানে ফিরে আসুন — আমরা নিজে থেকেই যাচাই করে নেব | views2.js |
| 759 | AdGuard Family DNS detected | AdGuard Family DNS পাওয়া গেছে | views2.js |
| 760 | Waiting for AdGuard Family DNS… | AdGuard Family DNS-এর জন্য অপেক্ষা… | views2.js |
| 761 | verified just now | এইমাত্র যাচাই করা | views2.js |
| 762 | Current: automatic / operator DNS | এখন: অটোমেটিক / অপারেটর DNS | views2.js |
| 763 | Current:  | বর্তমান:  | views2.js |
| 764 | Next: Display over apps | পরের ধাপ: অন্য অ্যাপের উপরে দেখানো | views2.js |
| 765 | Display over other apps | অন্য অ্যাপের উপর দেখান | views2.js |
| 766 | Needed for the hard-lock countdown, the blur overlay and the Mindful Scroll pause. Android shows its own permission screen. | হার্ড-লক কাউন্টডাউন, ব্লার ওভারলে ও Mindful Scroll বিরতির জন্য দরকার। Android নিজের পারমিশন স্ক্রিন দেখাবে। | views2.js |
| 767 | Allowed to display over other apps | অন্য অ্যাপের উপরে দেখাতে পারে | views2.js |
| 768 | Not allowed | এখনো দেওয়া হয়নি | views2.js |
| 769 | Granted | দেওয়া | views2.js, views3.js |
| 770 | Permission Required | পারমিশন দরকার | views2.js, views3.js |
| 771 | Next: Accessibility | পরের ধাপ: Accessibility | views2.js |
| 772 | Reels & Shorts blocking, App Blocker and on-device scanning all read the app in front of you through Android's Accessibility service. Nothing you type is stored or sent anywhere. | Reels ও Shorts ব্লক, App Blocker এবং ফোনেই পরীক্ষা — সবই Android-এর Accessibility সার্ভিস দিয়ে সামনের অ্যাপ দেখে করে। আপনি যা লেখেন তার কিছুই জমা রাখা বা কোথাও পাঠানো হয় না। | views2.js |
| 773 | Accessibility Service | Accessibility সার্ভিস | views2.js, views3.js |
| 774 | Granted, but the system stopped it | দেওয়া আছে, কিন্তু সিস্টেম থামিয়ে দিয়েছে | views2.js |
| 775 | Granted and running | দেওয়া আছে এবং চলছে | views2.js |
| 776 | Not granted | দেওয়া হয়নি | views2.js, views3.js |
| 777 | Next: Battery / Autostart | পরের ধাপ: ব্যাটারি / অটোস্টার্ট | views2.js |
| 778 | Display over other apps | Display over other apps | views2.js, views3.js |
| 779 | Verification | যাচাই | views2.js |
| 780 | We check the three things Main Protection depends on. Nothing is enabled until all of them pass. | Main Protection যে তিনটি জিনিসের উপর নির্ভর করে, সেগুলো যাচাই করা হয়। তিনটিই ঠিক না হওয়া পর্যন্ত কিছুই চালু হয় না। | views2.js |
| 781 | Verified | যাচাই হয়েছে | views2.js |
| 782 | Missing | এখনো নেই | views2.js |
| 783 | Open Protection Health | সুরক্ষার অবস্থা দেখুন | views2.js |
| 784 | Next: Enable Main Protection | পরের ধাপ: Main Protection চালু করা | views2.js |
| 785 | Enable Main Protection | Main Protection চালু করুন | views2.js, views3.js |
| 786 | Everything is in place. From now on Reels & Shorts, the apps you block, your focus profiles and adult content are protected — and if any permission is lost, protection turns itself off instead of pretending. | সব প্রস্তুত। এখন থেকে Reels ও Shorts, আপনার ব্লক করা অ্যাপ, Focus Profile ও অ্যাডাল্ট কনটেন্ট সুরক্ষিত থাকবে — আর কোনো পারমিশন হারালে সুরক্ষা নিজে থেকেই বন্ধ হয়ে যাবে, চালু থাকার ভান করবে না। | views2.js |
| 787 | Private DNS · Accessibility · Display over apps | প্রাইভেট DNS · Accessibility · Display over apps | views2.js |
| 788 | Keep it running | চালু রাখুন | views2.js |
| 789 | detected | শনাক্ত | views2.js |
| 790 | MagicOS (like Xiaomi, Oppo, Vivo) can stop background services to save battery. If that happens, blocking silently stops. Please allow these three things — | Xiaomi, Oppo, Vivo-এর মতো ফোন (MagicOS) ব্যাটারি বাঁচাতে ব্যাকগ্রাউন্ড সার্ভিস থামিয়ে দিতে পারে। তা হলে ব্লকিং নিঃশব্দে বন্ধ হয়ে যায়। তাই এই তিনটি অনুমতি দিন — | views2.js |
| 791 | strongly recommended | খুব জরুরি | views2.js |
| 792 | Ignore battery optimizations | ব্যাটারি সাশ্রয় এড়িয়ে যান | views2.js, views3.js |
| 793 | Apps → Focus Harbor → Battery → Unrestricted. Tapping opens the system dialog. | Apps → Focus Harbor → Battery → Unrestricted। ট্যাপ করলে সিস্টেম ডায়ালগ খুলবে। | views2.js |
| 794 | Autostart | অটোস্টার্ট | views2.js |
| 795 | Settings → Apps → App launch → Focus Harbor → Manage manually → Autostart | Settings → Apps → App launch → Focus Harbor → Manage manually → Autostart | views2.js |
| 796 | Background running / activity | ব্যাকগ্রাউন্ডে চলা / অ্যাক্টিভিটি | views2.js |
| 797 | Same screen → Background running | একই স্ক্রিন → Background running | views2.js |
| 798 | Secondary launch | Secondary launch | views2.js |
| 799 | I've done this. | আমি এটি করেছি। | views2.js |
| 800 | Android can't verify this step, so we trust your confirmation. | Android এই ধাপ নিজে যাচাই করতে পারে না — তাই আপনার কথাই বিশ্বাস করা হচ্ছে। | views2.js |
| 801 | Next: Verification | পরের ধাপ: যাচাই | views2.js |
| 802 | Generic instructions are shown on unrecognized devices; this step never blocks the flow on its own. | অচেনা ফোনে সাধারণ নির্দেশনা দেখানো হয়; এই ধাপ নিজে কখনো সেটআপ আটকে রাখে না। | views2.js |
| 803 | Blocking is not working. | ব্লকিং এখন কাজ করছে না। | views2.js |
| 804 | The Accessibility service isn't running, so none of these toggles are enforced. | Accessibility সার্ভিস চলছে না — তাই এই টগলগুলো কাজই করছে না। | views2.js |
| 805 | Fix in setup | সেটআপ থেকে ঠিক করুন | views2.js |
| 806 | 3 consecutive attempts → the app closes and a | পরপর ৩ বার চেষ্টা → অ্যাপ বন্ধ হয়ে | views2.js |
| 807 | 10-second full-screen lock | ১০ সেকেন্ডের পূর্ণ-পর্দা লক | views2.js |
| 808 | follows. Then you're back on Home. | চলে। এরপর আবার হোমে ফিরে যাবেন। | views2.js |
| 809 | · separate app | · আলাদা অ্যাপ | views2.js |
| 810 | Always | সবসময় | views2.js |
| 811 | If Accessibility permission is revoked, this screen shows a blocking banner with a link back to setup instead of these toggles. | Accessibility পারমিশন বাতিল হলে এই স্ক্রিনে টগলের বদলে একটি ব্যানার দেখায়, যেখান থেকে সেটআপে ফিরে যাওয়া যায়। | views2.js |
| 812 | Try it: open Instagram → Reels in the simulated device | দেখতে চাইলে ডেমো ফোনে Instagram → Reels খুলুন | views2.js |
| 813 | No skip · no dismiss | স্কিপ নেই · বাতিল নেই | views2.js |
| 814 | Not limited | লিমিট নেই | views2.js |
| 815 | Whitelisted · exempt from App Blocker and Focus Profile | হুয়াইটলিস্টে আছে · App Blocker ও Focus Profile এর বাইরে | views2.js |
| 816 | Whitelisted | হুয়াইটলিস্টে | views2.js |
| 817 | Blocked entirely | পুরো ব্লক | views2.js |
| 818 | unlocked | আনলক | views2.js |
| 819 | Unlocked | আনলক | views2.js |
| 820 | Blocked | ব্লক | views2.js |
| 821 | limit reached | লিমিট শেষ | views2.js |
| 822 | used | ব্যবহৃত | views2.js, views3.js |
| 823 | Limit hit | লিমিট শেষ | views2.js |
| 824 | Limit | লিমিট | views2.js |
| 825 | left | বাকি | views2.js, views3.js |
| 826 | Apps | অ্যাপ | views2.js, views3.js |
| 827 | Websites | ওয়েবসাইট | views2.js |
| 828 | Whitelist | হুয়াইটলিস্ট | views2.js |
| 829 | The Accessibility service isn't running — rules below are saved but not enforced. | Accessibility সার্ভিস চলছে না — নিচের নিয়মগুলো সেভ থাকে কিন্তু প্রয়োগ হয় না। | views2.js |
| 830 | No apps match | কোনো অ্যাপ মেলেনি | views2.js |
| 831 | System app · always open — never blocked by anything | সিস্টেম অ্যাপ · সবসময় খোলা — কখনো ব্লক হয় না | views2.js |
| 832 | Always open | সবসময় খোলা | views2.js, views3.js |
| 833 | Need a blocked or limited app right now? Unlock with your Self-Lock PIN. The minutes come out of today's Pause allowance (30 min) — it's never a free bypass. Limits still reset at midnight. | এখনই কোনো ব্লক বা লিমিটেড অ্যাপ দরকার? Self-Lock PIN দিয়ে আনলক করুন। মিনিটগুলো আজকের বিরতির সময় (৩০ মিনিট) থেকে কাটা হয় — এটি কখনো ফ্রি বাইপাস নয়। লিমিট মাঝরাতে আবার শুরু হয়। | views2.js |
| 834 | Tap any app for: Block entirely · Daily limit (custom minutes) · Whitelist. TikTok isn't listed here — it's a Reels & Shorts toggle. | যেকোনো অ্যাপে ট্যাপ করুন: পুরো ব্লক · দৈনিক লিমিট (নিজের মিনিট) · হুয়াইটলিস্ট। TikTok এখানে নেই — ওটা Reels ও Shorts-এর একটি টগল। | views2.js |
| 835 | Inactive | বন্ধ | views2.js, views3.js |
| 836 | Search installed apps | ইনস্টলড অ্যাপ খুঁজুন | views2.js |
| 837 | Distracting · added by you | মনোযোগ নষ্ট করে · আপনি যোগ করেছেন | views2.js |
| 838 | Add a website | ওয়েবসাইট যোগ করুন | views2.js |
| 839 | Adult content | অ্যাডাল্ট কনটেন্ট | views2.js |
| 840 | Blocked at DNS level via AdGuard Family DNS — not a list you manage. | AdGuard Family DNS নিজেই এগুলো ব্লক করে — এটা আপনার বাছাই করার কোনো তালিকা নয়। | views2.js |
| 841 | DNS | DNS | views2.js |
| 842 | DNS off | DNS বন্ধ | views2.js |
| 843 | When a blocked site is opened | ব্লক করা সাইট খুললে | views2.js |
| 844 | Redirects in place — you're never kicked out of the browser. | পেজ সেখানেই বদলে যায় — ব্রাউজার থেকে আপনাকে বের করে দেওয়া হয় না। | views2.js |
| 845 | Default redirect site. Replace with any site you prefer. | ডিফল্ট রিডাইরেক্ট সাইট। চাইলে নিজের পছন্দের যেকোনো সাইট বসান। | views2.js |
| 846 | Website Blocker | ওয়েবসাইট ব্লকার | views2.js |
| 847 | sites | সাইট | views2.js |
| 848 | Whitelisted apps are exempt from | হুয়াইটলিস্টে থাকা অ্যাপ | views2.js |
| 849 | both | এই দুটোর | views2.js |
| 850 | App Blocker and Focus Profile at the same time. | App Blocker ও Focus Profile — দুটোর বাইরেই থাকে। | views2.js |
| 851 | Whitelisted apps | হুয়াইটলিস্টে থাকা অ্যাপ | views2.js |
| 852 | Exempt from App Blocker and Focus Profile | App Blocker ও Focus Profile — দুটোর বাইরে | views2.js |
| 853 | No apps whitelisted yet | এখনো কোনো অ্যাপ হুয়াইটলিস্টে নেই | views2.js |
| 854 | Add app to whitelist | হুয়াইটলিস্টে অ্যাপ যোগ করুন | views2.js |
| 855 | Whitelisting never silences or un-silences notifications — that is a separate choice in Notification Settings. | হুয়াইটলিস্টে রাখলে নোটিফিকেশন নীরব বা শব্দযুক্ত হয় না — ওটা Notification Settings-এ আলাদা করে ঠিক করতে হয়। | views2.js |
| 856 | Now | এখন | views2.js |
| 857 | Profile on / off | প্রোফাইল চালু / বন্ধ | views2.js |
| 858 | Built-in profile — can't be deleted | বিল্ট-ইন প্রোফাইল — মুছে ফেলা যাবে না | views2.js |
| 859 | Built-in | আগে থেকেই আছে | views2.js |
| 860 | Block apps | অ্যাপ ব্লক | views2.js |
| 861 | Notification block | নোটিফিকেশন বন্ধ | views2.js |
| 862 | Honesty reminder | Honesty Reminder | views2.js |
| 863 | Profiles | প্রোফাইল | views2.js |
| 864 | Add | যোগ করুন | views2.js |
| 865 |  running |  চলছে | views2.js |
| 866 | First-time setup | প্রথমবার সেটআপ | views2.js (obj) |
| 867 | Seven steps that switch Main Protection on | Main Protection চালু করার সাত ধাপ | views2.js (obj) |
| 868 | Main Protection & status | Main Protection ও স্ট্যাটাস | views2.js (obj) |
| 869 | Turn protection on or off; every blocker shows its own real status | সুরক্ষা চালু/বন্ধ; প্রতিটি ব্লকারের নিজস্ব আসল স্ট্যাটাস | views2.js (obj) |
| 870 | Reels & Shorts Blocker | রিলস ও শর্টস ব্লকার | views2.js (obj) |
| 871 | Instagram Reels, YouTube Shorts, Facebook, Facebook Lite, TikTok | Instagram Reels, YouTube Shorts, Facebook, Facebook Lite, TikTok | views2.js (obj) |
| 872 | App Blocker & usage limits | অ্যাপ ব্লকার ও ব্যবহারের সীমা | views2.js (obj) |
| 873 | Block an app entirely or give it a daily time limit | অ্যাপ পুরো ব্লক বা দৈনিক সময়সীমা | views2.js (obj) |
| 874 | Block apps by time windows on the days you choose | বাছাই করা দিনে নির্দিষ্ট সময়ে অ্যাপ ব্লক | views2.js (obj) |
| 875 | On-device detection in the apps you choose — blur or exit | বাছাই করা অ্যাপে ডিভাইসেই শনাক্ত — ঝাপসা বা বন্ধ | views2.js (obj) |
| 876 | Pause & Emergency Allowance | বিরতি ও ইমারজেন্সি অ্যালাউন্স | views2.js (obj) |
| 877 | One shared time pool for pauses, unlocks and bypasses | বিরতি, আনলক ও বাইপাসের জন্য একটাই শেয়ার্ড টাইম পুল | views2.js (obj) |
| 878 | Pomodoro timer, subjects, goals, manual log, insights | পোমোডোরো টাইমার, বিষয়, লক্ষ্য, ম্যানুয়াল লগ, ইনসাইট | views2.js (obj) |
| 879 | Three full-screen utilities, separate from the Study timer | তিনটি পূর্ণ-স্ক্রিন টুল — Study টাইমার থেকে আলাদা | views2.js (obj) |
| 880 | A gentle pause when scrolling goes on too long | লম্বা স্ক্রলে একটু থামার মতো একটি বিরতি | views2.js (obj) |
| 881 | Focus tools (Focus Hub) | ফোকাস টুলস (ফোকস হাব) | views2.js (obj) |
| 882 | Strict Focus · Keep Me Out · Safety Mode · Honesty Reminder | Strict Focus · Keep Me Out · Safety Mode · Honesty Reminder | views2.js (obj) |
| 883 | Wave — ambient sound | Wave — অ্যাম্বিয়েন্ট সাউন্ড | views2.js (obj) |
| 884 | 60 sounds, presets, a multi-sound mixer, your own mixes | ৬০টি সাউন্ড, প্রিসেট, মাল্টি-সাউন্ড মিক্সার, নিজের মিক্স | views2.js (obj) |
| 885 | Six activities to ride out an urge · Panic Mode | টান সামলানোর ছয়টি কার্যক্রম · Panic Mode | views2.js (obj) |
| 886 | Reports & Insights | রিপোর্ট ও ইনসাইট | views2.js (obj) |
| 887 | Screen time, time saved, focus and study time, blocked attempts | স্ক্রিন টাইম, সাশ্রয়ী সময়, ফোকাস ও পড়া, ব্লক হওয়া চেষ্টা | views2.js (obj) |
| 888 | Commitment Mode & Self-Lock PIN | Commitment Mode ও Self-Lock PIN | views2.js (obj) |
| 889 | Make protection harder to switch off | সুরক্ষা বন্ধ করা কঠিন করুন | views2.js (obj) |
| 890 | Notification Control | নোটিফিকেশন নিয়ন্ত্রণ | views2.js (obj) |
| 891 | Silence apps, focus without banners | অ্যাপ নীরব, ব্যানার ছাড়া ফোকাস | views2.js (obj) |
| 892 | Protection Health & Quick Fix | সুরক্ষা স্বাস্থ্য ও দ্রুত মেরামত | views2.js (obj) |
| 893 | Find out what stopped working and fix it | কী কাজ করছে না দেখে ঠিক করুন | views2.js (obj) |
| 894 | Permissions (Android side) | পারমিশন (Android পাশে) | views2.js (obj) |
| 895 | What the app asks Android for, and why | অ্যাপ Android-এর কাছে কী চায় এবং কেন | views2.js (obj) |
| 896 | Settings, search & dashboard | সেটিংস, সার্চ ও ড্যাশবোর্ড | views2.js (obj) |
| 897 | Appearance, language, splash animation, dashboard layout, global search | অ্যাপিয়ারেন্স, ভাষা, স্প্ল্যাশ অ্যানিমেশন, ড্যাশবোর্ড, গ্লোবাল সার্চ | views2.js (obj) |
| 898 | Daily reset — every active unlock, bypass and pause ended; allowance refilled | দৈনিক রিসেট — চলমান সব আনলক, বাইপাস ও বিরতি শেষ; সময়ের ভাগ আবার ভরে গেছে | views3.js |
| 899 | Allowance exhausted — refills at the daily reset ( | দিনের সময় শেষ — দৈনিক রিসেটে আবার ভরবে ( | views3.js |
| 900 | Shared allowance | মোট সময় | views3.js |
| 901 | Extra grant 1 | বাড়তি ১ | views3.js |
| 902 | Extra grant 2 | বাড়তি ২ | views3.js |
| 903 | End now | এখনই শেষ করুন | views3.js |
| 904 | Pause & Emergency Allowance | বিরতি ও জরুরি সময় | views3.js |
| 905 | min daily · resets at | মিনিট প্রতিদিন · রিসেট | views3.js |
| 906 | min held by an active pause, unlock or bypass | মিনিট চলমান বিরতি/আনলক/বাইপাসে আটকে আছে | views3.js |
| 907 | Protection paused | সুরক্ষা বিরতিতে | views3.js |
| 908 | Started | শুরু | views3.js |
| 909 | End pause now | বিরতি এখনই শেষ করুন | views3.js |
| 910 | Quick pause | দ্রুত বিরতি | views3.js |
| 911 | draws from the allowance | মোট সময় থেকে কাটা হয় | views3.js |
| 912 | Custom… | কাস্টম… | views3.js |
| 913 | Turn protection fully off until you turn it back on. | আপনি আবার না চালু করা পর্যন্ত সুরক্ষা পুরো বন্ধ থাকবে। | views3.js |
| 914 | PIN | PIN | views3.js |
| 915 | Allowance | মোট সময় | views3.js |
| 916 | shared pool · 4 actions + pause | এক ভাগ করা সময় · ৪ কাজ + বিরতি | views3.js |
| 917 | Daily allowance | দৈনিক সময় | views3.js |
| 918 | Default 30 · max 180 · applies from the next reset | ডিফল্ট ৩০ · সর্বোচ্চ ১৮০ · পরের রিসেট থেকে খাটবে | views3.js |
| 919 | Daily reset time | দিন কবে রিসেট হয় | views3.js |
| 920 | Unlocks, bypasses and pauses end · allowance and both grants refill | আনলক, বাইপাস ও বিরতি শেষ · মোট সময় ও দুটো বাড়তি ভাগ আবার ভরে | views3.js |
| 921 | Extra Emergency Grants | বাড়তি জরুরি সময় | views3.js |
| 922 | of 2 available today · 10 min each · once a day | আজ দুটির মধ্যে · ১০ মিনিট করে · দিনে একবার | views3.js |
| 923 | Separate from the shared allowance — for Temporary Unlock/Bypass and Focus Session Early Exit only | মোট সময়ের বাইরে — শুধু Temporary Unlock/Bypass ও ফোকাস সেশন আগে শেষ করার জন্য | views3.js |
| 924 | Active now | এখন চলছে | views3.js |
| 925 | only actual time used is deducted | শুধু যতটুকু খরচ হয় ততটুকুই কাটা হয় | views3.js |
| 926 | Pause history | বিরতির ইতিহাস | views3.js |
| 927 | No pauses, unlocks or bypasses used yet | এখনো কোনো বিরতি, আনলক বা বাইপাস ব্যবহার হয়নি | views3.js |
| 928 | Remaining break | বাকি বিরতি | views3.js |
| 929 | drawn once when the break ends early | বিরতি আগেই শেষ হলে একবারই কাটা হবে | views3.js |
| 930 | Use | ব্যবহার | views3.js |
| 931 | Extra Emergency Grant | বাড়তি জরুরি সময় | views3.js |
| 932 | up to 10 min · | সর্বোচ্চ ১০ মিনিট · | views3.js |
| 933 | of 2 left today | বাকি (দিনে ২টি) | views3.js |
| 934 | Use a grant | এই সময়টি নিন | views3.js |
| 935 | 10 min · separate from the shared allowance · | ১০ মিনিট · মোট সময়ের বাইরে · | views3.js |
| 936 | draws from the Emergency Allowance | জরুরি সময় থেকে কাটা হয় | views3.js |
| 937 | Unlocked · ends automatically when the time runs out | আনলক হয়েছে · সময় শেষে নিজে থেকেই আবার ব্লক হবে | views3.js |
| 938 | Bypass active · ends automatically when the time runs out | বাইপাস চালু · সময় শেষে নিজে থেকেই বন্ধ হবে | views3.js |
| 939 | Breathing Exercise | শ্বাস-প্রশ্বাস | views3.js |
| 940 | 4 s in · 4 s out · 10-minute sessions | ৪ সেকেন্ড ভেতরে · ৪ সেকেন্ড বাইরে · ১০ মিনিটের সেশন | views3.js |
| 941 | Just stop · 1, 3 or 5 minutes | শুধু থামুন · ১, ৩ বা ৫ মিনিট | views3.js |
| 942 | Grounding | গ্রাউন্ডিং | views3.js |
| 943 | 5-4-3-2-1 senses · step by step | 5-4-3-2-1 ইন্দ্রিয় · ধাপে ধাপে | views3.js |
| 944 | Brain Dump | মনের ভার ঢেলে ফেলা | views3.js |
| 945 | Write it out · saved only on your phone | লিখে ফেলুন · শুধু আপনার ফোনেই থাকে | views3.js |
| 946 | Thought Labeling | থট লেবেলিং | views3.js |
| 947 | Fact or worry? · nothing is saved | তথ্য না দুশ্চিন্তা? · কিছুই সেভ হয় না | views3.js |
| 948 | Schedule the worry for | দুশ্চিন্তার জন্য সময় ঠিক করুন | views3.js |
| 949 | You're safe here. Pick whatever feels right — nothing is scored, tracked or shared. | এখানে আপনি নিরাপদ। যা ভালো লাগে তাই করুন — কিছুই মাপা, ট্র্যাক বা শেয়ার করা হয় না। | views3.js |
| 950 | Panic Mode — calm me down now | Panic Mode — এখনই শান্ত হতে চাই | views3.js |
| 951 | Panic Mode | প্যানিক মোড | views3.js |
| 952 | One tap · 60 s calm-down · then back here | এক ট্যাপ · ৬০ সেকেন্ড শান্ত হন · তারপর আবার এখানে | views3.js |
| 953 | Calm me down | শান্ত হতে সাহায্য করুন | views3.js |
| 954 | Play Calm Sound | শান্ত সাউন্ড চালান | views3.js |
| 955 | Playing · Forest Walk | বাজছে · Forest Walk | views3.js |
| 956 | Woods, river, birds · tap to pause | জঙ্গল, নদী, পাখি · থামাতে ট্যাপ করুন | views3.js |
| 957 | Paused · tap to resume | থামানো · আবার চালাতে ট্যাপ করুন | views3.js |
| 958 | Forest Walk preset · plays right here | Forest Walk প্রিসেট · এখানেই বাজবে | views3.js |
| 959 | Thought Labeling & Worry Time can be hidden in Settings | Thought Labeling ও Worry Time চাইলে সেটিংস থেকে লুকিয়ে রাখা যায় | views3.js |
| 960 | Breathing, Mindful Pause, Grounding and Thought Labeling leave no trace. Brain Dump and Worry Time are stored locally only — never synced. These are simple self-help tools, not medical treatment. | Breathing, Mindful Pause, Grounding ও Thought Labeling কোনো চিহ্ন রাখে না। Brain Dump ও Worry Time শুধু এই ফোনেই থাকে — কোথাও সিঙ্ক হয় না। এগুলো সহজ সেলফ-হেল্প টুল, চিকিৎসা নয়। | views3.js |
| 961 | Thought Labeling / Reality Check | Thought Labeling / Reality Check | views3.js |
| 962 | Show the activity in Calm Space | Calm Space-এ এই অংশটি দেখান | views3.js |
| 963 | Worry Time | Worry Time | views3.js |
| 964 | Activity + its reminder. Turning off cancels the reminder. | অংশটি + তার রিমাইন্ডার। বন্ধ করলে রিমাইন্ডারও বন্ধ হয়। | views3.js |
| 965 | Daily worry time | প্রতিদিনের দুশ্চিন্তার সময় | views3.js |
| 966 | Worry time | দুশ্চিন্তার সময় | views3.js |
| 967 | Time | সময় | views3.js |
| 968 | Duration | মেয়াদ | views3.js |
| 969 | Reminder notification 5 minutes before. | ৫ মিনিট আগে রিমাইন্ডার নোটিফিকেশন আসবে। | views3.js |
| 970 | Calm Space settings | Calm Space সেটিংস | views3.js |
| 971 | not tracked | ট্র্যাক হয় না | views3.js |
| 972 | Breathe in | শ্বাস নিন | views3.js |
| 973 | Breathe out | শ্বাস ছাড়ুন | views3.js |
| 974 | 4 seconds in · 4 seconds out · loops for 10 minutes | ৪ সেকেন্ড ভেতরে · ৪ সেকেন্ড বাইরে · ১০ মিনিট চলে | views3.js |
| 975 | End session | সেশন শেষ করুন | views3.js |
| 976 | When the 10 minutes end you can start another right away · exit any time | ১০ মিনিট শেষ হলে সঙ্গে সঙ্গে আরেকটি শুরু করতে পারেন · যেকোনো সময় বের হতে পারেন | views3.js |
| 977 | 10 minutes complete — start another any time | ১০ মিনিট শেষ — যেকোনো সময় আরেকটি শুরু করুন | views3.js |
| 978 | Just stop | শুধু থামুন | views3.js |
| 979 | Nothing to do. Nothing to fix. Just be here. | কিছু করতে হবে না। কিছু ঠিক করতেও হবে না। শুধু এখানে থাকুন। | views3.js |
| 980 | End early | আগেই শেষ করুন | views3.js |
| 981 | Pause complete | বিরতি শেষ | views3.js |
| 982 | Grounding complete — well done | গ্রাউন্ডিং শেষ — সাবাস | views3.js |
| 983 | Five steps, one at a time. Take one more slow breath and notice where you are now. Nothing was saved. | পাঁচটি ধাপ, একটি একটি করে। আরেকটি ধীর শ্বাস নিন, আর লক্ষ্য করুন এখন ঠিক কোথায় আছেন। কিছুই সেভ হয়নি। | views3.js |
| 984 | Back to Calm Space | Calm Space-এ ফিরে যান | views3.js |
| 985 | Next step | পরের ধাপ | views3.js |
| 986 | Skip this step | এই ধাপ এড়িয়ে যান | views3.js |
| 987 | Grounding · 5-4-3-2-1 | গ্রাউন্ডিং · 5-4-3-2-1 | views3.js |
| 988 | Found one | একটি পেয়েছি | views3.js |
| 989 | found or moving on — nothing is scored | পেয়েছেন বা এগিয়ে যাচ্ছেন — কিছুই গোনা হয় না | views3.js |
| 990 | What's on your mind? Write it all out… | মনে কী আছে? সব লিখে ফেলুন… | views3.js |
| 991 | Save on this phone | ফোনে সেভ করুন | views3.js |
| 992 | Saved only on your phone. Never synced. | শুধু আপনার ফোনেই থাকে। কোথাও সিঙ্ক হয় না। | views3.js |
| 993 | Past dumps | আগের লেখা | views3.js |
| 994 | local only | শুধু এই ফোনে | views3.js |
| 995 | Step 1 of 4 | ধাপ ১ / ৪ | views3.js |
| 996 | What's the thought? | চিন্তাটা কী? | views3.js |
| 997 | Say it plainly… | সহজ করে লিখুন… | views3.js |
| 998 | Nothing here is saved. | এখানে কিছুই সেভ হয় না। | views3.js |
| 999 | nothing saved | কিছুই সেভ হয় না | views3.js |
| 1000 | Step 2 of 4 | ধাপ ২ / ৪ | views3.js |
| 1001 | Fact or worry? | ঘটনা, নাকি দুশ্চিন্তা? | views3.js |
| 1002 | It's a fact | ঘটনা | views3.js |
| 1003 | It's a worry | দুশ্চিন্তা | views3.js |
| 1004 | Step 3 of 4 | ধাপ ৩ / ৪ | views3.js |
| 1005 | What's the evidence? | প্রমাণ কী? | views3.js |
| 1006 | For and against… | পক্ষে ও বিপক্ষে… | views3.js |
| 1007 | Step 4 of 4 | ধাপ ৪ / ৪ | views3.js |
| 1008 | Any other explanations? | অন্য কোনো ব্যাখ্যা আছে? | views3.js |
| 1009 | What else could be true? | আর কী সত্য হতে পারে? | views3.js |
| 1010 | Finish | শেষ | views3.js |
| 1011 | Thanks for noticing. | খেয়াল করার জন্য ধন্যবাদ। | views3.js |
| 1012 | You named it as a fact. Is there something small to do about it — or can it wait? | আপনি এটিকে ঘটনা বলেছেন। এ নিয়ে ছোট কিছু করার আছে — নাকি পরে হলেও চলবে? | views3.js |
| 1013 | You named it as a worry and looked at it from two sides. Nothing was saved. | আপনি এটিকে দুশ্চিন্তা বলেছেন এবং দুই দিক থেকে দেখেছেন। কিছুই সংরক্ষিত হয়নি। | views3.js |
| 1014 | Label another | আরেকটি লেবেল করুন | views3.js |
| 1015 | Today's worry time | আজকের দুশ্চিন্তার সময় | views3.js |
| 1016 | reminder 5 min before | ৫ মিনিট আগে রিমাইন্ডার | views3.js |
| 1017 | no reminder | রিমাইন্ডার নেই | views3.js |
| 1018 | What are you worried about? Schedule it for later. | কী নিয়ে দুশ্চিন্তা? পরের জন্য ঠিক করুন। | views3.js |
| 1019 | Schedule it for later | পরের জন্য ঠিক করুন | views3.js |
| 1020 | Scheduled for today | আজকের জন্য ঠিক করা | views3.js |
| 1021 | open | খোলা | views3.js |
| 1022 | Nothing scheduled yet today | আজ এখনো কিছু ঠিক করা নেই | views3.js |
| 1023 | Stored locally only. | শুধু লোকালি সংরক্ষিত। | views3.js |
| 1024 | Custom | কাস্টম | views3.js |
| 1025 |  min |  মিনিট | views3.js |
| 1026 | Resume | চালু | views3.js |
| 1027 | ready | প্রস্তুত | views3.js |
| 1028 | Timer | টাইমার | views3.js |
| 1029 | Stopwatch | স্টপওয়াচ | views3.js |
| 1030 | Close | বন্ধ করুন | views3.js |
| 1031 | Style | স্টাইল | views3.js |
| 1032 | daily average | দৈনিক গড় | views3.js |
| 1033 | blocked + limited time | ব্লক + লিমিটেড সময় | views3.js |
| 1034 | Focus time | ফোকাস টাইম | views3.js |
| 1035 | No activity yet in this period. | এই সময়ে এখনো কোনো কার্যকলাপ নেই | views3.js |
| 1036 | Use the simulated device, start a Focus session or block something — Reports fills in from real data. | ডেমো ফোনে একটি ফোকাস সেশন চালান বা কিছু ব্লক করুন — Reports তখন আসল হিসাব দিয়ে ভরবে। | views3.js |
| 1037 | Screen time by hour | ঘণ্টাভিত্তিক স্ক্রিন টাইম | views3.js |
| 1038 | Screen time per day | দৈনিক স্ক্রিন টাইম | views3.js |
| 1039 | last | গত | views3.js |
| 1040 | Summary | সারসংক্ষেপ | views3.js |
| 1041 | You averaged | গড়ে আপনার | views3.js |
| 1042 | of screen time per day and saved | স্ক্রিন টাইম হয়েছে এবং সাশ্রয় হয়েছে | views3.js |
| 1043 | down | কম | views3.js |
| 1044 | up | বেশি | views3.js |
| 1045 | on the latest day | সর্বশেষ দিনে | views3.js |
| 1046 | Productivity summary is a proposal — the spec names it but doesn't define the formula. | প্রোডাক্টিভিটি সারসংক্ষেপ একটি প্রস্তাব — স্পেকে নাম আছে কিন্তু সূত্র নেই। | views3.js |
| 1047 | Per-app usage | অ্যাপভিত্তিক ব্যবহার | views3.js |
| 1048 | top | সর্বোচ্চ | views3.js |
| 1049 | limited | লিমিটেড | views3.js |
| 1050 | Blocked attempts | ব্লক করা চেষ্টা | views3.js |
| 1051 | Reels/Shorts | Reels/Shorts | views3.js |
| 1052 | apps | অ্যাপ | views3.js |
| 1053 | websites | ওয়েবসাইট | views3.js |
| 1054 | hard-locks | হার্ড-লক | views3.js |
| 1055 | Focus streak | ফোকাস স্ট্রিক | views3.js |
| 1056 | Best | সেরা | views3.js |
| 1057 | To-Do progress | টু-ডু অগ্রগতি | views3.js |
| 1058 | Time saved = locked time (apps past their daily limit, capped at 3 h per app) + 3 minutes per blocked attempt. Shown here so you know what the number means. | সময় সাশ্রয় = লক করা সময় (দৈনিক লিমিট পার হওয়া অ্যাপ, প্রতি অ্যাপে সর্বোচ্চ ৩ ঘণ্টা) + প্রতি ব্লক করা চেষ্টায় ৩ মিনিট। সংখ্যাটির মানে যেন বোঝা যায় তাই এখানে লেখা। | views3.js |
| 1059 | Reports | রিপোর্টস | views3.js |
| 1060 | Every required component is working correctly. | সব প্রয়োজনীয় কম্পোনেন্ট সঠিকভাবে কাজ করছে। | views3.js |
| 1061 | Protection is partly working, but something needs repair. | সুরক্ষা আংশিক কাজ করছে, কিন্তু কিছু মেরামত দরকার। | views3.js |
| 1062 | Not protected | সুরক্ষিত নয় | views3.js |
| 1063 | Blocking is not being enforced right now. | এই মুহূর্তে ব্লকিং প্রয়োগ হচ্ছে না। | views3.js |
| 1064 | Accessibility Service — Service Not Running | Accessibility সার্ভিস — সার্ভিস চলছে না | views3.js |
| 1065 | Granted, but the system stopped it (often the OEM battery policy). | দেওয়া আছে, কিন্তু সিস্টেম থামিয়ে দিয়েছে (প্রায়ই OEM ব্যাটারি নীতির কারণে)। | views3.js |
| 1066 | Repair | মেরামত | views3.js |
| 1067 | re-registers Focus Harbor's own listeners and clears stuck state — it can't change an Android permission or your phone's battery settings. | Focus Harbor-এর নিজস্ব লিসেনার আবার নিবন্ধন করে আটকে থাকা অবস্থা পরিষ্কার করে — এটি Android পারমিশন বা আপনার ফোনের ব্যাটারি সেটিংস বদলাতে পারে না। | views3.js |
| 1068 | Open settings | সেটিংস খুলুন | views3.js |
| 1069 | Still stuck? Toggle the feature off and on, or restart the phone. | তবু আটকে? ফিচারটি বন্ধ করে আবার চালু করুন, বা ফোন রিস্টার্ট দিন। | views3.js |
| 1070 | Grant Accessibility | Accessibility দিন | views3.js |
| 1071 | Set Private DNS | প্রাইভেট DNS সেট করুন | views3.js |
| 1072 | Grant Display over apps | Display over apps দিন | views3.js |
| 1073 | Create a profile | প্রোফাইল তৈরি করুন | views3.js |
| 1074 | Choose apps to block | ব্লক করার অ্যাপ বাছুন | views3.js |
| 1075 | Choose surfaces | সারফেস বাছুন | views3.js |
| 1076 | checked just now · tap to re-check | এইমাত্র যাচাই · আবার যাচাই করতে ট্যাপ করুন | views3.js |
| 1077 | Protection is still partly working, but | সুরক্ষা এখনো আংশিক কাজ করছে, কিন্তু | views3.js |
| 1078 | App Blocker and Reels blocking are not enforced | App Blocker ও Reels ব্লক প্রয়োগ হচ্ছে না | views3.js |
| 1079 | until the Accessibility service is running again. | Accessibility সার্ভিস আবার চালু না হওয়া পর্যন্ত। | views3.js |
| 1080 | Components | কম্পোনেন্ট | views3.js |
| 1081 | checked just now | এইমাত্র যাচাই | views3.js |
| 1082 | After you return from Android Settings the app re-checks — it never shows Healthy until the problem is really gone. | Android সেটিংস থেকে ফিরে এলে অ্যাপ আবার যাচাই করে — সমস্যা সত্যিই চলে না যাওয়া পর্যন্ত কখনো Healthy দেখায় না। | views3.js |
| 1083 | <b>Safety Mode is on.</b> Mindful Scroll runs at 3 scrolls / 10 s on every Safety List app. | <b>সেফটি মোড চালু।</b> Mindful Scroll সেফটি লিস্টের প্রতিটি অ্যাপে ৩ স্ক্রল / ১০ সে নিয়মে চলে। | views3.js |
| 1084 | A brief pause when scrolling goes on | বেশি স্ক্রল চললে একটি ছোট বিরতি | views3.js |
| 1085 | A nudge to notice — not a block, not a lock. | লক্ষ্য করার একটি নড়া — ব্লক নয়, লক নয়। | views3.js |
| 1086 | When to show the pause | বিরতি কখন দেখাবে | views3.js |
| 1087 | both must be met | দুটোই পূরণ হতে হবে | views3.js |
| 1088 | Scroll count | স্ক্রল সংখ্যা | views3.js |
| 1089 | Continuous scrolling | টানা স্ক্রল | views3.js |
| 1090 | seconds | সেকেন্ড | views3.js |
| 1091 | Inactivity gap that resets both | কতক্ষণ না করলে দুটোই শূন্য হয় | views3.js |
| 1092 | fixed | নির্দিষ্ট | views3.js |
| 1093 | own list · independent of Reels & NSFW lists | নিজস্ব তালিকা · Reels ও NSFW তালিকা থেকে স্বাধীন | views3.js |
| 1094 | The pause | বিরতিটি | views3.js |
| 1095 | 1–2 s · dismisses itself | ১–২ সে · নিজে থেকে চলে যায় | views3.js |
| 1096 | Still looking for something, or just scrolling? | এখনও খুঁজছেন কিছু, নাকি শুধু স্ক্রল করে যাচ্ছেন? | views3.js |
| 1097 | Preview the overlay | ওভারলে প্রিভিউ | views3.js |
| 1098 | Android doesn't let an app slow another app's scroll — the pause overlay is the real mechanism, and the copy describes the experience honestly. | Android কোনো অ্যাপকে অন্য অ্যাপের স্ক্রল ধীর করতে দেয় না — বিরতির ওভারলেই আসল পদ্ধতি, এবং লেখাটি অভিজ্ঞতাটি সৎভাবে বর্ণনা করে। | views3.js |
| 1099 | Mindful Scroll | মাইন্ডফুল স্ক্রল | views3.js |
| 1100 | Fades out by itself after ~2 s · scroll resumes · can trigger again later | ~২ সে পর নিজে থেকে মিলিয়ে যায় · স্ক্রল আবার শুরু · পরে আবার আসতে পারে | views3.js |
| 1101 | Silence during Focus Session | ফোকাস সেশনে নীরব | views3.js |
| 1102 | During any Pomodoro Focus session or active Focus Profile window | যেকোনো Pomodoro ফোকাস সেশন বা সক্রিয় Focus Profile উইন্ডোতে | views3.js |
| 1103 | Active now — | এখন সক্রিয় — | views3.js |
| 1104 | Non-whitelisted app notifications are suppressed automatically. Whitelisted apps stay audible. | হুয়াইটলিস্টে না থাকা অ্যাপের নোটিফিকেশন নিজে থেকে দমন হয়। হুয়াইটলিস্টেড অ্যাপ শোনা যায়। | views3.js |
| 1105 | Silence these apps | এই অ্যাপগুলো নীরব | views3.js |
| 1106 | Search apps | অ্যাপ খুঁজুন | views3.js |
| 1107 | Whitelisted for blocking · silencing is a separate choice | ব্লকিংয়ের জন্য হুয়াইটলিস্টেড · নীরব করা আলাদা সিদ্ধান্ত | views3.js |
| 1108 | Banners silenced · app itself not blocked | ব্যানার নীরব · অ্যাপ নিজে ব্লক নয় | views3.js |
| 1109 | Banners audible | ব্যানার শোনা যায় | views3.js |
| 1110 | Focus Harbor's own alerts | Focus Harbor-এর নিজের অ্যালার্ট | views3.js |
| 1111 | never silenced by the rules above | উপরের নিয়মে কখনো নীরব হয় না | views3.js |
| 1112 | Focus session transitions | ফোকাস সেশন পরিবর্তন | views3.js |
| 1113 | Focus → Break → Focus | ফোকাস → বিরতি → ফোকাস | views3.js |
| 1114 | Study session complete | স্টাডি সেশন শেষ | views3.js |
| 1115 | Sound | শব্দ | views3.js |
| 1116 | Vibrate | ভাইব্রেট | views3.js |
| 1117 | Simulated notifications from the fake apps arrive while you use the device; silenced ones are dropped, the rest show as a banner. Focus Harbor's own alerts test with the real rules. | ডেমো ফোনে ফেক অ্যাপ থেকে নোটিফিকেশন আসে; নীরব করা গুলো বাদ পড়ে, বাকিরা ব্যানার হিসেবে দেখায়। Focus Harbor-এর নিজের অ্যালার্ট আসল নিয়মে পরীক্ষিত। | views3.js |
| 1118 | Reels/Shorts blocking, App Blocker, on-device scanning in selected apps | Reels/Shorts ব্লক, App Blocker, নির্বাচিত অ্যাপে অন-ডিভাইস স্ক্যানিং | views3.js |
| 1119 | Granted · stopped | দেওয়া · বন্ধ | views3.js |
| 1120 | Hard-lock countdown, blur overlay, Mindful Scroll pause | হার্ড-লক কাউন্টডাউন, ব্লার ওভারলে, Mindful Scroll বিরতি | views3.js |
| 1121 | Usage Access | Usage Access | views3.js |
| 1122 | Screen time, daily app usage, Reports · requested lazily on Home | স্ক্রিন টাইম, দৈনিক অ্যাপ ব্যবহার, Reports · হোমে প্রয়োজনে চাওয়া হয় | views3.js |
| 1123 | Notification access | নোটিফিকেশন অ্যাক্সেস | views3.js |
| 1124 | Notification Control · silencing other apps' banners | Notification Control · অন্য অ্যাপের ব্যানার নীরব করা | views3.js |
| 1125 | Device Admin | ডিভাইস অ্যাডমিন | views3.js |
| 1126 | Uninstall protection and Commitment Mode | আনইন্সটল সুরক্ষা ও Commitment Mode | views3.js |
| 1127 | Not active | সক্রিয় নয় | views3.js |
| 1128 | Notifications | নোটিফিকেশন | views3.js |
| 1129 | Focus Harbor's own completion alerts | Focus Harbor-এর নিজের সমাপ্তি অ্যালার্ট | views3.js |
| 1130 | Keeps the Accessibility service alive in the background | Accessibility সার্ভিস ব্যাকগ্রাউন্ডে চালু রাখে | views3.js |
| 1131 | Background running (OEM) | ব্যাকগ্রাউন্ডে চলা (OEM) | views3.js |
| 1132 | Honor / MagicOS toggle · can't be verified by the app | Honor / MagicOS টগল · অ্যাপ যাচাই করতে পারে না | views3.js |
| 1133 | You confirmed | আপনি নিশ্চিত করেছেন | views3.js |
| 1134 | Check | দেখুন | views3.js |
| 1135 | Exactly the 8 items in 04_TRD.md §4a. Never requested: camera, microphone, location, phone/SMS, contacts, broad storage. | 04_TRD.md §4a-এর ঠিক ৮টি আইটেম। কখনো চাওয়া হয় না: ক্যামেরা, মাইক্রোফোন, লোকেশন, ফোন/এসএমএস, কনট্যাক্ট, বিস্তৃত স্টোরেজ। | views3.js |
| 1136 | Light | লাইট | views3.js |
| 1137 | Warm cream, sage accents | উষ্ণ ক্রিম, সেজ অ্যাকসেন্ট | views3.js |
| 1138 | Dark | ডার্ক | views3.js |
| 1139 | Deep forest surfaces | গাঢ় ফরেস্ট সারফেস | views3.js |
| 1140 | System default | সিস্টেম ডিফল্ট | views3.js |
| 1141 | Follows your phone | আপনার ফোন অনুসরণ করে | views3.js |
| 1142 | Green theme was removed from scope on 2026-11-13 — only Light, Dark and System exist. | গ্রিন থিম 2026-11-13 তারিখে স্কোপ থেকে বাদ — শুধু Light, Dark ও System আছে। | views3.js |
| 1143 | English everywhere in the app | অ্যাপের সব জায়গায় ইংরেজি | views3.js |
| 1144 | The whole app in Bengali | পুরো অ্যাপ বাংলায় | views3.js |
| 1145 |  · Bengali now |  · এখন বাংলা | views3.js |
| 1146 |  · English now |  · এখন ইংরেজি | views3.js |
| 1147 | System follows the language of your phone: Bengali when the phone is set to Bengali, English otherwise. The button on Home switches between English and বাংলা directly. | সিস্টেম আপনার ফোনের ভাষা অনুসরণ করে: ফোন বাংলায় থাকলে বাংলা, নয়তো ইংরেজি। Home-এর বাটন সরাসরি ইংরেজি ও বাংলার মধ্যে বদলায়। | views3.js |
| 1148 | Uninstall Protection | আনইন্সটল সুরক্ষা | views3.js |
| 1149 | Device Admin · adds friction before an impulse uninstall | Device Admin · আবেগপূর্ণ আনইনস্টলের আগে বাধা যোগ করে | views3.js |
| 1150 | On · turning protection off needs the PIN · | চালু · সুরক্ষা বন্ধ করতে PIN লাগবে · | views3.js |
| 1151 | days left | দিন বাকি | views3.js |
| 1152 | Locks settings changes behind your PIN for a chosen period | নির্দিষ্ট সময়ের জন্য সেটিংস পরিবর্তন PIN-এর পেছনে লক করে | views3.js |
| 1153 | Set · 5 digits · stored only as a Keystore-backed hash | সেট · ৫ সংখ্যা · শুধু Keystore-ব্যাকড হ্যাশ হিসেবে সংরক্ষিত | views3.js |
| 1154 | Not set · 5 digits · stored only as a Keystore-backed hash | সেট নয় · ৫ সংখ্যা · শুধু Keystore-ব্যাকড হ্যাশ হিসেবে সংরক্ষিত | views3.js |
| 1155 | Fingerprint unlock | ফিঙ্গারপ্রিন্ট আনলক | views3.js |
| 1156 | Android's own biometric prompt instead of typing the PIN | PIN না লিখে Android-এর নিজস্ব বায়োমেট্রিক প্রম্পট | views3.js |
| 1157 | Forgot PIN? | PIN ভুলে গেছেন? | views3.js |
| 1158 | Recover with your phone's biometric or device credential | আপনার ফোনের বায়োমেট্রিক বা ডিভাইস ক্রেডেনশিয়াল দিয়ে ফিরে পান | views3.js |
| 1159 | No Guardian/Parent PIN exists in this app — the Self-Lock PIN is the only PIN. | এই অ্যাপে কোনো Guardian/Parent PIN নেই — Self-Lock PIN-ই একমাত্র PIN। | views3.js |
| 1160 | Prototype note: the demo PIN starts as 12345 and the hash is SHA-256 in this browser (a Keystore-backed hash on a real device). Lockout follows §16a in real time (15 s); a full phone restart (simulated Android → About phone → Restart) zeroes the counter and clears any remaining delay. | লকআউট §16a অনুযায়ী বাস্তব সময়ে (১৫ সে)। ফোন রিস্টার্ট দিলে (সিমুলেটেড Android → About phone → Restart) কাউন্টার শূন্য হয় ও বাকি বিলম্ব মুছে যায়। | views3.js |
| 1161 | Dashboard card | ড্যাশবোর্ড কার্ড | views3.js |
| 1162 | Hero Stat Row | হিরো স্ট্যাট সারি | views3.js |
| 1163 | Greeting | গ্রিটিংস | views3.js |
| 1164 | Screen time · Time saved | স্ক্রিন টাইম · সময় সাশ্রয় | views3.js |
| 1165 | Swap | বদলান | views3.js |
| 1166 | Greeting line | গ্রিটিংস লাইন | views3.js |
| 1167 | Your name | আপনার নাম | views3.js |
| 1168 | Shown on Home in place of the hero stat row: the greeting line and your name. Empty means the default. | হোমে হিরো স্ট্যাট সারির বদলে দেখায়: গ্রিটিংস লাইন ও আপনার নাম। খালি রাখলে ডিফল্ট। | views3.js |
| 1169 | Quick Access order | কুইক অ্যাক্সেস ক্রম | views3.js |
| 1170 | The sliders icon on the Quick Access heading of Home opens this screen. Hold the 6-dot handle and drag a card to reorder — all six cards always stay on Home (no hide toggle). | Home-এর Quick Access শিরোনামের স্লাইডারস আইকন থেকে এই স্ক্রিন খোলে। ৬-ডট হ্যান্ডেল ধরে টেনে কার্ডের ক্রম বদলান — ছয়টি কার্ডই সবসময় হোমে থাকে (লুকানোর টগল নেই)। | views3.js |
| 1171 | Customize Home | হোম কাস্টমাইজ | views3.js |
| 1172 | <b>Safety Mode is on.</b> Adult Content responds with Exit immediately until it ends. | <b>সেফটি মোড চালু।</b> শেষ হওয়া পর্যন্ত Adult Content Exit immediately দিয়ে সাড়া দেয়। | views3.js |
| 1173 | On-device detection | অন-ডিভাইস শনাক্তকরণ | views3.js |
| 1174 | A second layer on top of DNS. Nothing leaves your phone. | DNS-এর উপর দ্বিতীয় স্তর। কিছুই আপনার ফোন থেকে বের হয় না। | views3.js |
| 1175 | When content is detected | কনটেন্ট শনাক্ত হলে | views3.js |
| 1176 | Blur · tap to reveal | ব্লার · দেখতে ট্যাপ | views3.js |
| 1177 | Exit immediately | সঙ্গে সঙ্গে বের করুন | views3.js |
| 1178 | Scan frequency | স্ক্যানের হার | views3.js |
| 1179 | independent of Low RAM Mode | Low RAM Mode থেকে স্বাধীন | views3.js |
| 1180 | High | উচ্চ | views3.js |
| 1181 | Balanced | ব্যালান্সড | views3.js |
| 1182 | Battery Saver | ব্যাটারি সেভার | views3.js |
| 1183 | Scan these apps | এই অ্যাপ স্ক্যান | views3.js |
| 1184 | selected | নির্বাচিত | views3.js |
| 1185 | Browser | ব্রাউজার | views3.js |
| 1186 | Always available as a target | সবসময় টার্গেট হিসেবে পাওয়া যায় | views3.js |
| 1187 | Scanning pauses automatically when the screen is off or locked. The exact detection model is still a pending decision (Phase 0.4/0.5) — the pipeline is swappable behind this UI. | স্ক্রিন বন্ধ বা লক থাকলে স্ক্যানিং নিজে থেকে বিরতি নেয়। সঠিক শনাক্তকরণ মডেল এখনো অমীমাংসিত সিদ্ধান্ত (Phase 0.4/0.5) — পাইপলাইন এই UI-এর পেছনে বদলানো যায়। | views3.js |
| 1188 | Detection is off. DNS-level blocking (Private DNS) is independent of this switch. | শনাক্তকরণ বন্ধ। DNS-পর্যায়ের ব্লকিং (প্রাইভেট DNS) এই সুইচ থেকে স্বাধীন। | views3.js |
| 1189 |  tomorrow |  আগামীকাল | views3.js |
| 1190 | Try it outside the app | অ্যাপের বাইরে পরীক্ষা করুন | views3.js |
| 1191 | until 6:00 AM | সকাল ৬টা পর্যন্ত | views3.js |
| 1192 | h | ঘণ্টা | views3.js |
| 1193 | 6 AM | সকাল ৬টা | views3.js |
| 1194 | Start Strict Focus? | স্ট্রিক্ট ফোকাস শুরু করবেন? | views3.js |
| 1195 | only Focus Harbor is usable · no pause, no early end | শুধু Focus Harbor চলবে · পজ বা আগে শেষ নয় | views3.js |
| 1196 | I understand: it can’t be ended early or paused — except once a day with my fingerprint or Self-Lock PIN. | বুঝেছি: আগে শেষ বা পজ করা যাবে না — দিনে একবার ফিঙ্গারপ্রিন্ট বা Self-Lock PIN দিয়ে ছাড়া যাবে। | views3.js |
| 1197 | Start the strict session? | স্ট্রিক্ট সেশন শুরু করবেন? | views3.js |
| 1198 | focus · only Focus Harbor is usable · no pause, no early end | ফোকাস · শুধু Focus Harbor চলবে · পজ বা আগে শেষ নয় | views3.js |
| 1199 | I understand: the session can’t be ended early or paused — except once a day with my fingerprint or Self-Lock PIN. | বুঝেছি: সেশন আগে শেষ বা পজ করা যাবে না — দিনে একবার ফিঙ্গারপ্রিন্ট বা Self-Lock PIN দিয়ে ছাড়া যাবে। | views3.js |
| 1200 | Lock the phone? | ফোন লক করবেন? | views3.js |
| 1201 | only Phone, Contacts, Messages, Camera and your chosen apps open | শুধু Phone, Contacts, Messages, Camera ও আপনার বাছাই করা অ্যাপ খোলবে | views3.js |
| 1202 | I understand: until it ends everything else stays closed — the home screen too; only the parachute key (one a day) or my Self-Lock PIN ends it early. | বুঝেছি: শেষ না হওয়া পর্যন্ত অন্য সব বন্ধ থাকবে — হোম স্ক্রিনও; শুধু প্যারাসুট কী (দিনে একটি) বা Self-Lock PIN আগে শেষ করে। | views3.js |
| 1203 | Lock yourself out? | নিজেকে বন্ধ রাখবেন? | views3.js |
| 1204 | I understand: lockouts end by themselves at their time; Release with PIN uses minutes from my Emergency Allowance. | বুঝেছি: লকআউট নিজে থেকে নির্দিষ্ট সময়ে শেষ হবে; PIN দিয়ে ছাড়ার মিনিট আমার Emergency Allowance থেকে কাটা হবে। | views3.js |
| 1205 | Turn on Safety Mode? | সেফটি মোড চালু করবেন? | views3.js |
| 1206 | I understand: ending it early needs my Self-Lock PIN and a confirmation; the Emergency Allowance cannot lift it. | বুঝেছি: আগে শেষ করতে Self-Lock PIN ও নিশ্চিতকরণ লাগবে; Emergency Allowance দিয়ে তোলা যাবে না। | views3.js |
| 1207 | The Study timer’s length — set on the Study tab | Study টাইমারের দৈর্ঘ্য — Study ট্যাবে সেট করা | views3.js |
| 1208 | Duration — scroll or tap a tick | সময় — স্ক্রল করুন বা কোনো ঘরে ট্যাপ করুন | views3.js |
| 1209 | SLIDE TO START | স্লাইড করে শুরু করুন | views3.js |
| 1210 | Tick the checkbox first — then slide. | আগে চেকবক্সে টিক দিন — তারপর স্লাইড। | views3.js |
| 1211 | Once a day | দিনে একবার | views3.js |
| 1212 | End Strict Focus? | স্ট্রিক্ট ফোকাস শেষ করবেন? | views3.js |
| 1213 | End the strict session? | স্ট্রিক্ট সেশন শেষ করবেন? | views3.js |
| 1214 | It would end by itself in  | নিজে থেকে শেষ হতো  | views3.js |
| 1215 | . After this, the next bypass is tomorrow. |  পরে। এরপরের বাইপাস আগামীকাল। | views3.js |
| 1216 | Hold to verify your fingerprint | ফিঙ্গারপ্রিন্ট যাচাই করতে চেপে ধরুন | views3.js |
| 1217 | Hold the fingerprint to verify (simulated) | ফিঙ্গারপ্রিন্ট চেপে ধরে যাচাই করুন (নকল) | views3.js |
| 1218 | Use the Self-Lock PIN instead | এর বদলে Self-Lock PIN ব্যবহার করুন | views3.js |
| 1219 | Ended with today’s bypass ( | আজকের বাইপাস দিয়ে শেষ ( | views3.js |
| 1220 | ). Other apps are usable again. | )। অন্য অ্যাপ আবার ব্যবহার করা যাবে। | views3.js |
| 1221 | Strict Focus ended — today’s bypass is used | স্ট্রিক্ট ফোকাস শেষ — আজকের বাইপাস ব্যবহার হয়েছে | views3.js |
| 1222 | On · ends | চালু · শেষ | views3.js |
| 1223 | Nothing else opens until it ends — not even the Allowed Apps. Phone, Contacts, Messages and Camera always stay open. | শেষ না হওয়া পর্যন্ত অন্য কিছু খোলে না — Allowed Apps-ও নয়। Phone, Contacts, Messages ও Camera সবসময় খোলা থাকে। | views3.js |
| 1224 | Today’s bypass is used — Strict Focus ends when the timer ends; the next bypass is tomorrow. | আজকের বাইপাস ব্যবহার হয়ে গেছে — স্ট্রিক্ট ফোকাস টাইমার শেষে শেষ হবে; পরের বাইপাস আগামীকাল। | views3.js |
| 1225 | End once a day · fingerprint or PIN | দিনে একবার শেষ · ফিঙ্গারপ্রিন্ট বা PIN | views3.js |
| 1226 | Timed · ends by itself | সময়সহ · নিজে থেকে শেষ | views3.js |
| 1227 | On for a set time: the timer, the end time, your OK — nothing else opens until it ends (Phone, Contacts, Messages and Camera always stay open). | নির্দিষ্ট সময়ের জন্য চালু: টাইমার, শেষের সময়, আপনার সম্মতি — শেষ না হওয়া পর্যন্ত অন্য কিছু খোলে না (Phone, Contacts, Messages ও Camera সবসময় খোলা থাকে)। | views3.js |
| 1228 | Turn on | চালু করুন | views3.js |
| 1229 | 5 min … 4 h on the timer — the minute ruler, the start → end time, the understanding checkbox, Slide to start. | টাইমারে ৫ মিনিট … ৪ ঘণ্টা — মিনিট রুলার, শুরু → শেষের সময়, বোঝার চেকবক্স, Slide to start। | views3.js |
| 1230 | Today’s bypass is used — a mode started now ends only when its timer ends. | আজকের বাইপাস ব্যবহার হয়ে গেছে — এখন চালু করা মোড শুধু টাইমার শেষে শেষ হবে। | views3.js |
| 1231 | A Strict Focus session is running. | একটি স্ট্রিক্ট ফোকাস সেশন চলছে। | views3.js |
| 1232 | It ends when the timer ends — no early stop, no pause, no other apps. | টাইমার শেষ হলে শেষ হবে — আগে থামানো যাবে না, পজ করা যাবে না, অন্য অ্যাপ নয়। | views3.js |
| 1233 | Strict Focus sessions | স্ট্রিক্ট ফোকাস সেশন | views3.js |
| 1234 | Default for new sessions | নতুন সেশনের ডিফল্ট | views3.js |
| 1235 | How it works | কীভাবে কাজ করে | views3.js |
| 1236 | Open Study | Study খুলুন | views3.js |
| 1237 | Lock yourself out of chosen apps for a set time — no profile needed. | বাছাই করা অ্যাপ থেকে নির্দিষ্ট সময়ের জন্য নিজেকে বন্ধ রাখুন — প্রোফাইল লাগবে না। | views3.js |
| 1238 | For how long: chosen on the timer after “Lock me out” — the minute ruler, the start → end time, the understanding checkbox, then Slide to start. | কতক্ষণ: “আমাকে বন্ধ রাখুন”-এর পরে টাইমারে বেছে নেওয়া হয় — মিনিট রুলার, শুরু → শেষের সময়, বোঝার চেকবক্স, তারপর Slide to start। | views3.js |
| 1239 | Lock me out | আমাকে বাইরে রাখুন | views3.js |
| 1240 | On · until | চালু · পর্যন্ত | views3.js |
| 1241 | Stronger protection for a set window | নির্দিষ্ট সময়ের জন্য শক্তিশালী সুরক্ষা | views3.js |
| 1242 | How long: chosen on the timer after “Turn on” — the minute ruler (30 min … 8 h, or until 6:00 AM), the start → end time, the understanding checkbox, then Slide to start. | কতক্ষণ: “চালু করুন”-এর পরে টাইমারে বেছে নেওয়া হয় — মিনিট রুলার (৩০ মিনিট … ৮ ঘণ্টা, বা সকাল ৬টা পর্যন্ত), শুরু → শেষের সময়, বোঝার চেকবক্স, তারপর Slide to start। | views3.js |
| 1243 | Safety List | সেফটি লিস্ট | views3.js |
| 1244 | While it is on | চালু থাকলে | views3.js |
| 1245 | Ending early needs the Self-Lock PIN and a confirmation. The Emergency Allowance cannot lift Safety Mode. | আগে শেষ করতে Self-Lock PIN ও নিশ্চিতকরণ লাগে। Emergency Allowance দিয়ে সেফটি মোড তোলা যায় না। | views3.js |
| 1246 | A pause before a habit app opens — nothing is blocked | অভ্যাসের অ্যাপ খোলার আগে একটি পজ — কিছুই ব্লক হয় না | views3.js |
| 1247 | A pause and a question before a habit app opens — nothing is blocked | অভ্যাসের অ্যাপ খোলার আগে একটি পজ ও একটি প্রশ্ন — কিছুই ব্লক হয় না | views3.js |
| 1248 | Pause length | পজ কতক্ষণ | views3.js |
| 1249 | Minimum 3s. Opening the same app repeatedly in one day automatically makes the pause longer (3 → 5 → 10 → 20 → 30s). It starts again at midnight. | সর্বনিম্ন ৩ সেকেন্ড। দিনে একই অ্যাপ বারবার খুললে পজ নিজে থেকেই লম্বা হতে থাকে (৩ → ৫ → ১০ → ২০ → ৩০ সেকেন্ড)। মাঝরাতে আবার শুরু থেকে গোনা হয়। | views3.js |
| 1250 | Your reminder | আপনার রিমাইন্ডার | views3.js |
| 1251 | Shown on the pause screen — empty means the default line above. | পজ স্ক্রিনে দেখানো হয় — খালি রাখলে উপরের ডিফল্ট লেখাটাই থাকবে। | views3.js |
| 1252 | After the pause | পজ শেষে | views3.js |
| 1253 | Question popup: as before — “What are you opening this for?” with Continue / Go back. Automatically: the app opens as soon as the countdown ends, no popup. | প্রশ্নের পপআপ: আগের মতো — “কীসের জন্য খুলছেন?” Continue / Go back সহ। নিজে থেকে: কাউন্টডাউন শেষতেই অ্যাপ খুলে যাবে, কোনো পপআপ নেই। | views3.js |
| 1254 | When | কখন | views3.js |
| 1255 | Pauses today | আজ পজ | views3.js |
| 1256 | Shown today | আজ দেখানো হয়েছে | views3.js |
| 1257 | Opens today | আজ খোলা | views3.js |
| 1258 | Time in pauses today | আজ পজে কাটানো সময় | views3.js |
| 1259 | Outside the app | অ্যাপের বাইরে | views3.js |
| 1260 | 1 · the pause — Breathe in | ১ · পজ — শ্বাস নিন | views3.js |
| 1261 | The app opens on its own | অ্যাপ নিজে থেকেই খুলে যায় | views3.js |
| 1262 | 2 · no popup — when the countdown ends the app opens automatically (After the pause) | ২ · কোনো পপআপ নেই — কাউন্টডাউন শেষতেই অ্যাপ নিজে থেকে খুলে যায় (পজ শেষে) | views3.js |
| 1263 | What are you opening this for? | কীসের জন্য খুলছেন? | views3.js |
| 1264 | 2 · the question — locked copy · Continue opens the app, Go back does not · nothing is stored | ২ · প্রশ্ন — নির্ধারিত লেখা · Continue অ্যাপ খোলে, Go back খোলে না · কিছুই সেভ হয় না | views3.js |
| 1265 | Go back | ফিরে যান | views3.js |
| 1266 | Stop scrolling, start living! | স্ক্রলিং থামান, বাঁচা শুরু করুন! | views3.js |
| 1267 | Turn Off | বন্ধ করুন | views3.js |
| 1268 | pauses | পজ | views3.js |
| 1269 | opens today | আজ খোলা | views3.js |
| 1270 | in it today | আজ এতক্ষণ | views3.js |
| 1271 | Total screen time today | আজ মোট স্ক্রিন টাইম | views3.js |
| 1272 | Pause | পজ | views3.js |
| 1273 | longer pause | আরও লম্বা পজ | views3.js |
| 1274 | Take a 30-Second Breath | ৩০ সেকেন্ড শ্বাস নিন | views3.js |
| 1275 | Turning the reminder off is a big step. Wait 30 seconds first. | রিমাইন্ডার বন্ধ করা বড় সিদ্ধান্ত। আগে ৩০ সেকেন্ড অপেক্ষা করুন। | views3.js |
| 1276 | Keep active | চালু রাখুন | views3.js |
| 1277 | Lock My Phone ended — every app opens again. | ফোন আনলক হয়েছে — সব অ্যাপ আবার খুলবে। | views3.js |
| 1278 | Lock the whole phone for a set time. Only the four system apps, up to three apps you pick here and Focus Harbor itself stay open — the lock screen comes up at once, and the home screen is not reachable either (v102, D-102). | নির্দিষ্ট সময়ের জন্য পুরো ফোন লক করুন। শুধু চারটি সিস্টেম অ্যাপ, এখানে বাছাই করা সর্বোচ্চ তিনটি অ্যাপ ও Focus Harbor নিজে খোলা থাকে — লক স্ক্রিন সঙ্গে সঙ্গে ওঠে, হোম স্ক্রিনেও যাওয়া যায় না (v102, D-102)। | views3.js |
| 1279 | Everything closes except the apps below | নিচের অ্যাপ ছাড়া সব বন্ধ থাকে | views3.js |
| 1280 | End early | আগে শেষ | views3.js |
| 1281 | Always open · never blocked | সবসময় খোলা · কখনো ব্লক হয় না | views3.js |
| 1282 | System app | সিস্টেম অ্যাপ | views3.js |
| 1283 | Your 3 apps | আপনার ৩টি অ্যাপ | views3.js |
| 1284 | Pick up to three apps that stay usable while the phone is locked — optional. | ফোন লক থাকা অবস্থায় যেসব অ্যাপ চলবে, সেগুলো বাছুন — সর্বোচ্চ তিনটি, না দিলেও চলবে। | views3.js |
| 1285 | How long: chosen on the timer after “Turn on” — the minute ruler (5 min … 3 h), the start → end time, the understanding checkbox, then Slide to start. The lock screen follows at once. | কতক্ষণ: “চালু করুন”-এর পরে টাইমারে বেছে নেওয়া হয় — মিনিট রুলার (৫ মিনিট … ৩ ঘণ্টা), শুরু → শেষের সময়, বোঝার চেকবক্স, তারপর Slide to start। এরপর সঙ্গে সঙ্গে লক স্ক্রিন ওঠে। | views3.js |
| 1286 | Open while locked | লক থাকা অবস্থায় খোলবে | views3.js |
| 1287 | No extra app chosen — only the four system apps and Focus Harbor. | কোনো বাড়তি অ্যাপ বাছা হয়নি — শুধু চারটি সিস্টেম অ্যাপ ও Focus Harbor খুলবে। | views3.js |
| 1288 | The lock screen is up while you are outside the app: the remaining time to the second and the end time, the parachute key, the Wave preset (tap = play, swipe = change), SLIDE TO EXIT, End early · Self-Lock PIN, and the apps that open from there — the home screen is closed too. | অ্যাপের বাইরে থাকলে লক স্ক্রিন ওঠে: সেকেন্ডসহ বাকি সময় ও শেষের সময়, প্যারাসুট কী, Wave প্রিসেট (ট্যাপ = প্লে, সোয়াইপ = বদল), SLIDE TO EXIT, End early · Self-Lock PIN, আর সেখান থেকে যে অ্যাপগুলো খোলে — হোম স্ক্রিনও বন্ধ। | views3.js |
| 1289 | It ends by itself at its time. The parachute key unlocks it once a day (an unused key is not carried over); ending early with the Self-Lock PIN needs a confirmation. The Emergency Allowance cannot lift it. | নির্দিষ্ট সময়ে নিজে থেকে শেষ হয়। প্যারাসুট কী দিনে একবার আনলক করে (ব্যবহার না হওয়া কী জমা থাকে না); Self-Lock PIN দিয়ে আগে শেষ করতে নিশ্চিতকরণ লাগে। Emergency Allowance দিয়ে তোলা যায় না। | views3.js |
