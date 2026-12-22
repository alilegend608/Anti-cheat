# AdvancedAntiCheat v2.0.0

آنتی‌چیت کامل و قابل‌تنظیم برای **Spigot / Paper / Purpur 1.13 تا آخرین نسخه** (Java 8+).
Configurable anti-cheat for Spigot/Paper 1.13+ with flags, violation levels, kick / 1-hour-ban limits,
a cheat-confidence command and a ScreenShare freeze system.

---

## ✨ امکانات (Features)

| امکان | توضیح |
|---|---|
| **۴۵ فلگ (Check)** | تمام فلگ‌های لیست شما + چند فلگ قبلی (Scaffold، XRay، KillAura داخل `Aims`، Fly داخل `Simulation`) |
| **Violation Level (VL)** | هر فلگ VL می‌گیرد؛ VL به‌مرور کم می‌شود (decay) |
| **Kick / Ban با حد مجاز** | هر چک `kick-vl` و `ban-vl` جدا دارد. بیشتر از حد = **کیک**، خیلی بیشتر = **بن ۱ ساعته** |
| **Alert برای استاف** | «چه کسی، چه فلگی، با چه اطلاعاتی، VL چند» — قابل کلیک/هاور |
| **`/ac check <player>`** | درصد اطمینان اینکه بازیکن چیتر است (۰ تا ۹۹٪) |
| **`/esmpl freeze <player>`** | فریز برای اسکرین‌شر + بن خودکار در صورت خروج |
| **Config کامل** | همه‌چیز در `config.yml` (حساسیت، پیام‌ها، مدت بن، دستورها) |
| **Log فایل** | همه فلگ‌ها در `plugins/AdvancedAntiCheat/logs/` ذخیره می‌شود |
| **ذخیره آمار** | تعداد کیک/بن و فلگ‌های قبلی هر بازیکن در `players.yml` |

---

## 📦 نصب (Installation)

1. فایل `AdvancedAntiCheat-2.0.0.jar` را داخل پوشه `plugins/` سرور بگذارید.
2. سرور را ری‌استارت کنید (از `/reload` استفاده نکنید).
3. فایل `plugins/AdvancedAntiCheat/config.yml` ساخته می‌شود؛ ویرایش کنید و `/ac reload` بزنید.

### ساخت از سورس (Build from source)
```bash
mvn clean package        # jar در پوشه target/ ساخته می‌شود
```
(اگر Maven ندارید، همان jar آماده داخل zip هست.)

---

## 💬 دستورات (Commands)

### `/anticheat` — مخفف‌ها: `/ac`, `/aac`, `/adac`

| دستور | کار |
|---|---|
| `/ac help` | لیست دستورات |
| `/ac check <player>` | **درصد اطمینان چیتر بودن** + قوی‌ترین مدارک + پیشنهاد (دکمه کلیکی FREEZE) |
| `/ac info <player>` | VL تمام چک‌ها + مجموع فلگ‌های قبلی |
| `/ac history <player> [n]` | n فلگ آخر: **چه چکی، چه زمانی، با چه اطلاعاتی** |
| `/ac top` | مشکوک‌ترین بازیکن‌های آنلاین |
| `/ac checks [name]` | لیست همه چک‌ها (سبز = فعال، قرمز = غیرفعال، `*` = تقریبی) یا جزئیات یک چک |
| `/ac alerts [on/off]` | روشن/خاموش کردن alert برای خودتان |
| `/ac stats` | آمار کلی |
| `/ac freeze <player>` / `/ac unfreeze <player>` | همان `/esmpl` |
| `/ac toggle <check>` | خاموش/روشن کردن یک چک (تا ری‌لود) |
| `/ac reset <player\|all>` | ریست VL |
| `/ac exempt <player> [minutes]` | معاف کردن موقت بازیکن از چک‌ها |
| `/ac unexempt <player>` | برگرداندن چک |
| `/ac reload` | ری‌لود config |

### `/esmpl` — مخصوص اسکرین‌شر (ScreenShare)

| دستور | کار |
|---|---|
| `/esmpl freeze <player>` | **فریز**: بازیکن نمی‌تواند حرکت کند، بشکند، بچیند، کامند بزند، آیتم بندازد، آسیب ببیند. فقط دور سر چرخیدن ممکن است. عنوان + پیام تکراری برای او نمایش داده می‌شود |
| `/esmpl unfreeze <player\|all>` | آزاد کردن |
| `/esmpl <player>` | فریز/آنفریز با یک دستور |
| `/esmpl list` | لیست فریزشده‌ها (حتی آفلاین‌ها) |
| `/esmpl tp <player>` | تلپورت به مشکوک |
| `/esmpl check <player>` | همان `/ac check` |

