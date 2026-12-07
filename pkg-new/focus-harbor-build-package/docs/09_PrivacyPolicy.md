# Focus Harbor — Privacy Policy

> **Hand-off note (not part of the policy):** this is the complete policy text, kept verbatim — the same text the in-app page (Settings → Privacy Policy) shows. It is agent-written from `04_TRD.md` §4 / §4a / §5 and `05_Schema.md` and **needs the human's review before any store listing**. Revised on the human's directive (D-112 – D-114): the stale link-in-Wave phrase (English and Bengali) is gone — that audio source was removed from Wave before this text was first written, so the policy must not name it; the Quran audio can now be downloaded for offline listening, so "What leaves the phone", "What the app keeps" and "Deleting your data" say so; "Clear cache" is described by what it really removes; the Display-over list names all of its uses. The approved prototype's in-app page still shows the earlier wording — this file is the one to implement. The rule: a change to `04_TRD.md` §4 / §4a / §5 is a policy change and must be mirrored here and in the app.

> The same text as the in-app page (Settings → Privacy Policy). The Bengali version in the app is a translation of this page; where the two could ever differ, this page is the one to read. Written from 04_TRD.md §4 / §4a / §5 and 05_Schema.md — nothing here describes a feature the technical document does not.

## In short

Focus Harbor doesn't talk to the internet unless you ask it to. There's no account to create, no server of ours behind the app, and nothing in it reports back — no analytics, no crash reports, no ads. Whatever the app knows about you stays on this phone.

## What the app keeps

- Your settings: which apps are blocked, their daily limits, your Focus Profiles, Reels & Shorts toggles, Adult Content Protection settings, notification choices, appearance and language.
- Your Self-Lock PIN — but only as a hash protected by the Android Keystore. The five digits themselves are never written anywhere.
- Your study history (sessions, subjects, to-dos, anything you logged by hand), your Wave mixes and recent audio, the Quran audio you downloaded for offline listening, and the pause / unlock history and blocked-attempt counts behind your Reports.
- What you write in Calm Space (Brain Dump, Worry Time) — kept on the phone, never counted or shown anywhere else in the app.

## Permissions, and what each one is for

- **Accessibility Service** — to see which app or screen is opening — Reels, Shorts, Stories, a blocked app — so it can be blocked, and to count scrolls for Mindful Scroll. Focus Harbor only watches window and scroll events. It never reads, collects or sends what is on your screen; the one exception is the apps you picked yourself for Adult Content Protection, and that check runs entirely on the phone.
- **Display over other apps** — for the block screens, the Lock My Phone lock screen, the Adult Content blur overlay and the Mindful Scroll pause.
- **Usage access** — to measure daily app usage for the time limits, Screen Time and your Reports. Without it those numbers cannot be calculated at all.
- **Notification access** — to silence other apps' banners when you ask.
- **Device admin** — for Uninstall Protection and Commitment Mode.
- **Battery optimisation / background running** — so Android doesn't kill the blocking service while it runs in the background. On Xiaomi, Oppo, Vivo and Honor-style phones the manual Autostart step from setup is needed as well.
- **Notifications (Android 13 and newer)** — so Focus Harbor can show its own session, break and timer alerts.
- **Audio files you pick in Wave** — a single file or one whole folder, through the system file picker. The app sees only what you pick — never the rest of your storage.

Focus Harbor never asks for the camera, microphone, location, contacts, calls or messages. No feature in it would use them.

## What leaves the phone

- Nothing of yours. There are exactly two outside connections, and only when a feature needs them. First: with Private DNS turned on, Android itself sends domain-name lookups to AdGuard Family DNS — Focus Harbor only checks that the setting is on and never sees those lookups. Second: when you press play on a surah in Quran audio, or download one to listen offline, the connection goes to that recitation's audio provider (everyayah.com in this version). That is all.
- There is no analytics SDK, no crash-reporting SDK and no ads SDK inside the app — nothing from a third party that could collect data about you.

## Deleting your data