* چت بازیکن فریزشده **خصوصی** است (فقط استاف می‌بیند) — `freeze.private-chat`.
* فقط کامندهای `freeze.allowed-commands` (پیش‌فرض: msg, tell, w, r, reply) مجاز است.
* **اگر بازیکن فریزشده از سرور خارج شود** → خودکار بن می‌شود (پیش‌فرض ۷ روز) — `freeze.logout-punish`.
* فریز بعد از ری‌استارت سرور هم می‌ماند (`frozen.yml`).
* افراد با `esmpl.bypass` را نمی‌شود فریز کرد.

---

## 🔑 پرمیشن‌ها (Permissions)

| Permission | پیش‌فرض | کار |
|---|---|---|
| `anticheat.admin` | OP | همه دستورات (reload, reset, toggle, exempt, …) |
| `anticheat.staff` | OP | check / info / history / top / checks / alerts / stats |
| `anticheat.notify` | OP | دریافت alert فلگ‌ها |
| `anticheat.bypass` | هیچکس | معافیت کامل از همه چک‌ها |
| `esmpl.use` | OP | استفاده از `/esmpl` |
| `esmpl.bypass` | OP | فریز نشدن |

---

## ⚖️ سیستم VL، کیک و بن (Limits)

هر بار که یک چک فلگ می‌دهد، `vl-per-flag` (پیش‌فرض ۱) به VL آن چک اضافه می‌شود.
هر ۳۰ ثانیه `0.5` از هر VL کم می‌شود (`decay`).

```yaml
checks:
  Reach:
    kick-vl: 6.0     # رسید به ۶ => کیک
    ban-vl: 15.0     # رسید به ۱۵ => بن (مدت: punishments.ban.duration = 1h)
```

* **کیک:** وقتی VL یک چک به `kick-vl` برسد (یا مجموع VL همه چک‌ها به `total-kick-vl`).
* **بن ۱ ساعته:** وقتی VL به `ban-vl` برسد، یا مجموع VL به `total-ban-vl`، یا
  **بازیکن در ۳۰ دقیقه ۳ بار کیک شده باشد** (`kicks-before-ban`, `window-minutes`).
* بعد از هر کیک VL نصف می‌شود تا تکرارکننده‌ها سریع‌تر بن شوند.
* مدت بن: `punishments.ban.duration` — مثال: `30m`, `1h`, `12h`, `1d`, `7d`.
* **حالت تست (Dry-run):** `punishments.enabled: false` → فقط alert، بدون کیک/بن.
* برای هر چک: `punish: false` فقط alert می‌دهد.
* اگر پلاگین بن دیگری دارید (LiteBans، EssentialsX، …): `punishments.ban.mode: command` و دستور را در `commands:` بنویسید.

---

## 📊 درصد اطمینان (`/ac check`)

فرمول:

1. برای هر چک: `مدرک = weight × min(1, VL / kick-vl)`
2. ترکیب مدارک مستقل: `P = 1 − ∏(1 − 0.85 × مدرک)`
3. افزایش: فلگ‌های ۲ دقیقه اخیر، فلگ از چند **دسته** مختلف (حرکت+کامبت+…)، سابقه کیک/بن قبلی
4. کاهش: پینگ بالا (≥250ms ×0.85، ≥500ms ×0.7) و لگ سرور

| درصد | معنی | پیشنهاد |
|---|---|---|
| 0–10 | Clean | — |
| 10–30 | Low suspicion | احتمالاً لگ |
| 30–55 | Suspicious | تماشا کنید |
| 55–75 | Likely cheating | اسکرین‌شر |
| 75–90 | Very likely | `/esmpl freeze` |
| 90+ | Almost certain | فریز / پانیش |

وزن هر چک: `confidence-weight` در config.

---

## 🚩 لیست فلگ‌ها (Flags)

`دقیق` = چک کامل با Bukkit API ، `تقریبی` = Bukkit دسترسی به پکت خام ندارد، پس معادل نزدیک پیاده‌سازی شده.

### Movement
| فلگ | توضیح |
|---|---|
| **Simulation** | پیش‌بینی حرکت: سرعت، Fly، Hover، ارتفاع پرش، گرانش (Speed/Fly/Jesus-like) |
| **NoFallA** | عدم دریافت فال‌دمیج |
| **NegativeTimer** | Timer < 0.7، FakeLag، تاخیر پکت‌ها |
| **Timer** | سریع‌تر شدن بازی (بیش از ۲۰ تیک بر ثانیه) |
| **NoSlowA** | کند نشدن موقع استفاده آیتم (خوردن، کمان، سپر) |
| **NoSlowB** | دویدن بدون غذای کافی |
| **WallClimb** | Spider — بالا رفتن از دیوار |

### Combat
| فلگ | توضیح |
|---|---|
| **Reach** | ضربه از فاصله غیرمجاز |
| **Aims** | KillAura / Aimbot: زاویه نامعتبر، Snap، Multi-aura |
| **AutoClickers** | CPS بالا + یکنواختی بیش‌ازحد کلیک (⚠ Drag/Double-click ممکن است خطا بدهد → `autoclicker.max-cps`) |
| **AntiKB** | کاهش/حذف Knockback |
| **AimModulo360** | چرخش بیش از ۳۲۰ درجه بین دو پکت |
| **AimDuplicateLook** *(تقریبی)* | چرخش تکراری یکسان |

### Packet
| فلگ | توضیح | نوع |
|---|---|---|
| **BadPacketA** | اسلات هات‌بار تکراری | دقیق |
| **BadPacketB** | دور زدن حرکت با Entity (حرکت مستقل در حین سواری) | تقریبی |
| **BadPacketC** | تعامل/حمله با خود | دقیق |
| **BadPacketD** | Pitch نامعتبر (>90 یا <-90) | دقیق |
| **BadPacketE** | دیسیبلر Position (C04→C06): فقط پکت چرخش، معلق در هوا | تقریبی |
| **BadPacketF** | Stop/Start Sprint تکراری/اشتباه | دقیق |
| **BadPacketG** | Stop/Start Sneak تکراری/اشتباه | دقیق |
| **BadPacketH** | حمله بدون Swing | دقیق |
| **BadPacketI** | اسپوف Fly (پرواز بدون اجازه / اسپم toggle) | تقریبی |
| **BadPacketJ** | پکت‌های وسیله اسپوف‌شده (اسپم سوار/پیاده) | تقریبی |
| **BadPacketK** | دیسیبلر Spectator / Noclip در Survival | تقریبی |
| **BadPacketL** | دیسیبلر: حرکت غیرممکن در یک پکت (>۱۰ بلاک) | تقریبی |
| **BadPacketM** | دیسیبلر: حالت غیرممکن (Sprint + Sneak هم‌زمان) | تقریبی |
| ~~BadPacketN~~ | وجود ندارد | — |
| **BadPacketO** | KeepAlive Flood: جهش‌های تکراری پینگ | تقریبی |
| **BadPacketP** | کلیک غیرمجاز Inventory (اسلات/دکمه نامعتبر، اسپم) | دقیق |
| **BadPacketQ** | اکشن در حالت مرده/خواب | دقیق |
| **BadPacketR** | اکشن دنیا هنگام باز بودن GUI | دقیق |
| ~~BadPacketS~~ | وجود ندارد | — |
| **BadPacketT** | موشن/موقعیت نامعتبر (NaN, Infinity) | دقیق |
| **BadPacketU** | انیمیشن استفاده بدون آیتم قابل‌استفاده | تقریبی |
| **CrashB** | Creative Action بدون Creative | تقریبی\* |
| **Post** | اکشن‌های زیاد در یک تیک / ترتیب اشتباه پکت (Blink) | تقریبی |

\* `CrashB` روی سرورهایی کار می‌کند که event مربوطه را در حالت غیر-Creative فایر کنند.