Settings → Data & Storage has two separate buttons. **Clear cache** removes only temporary files (thumbnails, audio buffers, temporary files) — your settings, profiles, study log, mixes, pause history and downloaded Quran audio are never touched. **Clear Quran audio** removes only the surahs you downloaded for offline listening — nothing else. Uninstalling Focus Harbor deletes everything the app stored — Android does that itself, and it is the only full wipe. There is no "clear everything" button inside the app.

## If this policy changes

If a future version ever needs to send data off the phone, this page will say so before the update reaches you, and that change will need your explicit approval first. Nothing like that is planned today.

---

*Last updated 6 December 2026 · this page is the complete policy*

# Focus Harbor — প্রাইভেসি পলিসি (বাংলা)

> অ্যাপের পেজের (Settings → Privacy Policy) বাংলা লেখা হুবহু এটাই। ইংরেজি সংস্করণটাই পড়ার জায়গা — কোথাও দুটো আলাদা দেখালে ইংরেজিটাই প্রযোজ্য।

## সংক্ষেপে

আপনি না চাইলে Focus Harbor ইন্টারনেটের সাথে কথাই বলে না। কোনো অ্যাকাউন্ট খুলতে হয় না, অ্যাপের পেছনে আমাদের কোনো সার্ভার নেই, আর কোনো কিছুই "ফোনে ফেরত" রিপোর্ট পাঠায় না — অ্যানালিটিক্স নেই, ক্র্যাশ রিপোর্ট নেই, বিজ্ঞাপন নেই। অ্যাপ আপনার যা জানে, তা এই ফোনেই থাকে।

## অ্যাপ কী রাখে

- আপনার সেটিংস: কোন অ্যাপ ব্লক, তাদের দৈনিক লিমিট, Focus Profile, Reels ও Shorts টগল, অ্যাডাল্ট কনটেন্ট সুরক্ষার সেটিংস, নোটিফিকেশন পছন্দ, অ্যাপিয়ারেন্স ও ভাষা।
- আপনার Self-Lock PIN — কিন্তু শুধু Android Keystore-সুরক্ষিত হ্যাশ হিসেবে। পাঁচ অঙ্ক নিজে কোথাও লেখা হয় না।
- আপনার পড়ার হিসাব (সেশন, বিষয়, টু-ডু, হাতে লগ করা সময়), Wave মিক্স ও সাম্প্রতিক অডিও, অফলাইনে শোনার জন্য আপনার ডাউনলোড করা কুরআন অডিও, আর রিপোর্টের পেছনের বিরতি / আনলকের ইতিহাস ও ব্লক-হওয়া চেষ্টার হিসাব।
- Calm Space-এ আপনার লেখা (Brain Dump, Worry Time) — ফোনে থাকে, অ্যাপের অন্য কোথাও কখনো গোনা বা দেখানো হয় না।

## পারমিশন, আর কোনটার কাজ কী

- **Accessibility সার্ভিস** — কোন অ্যাপ বা স্ক্রিন খুলছে — Reels, Shorts, Stories, ব্লক করা অ্যাপ — দেখে তা ব্লক করতে, আর Mindful Scroll-এর স্ক্রল গোনতে। Focus Harbor শুধু উইন্ডো ও স্ক্রল ইভেন্ট দেখে। স্ক্রিনে কী আছে তা কখনো পড়ে, সংগ্রহ বা পাঠায় না; একমাত্র ব্যতিক্রম অ্যাডাল্ট কনটেন্ট সুরক্ষার জন্য আপনি নিজে বাছা অ্যাপ, আর ওই পরীক্ষা পুরোটাই ফোনেই হয়।
- **অন্য অ্যাপের উপরে দেখানো** — ব্লক স্ক্রিন, Lock My Phone-এর লক স্ক্রিন, অ্যাডাল্ট কনটেন্টের ঝাপসা (blur) ওভারলে এবং Mindful Scroll-এর বিরতির জন্য।
- **ব্যবহারের হিসাব** — টাইম লিমিট, স্ক্রিন টাইম ও রিপোর্টের জন্য দৈনিক অ্যাপ ব্যবহার মাপতে। এটি ছাড়া ওই সংখ্যাগুলো হিসাবই করা যায় না।
- **নোটিফিকেশন অ্যাক্সেস** — আপনি বললে অন্য অ্যাপের ব্যানার দবাতে।
- **ডিভাইস অ্যাডমিন** — আনইনস্টল সুরক্ষা ও Commitment Mode-এর জন্য।
- **ব্যাটারি অপ্টিমাইজেশন / ব্যাকগ্রাউন্ড** — যাতে ব্যাকগ্রাউন্ডে চলাকালীন Android ব্লকিং সার্ভিস বন্ধ না করে ফেলে। Xiaomi, Oppo, Vivo ও Honor-ধাঁচের ফোনে সেটআপের ম্যানুয়াল Autostart ধাপটিও লাগে।
- **নোটিফিকেশন (Android 13 ও পরের ভার্সন)** — যাতে Focus Harbor নিজের সেশন, বিরতি ও টাইমার অ্যালার্ট দেখাতে পারে।
- **Wave-এ আপনার বাছা অডিও ফাইল** — সিস্টেম ফাইল পিকার থেকে একটি ফাইল বা একটি পুরো ফোল্ডার। অ্যাপ শুধু আপনার বাছা জিনিসই দেখে — স্টোরেজের বাকি সব কখনো নয়।