### World
| فلگ | توضیح | نوع |
|---|---|---|
| **AirLiquidPlace** | Place روی هوا/آب/لاوا | دقیق |
| **DuplicateRotPlace** | چرخش کمتر از 10⁻⁴ هنگام Place | دقیق |
| **FabricatedPlace** | Cursor ساختگی: کلیک روی وجهی که دیده نمی‌شود | تقریبی |
| **FarPlace** | Place از فاصله زیاد | دقیق |
| **InvalidPlace** | داده نامعتبر Place (بلاک غیرمجاور، Cursor بی‌نهایت) | تقریبی |
| **PositionPlace** | Place بدون نگاه کردن به بلاک | دقیق |
| **RotationPlace** | Flick/چرخش ناگهانی قبل از Place | دقیق |
| **FastBreak** | شکستن سریع‌تر از حد ممکن | دقیق |
| **Scaffold** | بریج سریع زیر پا | دقیق |
| **XRay** | پیدا کردن اور‌های پنهان خیلی مستقیم (آماری) | دقیق |

### Misc
| فلگ | توضیح |
|---|---|
| **EntityControl** | کنترل Entity بدون زین / با سرعت غیرمجاز |

> ❗ هر چک را می‌شود در config با `enabled: false` خاموش یا حساسیتش را در بخش `thresholds:` تغییر داد.

---

## ⚙️ نکات مهم و محدودیت‌ها (Notes)

* پلاگین‌های Bukkit به **پکت‌های خام شبکه** دسترسی ندارند. فلگ‌های علامت‌دار «تقریبی» با رویدادهای Bukkit
  و منطق معادل پیاده‌سازی شده‌اند، نه بررسی بایت‌به‌بایت پکت (مثل Grim/Vulcan که از PacketEvents استفاده می‌کنند).
* **قبل از فعال کردن کیک/بن روی سرور اصلی** چند روز `punishments.enabled: false` بگذارید، alertها را ببینید و
  حساسیت‌ها را تنظیم کنید. هیچ آنتی‌چیتی ۱۰۰٪ بدون False-positive نیست — به همین دلیل `/ac check` و اسکرین‌شر وجود دارد.
* پلاگین‌هایی که `EntityDamageByEntityEvent` یا `BlockBreakEvent` را مصنوعی صدا می‌زنند (mcMMO، VeinMiner،
  TreeCapitator، پلاگین‌های Ability) ممکن است `BadPacketH`/`Reach`/`Aims`/`FastBreak` را اشتباهاً فلگ کنند.
  آن چک‌ها را `punish: false` کنید یا بازیکن‌ها را exempt کنید.
* پلیرهای Bedrock (Geyser/Floodgate) با پیشوند `.` به‌طور پیش‌فرض نادیده گرفته می‌شوند (`general.exempt-name-prefix`).
* بازیکنان با پینگ بیشتر از `general.max-ping` (پیش‌فرض ۱۲۰۰) چک نمی‌شوند. هنگام لگ سرور چک‌های زمان‌بندی متوقف می‌شوند.
* بعد از Join / Teleport / Respawn چند ثانیه چک حرکتی غیرفعال است (`join-grace-ms`, `teleport-grace-ms`).
* Setback: بعد از رسیدن VL حرکتی به `mitigation.setback-after-vl` بازیکن به آخرین مکان امن برمی‌گردد؛
  `mitigation.cancel-events: false` برای خاموش کردن لغو اکشن‌ها.
* **XRay** آماری است: فقط وقتی فلگ می‌دهد که تعداد اور پنهان پیداشده نسبت به بلاک‌های کنده‌شده غیرعادی باشد.
* تست شده روی Paper 1.20.4 با بات واقعی: لود شدن، همه دستورات، حرکت/اسپرینت/پرش عادی **بدون هیچ فلگ اشتباه**، تشخیص Speed و Hover، AntiKB، فریز (ریل‌بک کامل) و بن خودکار هنگام خروج در فریز. بقیه چک‌ها کامپایل و لود شده‌اند ولی روی سرور واقعی خودتان قبل از فعال‌سازی پانیش با `punishments.enabled: false` تست کنید.

---

## 📁 فایل‌ها

```
plugins/AdvancedAntiCheat/
├── config.yml        ← تنظیمات
├── players.yml       ← آمار کیک/بن/فلگ‌های قبلی
├── frozen.yml        ← فریزشده‌ها
└── logs/flags-YYYY-MM-DD.log
```

## 🛠 English quick start

1. Drop the jar into `plugins/`, restart.
2. Tune `config.yml` (`checks.<Name>.kick-vl / ban-vl`, `punishments.ban.duration: 1h`).
3. Staff: `/ac check <player>` → cheat-confidence %, `/ac history <player>` → who flagged what, `/esmpl freeze <player>` → screenshare.
4. Start with `punishments.enabled: false` (alerts only) to verify there are no false positives on your server.