Focus Harbor কখনো ক্যামেরা, মাইক্রোফোন, লোকেশন, কনট্যাক্ট, কল বা মেসেজ চায় না। এতে এগুলো ব্যবহার করে এমন কোনো ফিচারই নেই।

## ফোন থেকে কী বের হয়

- আপনার কিছুই নয়। বাইরে ঠিক দুই রকম সংযোগ হয়, আর দুটোই শুধু কোনো ফিচারের দরকারে। প্রথমটি: Private DNS চালু থাকলে Android নিজেই ডোমেইন লুকআপ AdGuard Family DNS-এ পাঠায় — Focus Harbor শুধু দেখে সেটিংটি চালু আছে কি না, ওই লুকআপ তার চোখেই পড়ে না। দ্বিতীয়টি: Wave-এর কুরআন অডিওতে কোনো সুরাহে প্লে চাপলে, বা অফলাইনে শোনার জন্য ডাউনলোড করলে, সংযোগ যায় সেই রিসিটারের অডিও প্রোভাইডারে (এই ভার্সনে everyayah.com)। এটুকুই।
- অ্যাপের ভেতরে কোনো অ্যানালিটিক্স SDK নেই, ক্র্যাশ-রিপোর্টিং SDK নেই, বিজ্ঞাপন SDK নেই — আপনার ডেটা সংগ্রহ করতে পারে এমন কোনো তৃতীয় পক্ষের জিনিস নেই।

## ডেটা মুছে ফেলা

Settings → Data & Storage-এ দুটি আলাদা বাটন আছে। **Clear cache** শুধু অস্থায়ী ফাইল মুছে (থাম্বনেইল, অডিও বাফার, অস্থায়ী ফাইল) — আপনার সেটিংস, প্রোফাইল, পড়ার হিসাব, মিক্স, বিরতির ইতিহাস ও ডাউনলোড করা কুরআন অডিও কখনো বদলায় না। **Clear Quran audio** শুধু অফলাইনে শোনার জন্য আপনার ডাউনলোড করা সুরাহগুলো মুছে — আর কিছুই না। Focus Harbor আনইনস্টল করলে অ্যাপের রাখা সবকিছু মুছে যায় — Android নিজেই করে, আর এটাই একমাত্র পূর্ণ মুছে ফেলা। অ্যাপের ভেতরে "সব মুছুন" ধরনের কোনো বাটন নেই।

## এই নীতি বদলালে

ভবিষ্যতের কোনো ভার্সন কখনো ফোন থেকে ডেটা পাঠাতে চাইলে, আপডেট আপনার কাছে পৌঁছানোর আগেই এই পেজে তা লেখা হবে, আর সেই বদলের জন্য আগে আপনার স্পষ্ট অনুমতি লাগবে। আজ এমন কিছুর কোনো পরিকল্পনা নেই।

---

*সর্বশেষ হালনাগাদ ৬ ডিসেম্বর ২০২৬ · এই পেজটিই পূর্ণ নীতি*
