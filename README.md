<div align="center">

# 🛡️ AdvancedAntiCheat `v2.0.0`
## ⚡ 45 Detections • 📊 Cheat Confidence • 🧊 ScreenShare Freeze
### Next-Gen Heuristic Anti-Cheat & Staff Moderation Suite
### سیستم پیشرفته آنتی‌چیت، تحلیل رفتار بازیکن و اسکرین‌شر

[![Version](https://img.shields.io/badge/Version-2.0.0-crimson?style=for-the-badge)](https://github.com/alilegend608/Anti-cheat)
[![Checks](https://img.shields.io/badge/Detections-45%20Checks-ff6600?style=for-the-badge)](#-flags--detection-checks)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.13%20--%20Latest-brightgreen?style=for-the-badge&logo=minecraft)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-8+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Platform](https://img.shields.io/badge/Platform-Spigot%20%7C%20Paper%20%7C%20Purpur-00ADD8?style=for-the-badge)](https://www.spigotmc.org/)
[![Powered By](https://img.shields.io/badge/Powered%20By-zArthxz-gold?style=for-the-badge)](#-credits--سازنده)

<br>

## 🌐 Language / زبان
### [**🇬🇧 English Documentation**](#-english-documentation)
### [**🇮🇷 راهنمای کامل فارسی**](#-راهنمای-کامل-فارسی)

</div>

---

> [!IMPORTANT]
> **English:** Start with `punishments.enabled: false` (alert-only mode) to test for false positives on your server.
>
> **فارسی:** برای جلوگیری از کیک یا بن اشتباه، ابتدا پلاگین را در حالت `punishments.enabled: false` اجرا و آلرت‌ها را بررسی کنید.

---

# 🇬🇧 English Documentation

**AdvancedAntiCheat** is a lightweight, dependency-free and highly configurable anti-cheat for **Spigot, Paper and Purpur 1.13+**, running on **Java 8+**.

It combines **45 detection checks**, per-check **Violation Levels**, automatic **Kick/Temp-Ban escalation**, an intelligent **Cheat-Confidence Calculator**, and a complete **ScreenShare Freeze System** into one plugin.

---

## ✨ Core Features

| 🌟 Feature | 📖 Description |
|---|---|
| 🚩 **45 Detection Checks** | Movement, Combat, Packet, World and Miscellaneous detections — including `Simulation`, `Aims`, `Scaffold`, `XRay`, `AntiKB`, `WallClimb` and more |
| 📈 **Violation Levels** | Every flag increases the VL of its check; VL automatically decays over time |
| ⚖️ **Kick / Ban Limits** | Independent `kick-vl` and `ban-vl` for each check, plus global VL limits |
| 🔔 **Interactive Staff Alerts** | Shows who flagged, the check name, debug information and current VL — with hover/click support |
| 📊 **Cheat Confidence** | `/ac check <player>` calculates a `0%–99%` cheat probability and provides a clickable **FREEZE** button |
| 🧊 **ScreenShare Freeze** | `/esmpl freeze <player>` locks the suspect, isolates their chat and can automatically ban them if they log out |
| 🧾 **History & Statistics** | `/ac info`, `/ac history`, `/ac top`, `/ac stats`, `players.yml` and daily log files |
| 🛡️ **Anti-Dupe Protection** | Frozen players cannot move, break/place blocks, drop items, use commands, take damage or interact normally |
| 🌍 **Lag & Bedrock Aware** | High-ping handling, TPS protection, join/teleport/respawn grace periods and configurable Bedrock name-prefix exemption |
| 🔌 **External Ban Support** | Works with LiteBans, EssentialsX and other punishment plugins through configurable commands |
| ⚙️ **Live Configuration** | Tune checks, thresholds, messages, sounds, punishments and mitigation, then apply them with `/ac reload` |

---

## 🧠 How It Works

```text
🚩 Player Flags
      ↓
📈 VL Increases
      ↓
🔔 Staff Alert + Log
      ↓
📉 VL Decays Over Time
      ↓
⚖️ Kick / Temp-Ban / Setback / ScreenShare
```

- Every flag adds `vl-per-flag` to that check — default: `1.0`.
- Every **30 seconds**, `0.5` VL is removed from each check.
- Staff can investigate with `/ac check`, `/ac info` and `/ac history`.
- High VL values can trigger kicks, temporary bans or movement setbacks.
- Staff can always take manual control with `/esmpl freeze <player>`.

---

## ⚖️ VL, Kick & Ban System

Each check has independent punishment thresholds:

```yaml
checks:
  Reach:
    kick-vl: 6.0     # Reaching 6 VL  -> Kick
    ban-vl: 15.0     # Reaching 15 VL -> Temp-Ban
```

### 🥾 Kick

A player is kicked when:

- A check reaches its configured `kick-vl`; or
- The combined VL of all checks reaches `total-kick-vl`.

After a kick, the player's VL is halved. Repeat offenders therefore reach punishment thresholds faster.

### 🔨 Temporary Ban

A player is banned when:

- A check reaches its `ban-vl`;
- Combined VL reaches `total-ban-vl`; or
- The player is kicked **3 times within 30 minutes**.

Default ban duration:

```yaml
punishments:
  ban:
    duration: 1h
```

Supported duration examples: `30m`, `1h`, `12h`, `1d`, `7d`.

### 🧪 Safe Testing / Dry-Run

```yaml
punishments:
  enabled: false
```

Only alerts and logs will be generated — no kicks or bans.

For a single check, use:

```yaml
punish: false
```

### 🔌 External Punishment Plugins

If your server uses LiteBans, EssentialsX or another punishment plugin:

```yaml
punishments:
  ban:
    mode: command
```

Then configure the punishment command in the `commands:` section.

---

## 📊 Cheat-Confidence Calculator

Use:

```text
/ac check <player>
```

The result is a probability estimate, not an automatic proof. It combines multiple signals:

### 🧮 Calculation Model

1. **Per-check evidence**

   `Evidence = confidence-weight × min(1, VL / kick-vl)`

2. **Independent evidence combination**

   `P = 1 − ∏(1 − 0.85 × Evidence)`

3. **Confidence increases when:**
   - Flags occurred during the last 2 minutes;
   - Multiple categories flagged together, such as Movement + Combat;
   - The player has previous kicks, bans or violations.

4. **Confidence decreases when:**
   - Ping is high: approximately `×0.85` at `≥250ms` and `×0.70` at `≥500ms`;
   - The server is lagging.

| 📈 Confidence | 🚦 Verdict | 💡 Suggested Action |
|---:|---|---|
| `0–10%` | 🟢 Clean | No action needed |
| `10–30%` | 🟡 Low suspicion | Probably lag or network jitter |
| `30–55%` | 🟠 Suspicious | Spectate and monitor |
| `55–75%` | 🟠 Likely cheating | Consider a ScreenShare |
| `75–90%` | 🔴 Very likely | Use `/esmpl freeze <player>` |
| `90%+` | ⛔ Almost certain | Freeze or punish according to staff policy |

Each check has a configurable `confidence-weight`.

---

## 🧊 ScreenShare / Freeze System

Start a ScreenShare session with:

```text
/esmpl freeze <player>
```

### 🔒 While Frozen

A frozen player:

- ❌ Cannot move;
- ❌ Cannot break or place blocks;
- ❌ Cannot drop or use items normally;
- ❌ Cannot use commands, except configured allowed commands;
- ❌ Cannot take damage;
- ❌ Cannot interact with the world normally;
- ✅ Can only look around;
- 📢 Sees repeated titles/messages requesting a ScreenShare;
- 💬 Has private chat visible only to staff, when `freeze.private-chat` is enabled.

Default allowed commands:

```yaml
freeze:
  allowed-commands:
    - msg
    - tell
    - w
    - r
    - reply
```

### 🚨 Logout Punishment

If a frozen player leaves the server, they are automatically punished.

Default logout punishment duration: **7 days**, configurable through:

```yaml
freeze:
  logout-punish:
```

### 💾 Persistent Freeze

Frozen players are stored in `frozen.yml`, so the freeze survives a server restart.

Players with `esmpl.bypass` cannot be frozen.

---

## 🚩 Flags & Detection Checks

> 🔎 **Exact:** Implemented with deterministic Bukkit API logic.
>
> 🧪 **Heuristic / Approximate:** Implemented using Bukkit events and behavioral approximations because Bukkit does not expose raw network packets.

### 🏃 Movement Checks

| 🚩 Check | 🏷️ Type | 📖 Description |
|---|:---:|---|
| `Simulation` | Exact | Predicts natural player movement and detects invalid speed, Fly, Hover, jump height and gravity behavior |
| `NoFallA` | Exact | Detects negated or incorrectly received fall damage — GrimAC-style |
| `NegativeTimer` | Heuristic | Detects Timer below `0.7`, FakeLag and delayed packet/keep-alive responses |
| `Timer` | Heuristic | Detects abnormal game speed and more than 20 movement updates per second |
| `NoSlowA` | Exact | Detects movement without slowdown while eating, drawing a bow, blocking or using items |
| `NoSlowB` | Exact | Detects sprinting without enough food/hunger |
| `WallClimb` | Exact | Detects Spider-like vertical wall climbing |

### ⚔️ Combat Checks

| 🚩 Check | 🏷️ Type | 📖 Description |
|---|:---:|---|
| `Reach` | Exact | Detects attacks from an illegal distance |
| `Aims` | Exact | Detects KillAura/Aimbot behavior, invalid angles, snapping and multi-aura patterns |
| `AutoClickers` | Exact | Detects excessive CPS and unnaturally consistent click intervals |
| `AntiKB` | Exact | Detects reduced, cancelled or spoofed knockback |
| `AimModulo360` | Exact | Detects more than `320°` rotation between two packets/ticks |
| `AimDuplicateLook` | Heuristic | Detects repeated or duplicated look rotations; limited practical use |

> ⚠️ **AutoClickers note:** Drag Click and Double Click can produce false positives. Tune `autoclicker.max-cps` for your server.

### 📡 Packet & Protocol Checks

| 🚩 Check | 🏷️ Type | 📖 Description |
|---|:---:|---|
| `BadPacketA` | Exact | Duplicate or invalid held-item/hotbar slot |
| `BadPacketB` | Heuristic | Bypassing movement restrictions using an entity |
| `BadPacketC` | Exact | Interacting or attacking yourself |
| `BadPacketD` | Exact | Invalid pitch above `+90°` or below `-90°` |
| `BadPacketE` | Heuristic | Position disabler pattern related to `C04 → C06` |
| `BadPacketF` | Exact | Invalid or mismatched Stop-Sprint packet state |
| `BadPacketG` | Exact | Invalid or mismatched Stop-Sneak packet state |
| `BadPacketH` | Exact | Attacking without a swing animation or with an invalid animation order |
| `BadPacketI` | Heuristic | Spoofing flight ability or flight state |
| `BadPacketJ` | Heuristic | Spoofed vehicle/riding packets while not riding an entity |
| `BadPacketK` | Heuristic | Illegal Spectator-mode behavior or disabler patterns |
| `BadPacketL` | Heuristic | Disabler-related behavior; exact implementation details are not documented |
| `BadPacketM` | Heuristic | Disabler-related behavior; only the check name is documented |
| `BadPacketO` | Heuristic | Incorrect KeepAlive responses or KeepAlive flooding |
| `BadPacketP` | Exact | Invalid inventory slots/buttons, illegal clicks or click spam |
| `BadPacketQ` | Heuristic | Disabler-related behavior; only the check name is documented |
| `BadPacketR` | Heuristic | Disabler-related behavior; only the check name is documented |
| `BadPacketT` | Exact | Invalid motion/velocity values |
| `BadPacketU` | Heuristic | Invalid shield/sword block animation or use animation without valid context |
| `CrashB` | Heuristic | Sending Creative inventory actions outside Creative mode |
| `Post` | Heuristic | Invalid packet ordering, post-tick actions and version-dependent packet order checks |

> ℹ️ `BadPacketN` and `BadPacketS` do not exist in this version.

### 🌍 World & Block Checks

| 🚩 Check | 🏷️ Type | 📖 Description |
|---|:---:|---|
| `AirLiquidPlace` | Exact | Placing blocks against air, water or lava without a valid support |
| `DuplicateRotPlace` | Exact | Rotation below `10⁻⁴` while placing blocks |
| `FabricatedPlace` | Heuristic | Fabricated/synthetic placement cursor |
| `FarPlace` | Exact | Placing or interacting with blocks from an illegal distance |
| `InvalidPlace` | Heuristic | Invalid/infinite cursor values and placement crash attempts |
| `PositionPlace` | Exact | Placing blocks without looking at the target block |
| `RotationPlace` | Heuristic | Abnormal or random-looking rotation vectors while placing |
| `FastBreak` | Exact | Breaking blocks faster than the tool, effects and game mechanics allow |
| `Scaffold` | Exact | Detects fast automatic bridging beneath the player |
| `XRay` | Exact/Statistical | Detects statistically abnormal direct mining of hidden ores |

### 🧩 Miscellaneous Checks

| 🚩 Check | 🏷️ Type | 📖 Description |
|---|:---:|---|
| `EntityControl` | Exact | Controlling entities without a saddle, permission or natural movement conditions |

### 🔢 Check Count

| 📂 Category | 🔢 Active Checks |
|---|---:|
| 🏃 Movement | 7 |
| ⚔️ Combat | 6 |
| 📡 Packet & Protocol | 21 |
| 🌍 World & Block | 10 |
| 🧩 Miscellaneous | 1 |
| **Total** | **45** |

---

## 💬 Commands

### 🛡️ AntiCheat Commands

Main command: `/anticheat`  
Aliases: `/ac`, `/aac`, `/adac`

| 💬 Command | 📖 Description |
|---|---|
| `/ac help` | Shows the complete command list |
| `/ac check <player>` | Shows cheat confidence, strongest evidence and a clickable **FREEZE** button |
| `/ac info <player>` | Shows VL for every check and total previous flags |
| `/ac history <player> [n]` | Shows the latest flags: check, time and debug information |
| `/ac top` | Shows the most suspicious online players |
| `/ac checks [name]` | Lists all checks or displays details of one check |
| `/ac alerts [on/off]` | Enables or disables staff alerts for yourself |
| `/ac stats` | Shows general anti-cheat statistics |
| `/ac freeze <player>` | Freezes a player — same as `/esmpl freeze` |
| `/ac unfreeze <player>` | Unfreezes a player |
| `/ac toggle <check>` | Enables/disables a check until reload |
| `/ac reset <player\|all>` | Resets VL for one player or everyone |
| `/ac exempt <player> [minutes]` | Temporarily exempts a player from checks |
| `/ac unexempt <player>` | Removes a player's exemption |
| `/ac reload` | Reloads the configuration |

### 🧊 ScreenShare Commands

Main command: `/esmpl`

| 💬 Command | 📖 Description |
|---|---|
| `/esmpl freeze <player>` | Freezes the suspect and starts ScreenShare mode |
| `/esmpl unfreeze <player\|all>` | Releases one player or all frozen players |
| `/esmpl <player>` | Quickly toggles freeze/unfreeze |
| `/esmpl list` | Lists frozen players, including offline players |
| `/esmpl tp <player>` | Teleports staff to the suspect |
| `/esmpl check <player>` | Same as `/ac check <player>` |

---

## 🔑 Permissions

| 🔐 Permission | 👤 Default | 📖 Access |
|---|:---:|---|
| `anticheat.admin` | OP | Full administrative access: reload, reset, toggle, exempt and more |
| `anticheat.staff` | OP | Staff tools: check, info, history, top, checks, alerts and stats |
| `anticheat.notify` | OP | Receive flag alerts |
| `anticheat.bypass` | Nobody | Complete immunity from all checks |
| `esmpl.use` | OP | Access to `/esmpl` commands |
| `esmpl.bypass` | OP | Cannot be frozen |

---

## ⚙️ Recommended Configuration

Example check configuration:

```yaml
checks:
  Reach:
    enabled: true
    punish: true
    kick-vl: 6.0
    ban-vl: 15.0
    confidence-weight: 1.0
```

Example punishment configuration:

```yaml
punishments:
  enabled: false
  ban:
    duration: 1h
```

> 💡 Start with `punishments.enabled: false`, review alerts, tune the thresholds, and only then enable automatic punishments.

---

## 📦 Installation

1. Download `AdvancedAntiCheat-2.0.0.jar`.
2. Place it inside your server's `plugins/` directory.
3. **Restart the server.** Do not use `/reload`.
4. Edit:

   ```text
   plugins/AdvancedAntiCheat/config.yml
   ```

5. Apply changes with:

   ```text
   /ac reload
   ```

---

## 🛠️ Build From Source

Requirements: **Java 8+** and **Maven**.

```bash
git clone https://github.com/alilegend608/Anti-cheat.git
cd Anti-cheat
mvn clean package
```

The compiled JAR will be generated at:

```text
target/AdvancedAntiCheat-2.0.0.jar
```

---

## 📁 Plugin Files

```text
plugins/AdvancedAntiCheat/
├── 📄 config.yml                       # Checks, VL, alerts, freeze and punishments
├── 📊 players.yml                      # Kicks, bans and previous flags per player
├── 🧊 frozen.yml                       # Persistent frozen-player data
└── 📂 logs/
    └── 📜 flags-YYYY-MM-DD.log         # Daily flag and debug logs
```

---

## ⚠️ Compatibility, Limitations & Safety

- 📡 **Raw packets:** Bukkit plugins do not have direct access to raw network packets. Checks marked `Heuristic` are behavioral/event-based equivalents, not byte-level packet inspection like packet-based anticheats.
- 🧪 **Test before punishing:** No anti-cheat is completely false-positive-free. Start in alert-only mode.
- 🔌 **Artificial events:** Plugins such as mcMMO, VeinMiner, TreeCapitator and ability plugins may trigger `BadPacketH`, `Reach`, `Aims` or `FastBreak`. Set `punish: false` or exempt affected players if needed.
- 🌍 **Bedrock players:** Names beginning with `.` are ignored by default through `general.exempt-name-prefix`.
- 📶 **High ping:** Players above `general.max-ping` — default `1200ms` — are not checked. Timing checks are reduced during server lag.
- ✨ **Grace periods:** Movement checks are temporarily disabled after join, teleport and respawn using `join-grace-ms` and `teleport-grace-ms`.
- ↩️ **Setback:** When movement VL reaches `mitigation.setback-after-vl`, the player is returned to the last safe location.
- 🪨 **XRay:** This check is statistical and only flags abnormal hidden-ore discovery compared with mined blocks.
- 🧪 **Testing status:** Project notes report testing on Paper `1.20.4` with a real bot, including loading, commands, normal movement, sprint/jump, Speed/Hover detection, AntiKB, rollback freeze and automatic logout-ban. Other checks compile and load, but should still be tested on your own server.

---
---

<a id="-راهنمای-کامل-فارسی"></a>

<div dir="rtl">

# 🇮🇷 راهنمای کامل فارسی

**AdvancedAntiCheat v2.0.0** یک آنتی‌چیت کامل، سبک و قابل‌تنظیم برای **Spigot / Paper / Purpur نسخه 1.13 تا آخرین نسخه** و **Java 8+** است.

این پلاگین **۴۵ فلگ تشخیص تقلب**، سیستم **Violation Level**، **Kick/Ban خودکار**، محاسبه **درصد اطمینان چیتر بودن**، ابزار کامل **اسکرین‌شر و فریز**، لاگ تخلفات و ذخیره آمار بازیکنان را در کنار هم ارائه می‌دهد.

---

## ✨ امکانات اصلی

| 🌟 امکان | 📖 توضیح |
|---|---|
| 🚩 **۴۵ چک تشخیص** | فلگ‌های حرکتی، مبارزه، پکت، بلاک و متفرقه؛ از جمله `Simulation`، `Aims`، `Scaffold`، `XRay` و `AntiKB` |
| 📈 **Violation Level** | هر فلگ VL چک مربوط را افزایش می‌دهد و VL به‌مرور کاهش پیدا می‌کند |
| ⚖️ **کیک و بن خودکار** | حد مجاز جداگانه `kick-vl` و `ban-vl` برای هر چک + محدودیت مجموع VL |
| 🔔 **آلرت تعاملی استاف** | نمایش بازیکن، نام فلگ، اطلاعات دیباگ و VL با قابلیت هاور و کلیک |
| 📊 **درصد اطمینان تقلب** | محاسبه احتمال چیتر بودن بازیکن از `0 تا 99٪` با دستور `/ac check` |
| 🧊 **فریز اسکرین‌شر** | محدودسازی کامل بازیکن، چت خصوصی استاف و بن خودکار هنگام خروج |
| 🧾 **تاریخچه و آمار** | دستورات `info`، `history`، `top` و `stats` به‌همراه فایل `players.yml` |
| 🛡️ **محافظت در فریز** | جلوگیری از حرکت، کندن/گذاشتن بلاک، دراپ، آسیب دیدن و اجرای کامند |
| 🌍 **مناسب سرور لگ و بدراک** | کنترل پینگ، محافظت در برابر لگ، Grace Period و معافیت بازیکنان Bedrock |
| 🔌 **سازگار با پلاگین بن** | پشتیبانی از LiteBans، EssentialsX و سایر پلاگین‌ها از طریق دستور |
| ⚙️ **کانفیگ کامل** | تنظیم چک‌ها، حساسیت، پیام‌ها، مدت بن و Mitigation با `/ac reload` |

---

## 🧠 مسیر عملکرد پلاگین

</div>

```text
🚩 فلگ بازیکن
     ↓
📈 افزایش VL
     ↓
🔔 آلرت استاف + ثبت لاگ
     ↓
📉 کاهش تدریجی VL
     ↓
⚖️ کیک / بن / Setback / اسکرین‌شر
```

<div dir="rtl">

- هر بار فلگ شدن، مقدار `vl-per-flag` به VL همان چک اضافه می‌شود؛ مقدار پیش‌فرض `1.0` است.
- هر **۳۰ ثانیه**، مقدار `0.5` از VL هر چک کم می‌شود.
- استاف می‌تواند با `/ac check`، `/ac info` و `/ac history` مدارک را بررسی کند.
- VL بالا می‌تواند منجر به کیک، بن موقت یا Setback شود.
- برای بررسی حضوری نیز می‌توان از `/esmpl freeze <player>` استفاده کرد.

---

## ⚖️ سیستم VL، کیک و بن

نمونه تنظیمات هر چک:

</div>

```yaml
checks:
  Reach:
    kick-vl: 6.0     # رسیدن به VL 6  => کیک
    ban-vl: 15.0     # رسیدن به VL 15 => بن موقت
```

<div dir="rtl">

### 🥾 شرایط کیک

بازیکن در یکی از این حالت‌ها کیک می‌شود:

- VL یک چک به `kick-vl` برسد؛
- مجموع VL همه چک‌ها به `total-kick-vl` برسد.

بعد از کیک، VL بازیکن نصف می‌شود تا در صورت تکرار تخلف سریع‌تر به حد بن برسد.

### 🔨 شرایط بن

بازیکن در یکی از این حالت‌ها بن می‌شود:

- VL یک چک به `ban-vl` برسد؛
- مجموع VL به `total-ban-vl` برسد؛
- بازیکن ظرف **۳۰ دقیقه ۳ بار کیک** شده باشد.

مدت پیش‌فرض بن:

</div>

```yaml
punishments:
  ban:
    duration: 1h
```

<div dir="rtl">

نمونه مدت‌ها: `30m`، `1h`، `12h`، `1d`، `7d`

### 🧪 حالت تست بدون مجازات

</div>

```yaml
punishments:
  enabled: false
```

<div dir="rtl">

در این حالت فقط آلرت و لاگ ثبت می‌شود. برای غیرفعال‌سازی مجازات یک چک خاص نیز می‌توانید `punish: false` قرار دهید.

### 🔌 اتصال به LiteBans یا EssentialsX

اگر از پلاگین بن دیگری استفاده می‌کنید:

</div>

```yaml
punishments:
  ban:
    mode: command
```

<div dir="rtl">

سپس دستور موردنظر را در بخش `commands:` وارد کنید.

---

## 📊 سیستم درصد اطمینان تقلب

دستور:

</div>

```text
/ac check <player>
```

<div dir="rtl">

این عدد یک **تخمین احتمالاتی** است، نه مدرک قطعی. برای تصمیم‌گیری از آن همراه با History، Spectate و ScreenShare استفاده کنید.

### 🧮 مدل محاسبه

۱. مدرک هر چک:

</div>

```text
Evidence = confidence-weight × min(1, VL / kick-vl)
```

<div dir="rtl">

۲. ترکیب مدارک مستقل:

</div>

```text
P = 1 − ∏(1 − 0.85 × Evidence)
```

<div dir="rtl">

۳. مواردی که درصد را افزایش می‌دهند:

- فلگ‌های دو دقیقه اخیر؛
- فلگ هم‌زمان از چند دسته، مثل حرکت و مبارزه؛
- سابقه قبلی کیک، بن یا تخلف.

۴. مواردی که درصد را کاهش می‌دهند:

- پینگ `≥250ms`: تقریباً ضریب `×0.85`؛
- پینگ `≥500ms`: تقریباً ضریب `×0.70`؛
- لگ بودن سرور.

| 📊 درصد | 🚦 وضعیت | 💡 پیشنهاد |
|---:|---|---|
| `0–10٪` | 🟢 تمیز | نیاز به اقدام نیست |
| `10–30٪` | 🟡 سوءظن کم | احتمالاً لگ یا نوسان اینترنت |
| `30–55٪` | 🟠 مشکوک | تماشا و بررسی بیشتر |
| `55–75٪` | 🟠 احتمال زیاد تقلب | اسکرین‌شر مناسب است |
| `75–90٪` | 🔴 بسیار محتمل | اجرای `/esmpl freeze <player>` |
| `90٪+` | ⛔ تقریباً قطعی | فریز یا مجازات طبق تصمیم استاف |

وزن هر چک با `confidence-weight` در کانفیگ قابل تنظیم است.

---

## 🧊 سیستم فریز و اسکرین‌شر

شروع اسکرین‌شر:

</div>

```text
/esmpl freeze <player>
```

<div dir="rtl">

### 🔒 محدودیت‌های بازیکن فریزشده

- 🚶 نمی‌تواند حرکت کند؛
- ⛏️ نمی‌تواند بلاک بشکند یا بگذارد؛
- 🎒 نمی‌تواند به‌شکل عادی آیتم بیندازد یا استفاده کند؛
- 💬 فقط کامندهای مجاز می‌تواند اجرا کند؛
- ❤️ آسیب نمی‌بیند؛
- 🌍 نمی‌تواند با دنیای بازی تعامل عادی داشته باشد؛
- 👀 فقط می‌تواند دور سرش بچرخد؛
- 📢 عنوان و پیام تکراری اسکرین‌شر دریافت می‌کند؛
- 🔐 در صورت فعال بودن `freeze.private-chat`، چتش فقط برای استاف قابل مشاهده است.

کامندهای مجاز پیش‌فرض:

</div>

```yaml
freeze:
  allowed-commands:
    - msg
    - tell
    - w
    - r
    - reply
```

<div dir="rtl">

### 🚨 خروج از سرور هنگام فریز

اگر بازیکن فریزشده از سرور خارج شود، به‌صورت خودکار مجازات می‌شود. مدت پیش‌فرض این بن **۷ روز** است و از `freeze.logout-punish` قابل تغییر است.

### 💾 ماندگاری فریز

فریزها در `frozen.yml` ذخیره می‌شوند و بعد از ری‌استارت سرور هم باقی می‌مانند. بازیکنان دارای `esmpl.bypass` فریز نمی‌شوند.

---

## 🚩 توضیحات کامل فلگ‌ها

در این بخش عملکرد تمام چک‌ها توضیح داده شده است. فلگ‌هایی که جزئیات پیاده‌سازی آن‌ها محدود است، صریحاً مشخص شده‌اند.

### 🏃 فلگ‌های حرکتی

| 🚩 فلگ | 🏷️ عنوان | 📖 توضیح |
|---|---|---|
| `Simulation` | حرکت غیرطبیعی | بررسی می‌کند بازیکن طبیعی حرکت کند. پرش، گرانش، سرعت، Fly و Hover غیرعادی می‌توانند فلگ شوند. |
| `NoFallA` | آسیب سقوط | دریافت نکردن Fall Damage یا دریافت اشتباه/غیرطبیعی آن را بررسی می‌کند؛ سبک GrimAC. |
| `NegativeTimer` | تأخیر یا FakeLag | تایمر کمتر از `0.7`، FakeLag و تأخیر غیرعادی در پاسخ به بسته‌ها را بررسی می‌کند. |
| `Timer` | سرعت غیرعادی بازی | سریع یا کند شدن غیرمجاز Game Speed و ارسال بیش از ۲۰ آپدیت حرکت در ثانیه را بررسی می‌کند. |
| `NoSlowA` | عدم کندشدن هنگام Use Item | اگر بازیکن هنگام خوردن، کشیدن کمان، گرفتن سپر یا استفاده از آیتم کند نشود، فلگ می‌شود. |
| `NoSlowB` | دویدن بدون غذا | Sprint با سرعت غیرمجاز بدون Food Level کافی را بررسی می‌کند. |
| `WallClimb` | Spider | بالا رفتن عمودی و غیرمجاز از دیوار را شناسایی می‌کند. |

### ⚔️ فلگ‌های مبارزه

| 🚩 فلگ | 🏷️ عنوان | 📖 توضیح |
|---|---|---|
| `AimDuplicateLook` | چرخش تکراری | بسته‌هایی را بررسی می‌کند که مقدار چرخش آن‌ها ثابت یا تکراری باشد. کاربرد این فلگ محدود است. |
| `AimModulo360` | چرخش بیش از ۳۲۰ درجه | اگر اختلاف چرخش بین دو بسته یا تیک متوالی بیش از `320°` باشد، فلگ می‌شود. |
| `Reach` | Reach غیرقانونی | ضربه زدن از فاصله بیشتر از حد مجاز را شناسایی می‌کند. |
| `AntiKB` | عدم دریافت Knockback | کاهش، حذف یا دستکاری Knockback دریافتی را بررسی می‌کند. |
| `Aims` | KillAura / AimAssist | زاویه‌ها، Snap و الگوهای نشانه‌گیری غیرطبیعی را برای تشخیص KillAura و Aimbot بررسی می‌کند. |
| `AutoClickers` | کلیکر خودکار | CPS بسیار بالا و فاصله‌های بیش‌ازحد یکنواخت کلیک را بررسی می‌کند. |

> ⚠️ در `AutoClickers` ممکن است **Drag Click** یا **Double Click** باعث False Positive شود. مقدار `autoclicker.max-cps` را تنظیم کنید یا موقتاً `punish: false` بگذارید.

### 📡 فلگ‌های پکت و پروتکل

| 🚩 فلگ | 📖 عنوان و توضیح |
|---|---|
| `BadPacketA` | **اسلات آیتم تکراری یا اشتباه:** ارسال اسلات هات‌بار تکراری، نامعتبر یا ناسازگار با وضعیت بازیکن. |
| `BadPacketB` | **دور زدن حرکت با Entity:** استفاده از موجودات برای عبور از محدودیت‌های حرکتی. |
| `BadPacketC` | **تعامل با خود:** ارسال بسته تعامل یا حمله‌ای که هدف آن خود بازیکن باشد. |
| `BadPacketD` | **Pitch غیرمعتبر:** زاویه دید بیشتر از `+90` یا کمتر از `-90`. |
| `BadPacketE` | **دیسیبلر Position (`C04 → C06`):** بررسی الگوی بسته‌های موقعیت و چرخش برای شناسایی نوعی دیسیبلر. |
| `BadPacketF` | **بسته اشتباه توقف Sprint:** ارسال `Stop_Sprint` در وضعیت اشتباه یا ناسازگار. |
| `BadPacketG` | **بسته اشتباه توقف Sneak:** نسخه مربوط به Sneak و بررسی وضعیت غیرمجاز توقف آن. |
| `BadPacketH` | **حمله بدون Swing:** حمله بدون انیمیشن دست یا ارسال انیمیشن و حمله با ترتیب اشتباه. |
| `BadPacketI` | **اسپوف قابلیت پرواز:** Fly Spoof یا گزارش وضعیت پرواز بدون داشتن شرایط مجاز. |
| `BadPacketJ` | **بسته‌های اسپوف وسیله:** ارسال بسته سواری درحالی‌که بازیکن سوار Entity یا وسیله‌ای نیست. |
| `BadPacketK` | **دیسیبلر Spectator:** بررسی بسته‌ها و وضعیت‌های غیرقانونی مرتبط با Spectator. |
| `BadPacketL` | **فلگ دیسیبلر:** برای رفتارهای مرتبط با دیسیبلر استفاده می‌شود؛ توضیح فنی دقیقی از پیاده‌سازی آن ثبت نشده است. |
| `BadPacketM` | **فلگ دیسیبلر:** در این نسخه فقط نام چک مشخص/فارسی‌سازی شده و جزئیات فنی بیشتری ثبت نشده است. |
| `BadPacketN` | ⛔ **وجود ندارد:** این فلگ در نسخه فعلی پیاده‌سازی نشده است. |
| `BadPacketO` | **KeepAlive Flood:** پاسخ اشتباه یا تکراری به KeepAlive و ایجاد Flood. |
| `BadPacketP` | **کلیک غیرمجاز Inventory:** اسلات، دکمه یا نوع کلیک نامعتبر و اسپم کلیک. |
| `BadPacketQ` | **دیسیبلر:** در این نسخه فقط نام چک مشخص/فارسی‌سازی شده و جزئیات فنی بیشتری ثبت نشده است. |
| `BadPacketR` | **دیسیبلر:** در این نسخه فقط نام چک مشخص/فارسی‌سازی شده و جزئیات فنی بیشتری ثبت نشده است. |
| `BadPacketS` | ⛔ **وجود ندارد:** این فلگ در نسخه فعلی پیاده‌سازی نشده است. |
| `BadPacketT` | **Motion نامعتبر:** بررسی مقادیر حرکت یا Velocity اشتباه و غیرمجاز. |
| `BadPacketU` | **انیمیشن بلاک اشتباه:** انیمیشن‌های غیرمجاز سپر، شمشیر بلاک یا استفاده از آیتم در وضعیت نامعتبر. |
| `CrashB` | **Creative Action بدون Creative:** ارسال عملیات یا بسته Creative در گیم‌مود غیرمجاز. |
| `Post` | **ترتیب اشتباه بسته‌ها:** ناسازگاری ترتیب پکت‌ها و انجام اکشن‌ها در تیک یا ترتیب غیرعادی. ترتیب بسته‌ها ممکن است در نسخه‌های مختلف متفاوت باشد. |

### 🌍 فلگ‌های بلاک و تعامل با جهان

| 🚩 فلگ | 🏷️ عنوان | 📖 توضیح |
|---|---|---|
| `AirLiquidPlace` | Place روی هوا/آب/لاوا | قرار دادن بلاک روی هیچ‌چیز یا بدون داشتن تکیه‌گاه معتبر. |
| `DuplicateRotPlace` | چرخش غیرطبیعی هنگام Place | چرخش بسیار کوچک یا تکراری، کمتر از `10⁻⁴`، هنگام گذاشتن بلاک. |
| `FabricatedPlace` | Cursor ساختگی | برای بررسی Cursor ساختگی استفاده می‌شود؛ در این نسخه توضیح محدودی ثبت شده است. |
| `FarPlace` | Reach غیرمجاز در Place | گذاشتن یا تعامل با بلاک از فاصله‌ای بیشتر از حد مجاز. |
| `InvalidPlace` | Cursor بی‌نهایت / Crash | مقادیر بی‌نهایت یا نامعتبر Cursor را برای شناسایی Crasher، BYPASS و تلاش برای کرش بررسی می‌کند. |
| `PositionPlace` | Place بدون نگاه کردن | اگر بازیکن بدون نگاه کردن به بلاک آن را قرار دهد، فلگ می‌شود. |
| `RotationPlace` | بردارهای چرخش غیرعادی | Cursor و بردارهای چرخش تصادفی، شدید یا غیرطبیعی هنگام Place را بررسی می‌کند. |
| `FastBreak` | شکستن سریع بلاک | سرعت کندن بلاک را با نوع بلوک، ابزار، افکت و مکانیک مجاز بازی مقایسه می‌کند. |
| `Scaffold` | پلی‌سازی خودکار | تشخیص بریج زدن سریع و خودکار زیر پا. |
| `XRay` | استخراج آماری اور | نسبت اورهای پنهان پیداشده را به بلاک‌های کنده‌شده بررسی و رفتار غیرعادی را فلگ می‌کند. |

### 🧩 فلگ‌های متفرقه

| 🚩 فلگ | 🏷️ عنوان | 📖 توضیح |
|---|---|---|
| `EntityControl` | کنترل غیرمجاز Entity | کنترل موجودات بدون Saddle، بدون شرایط مجاز یا با روش و سرعت غیرطبیعی. |

### 🔢 تعداد فلگ‌ها

| 📂 دسته | 🔢 تعداد |
|---|---:|
| 🏃 حرکتی | 7 |
| ⚔️ مبارزه | 6 |
| 📡 پکت و پروتکل | 21 |
| 🌍 بلاک و جهان | 10 |
| 🧩 متفرقه | 1 |
| **مجموع** | **45** |

> ℹ️ عناوین `BadPacketN` و `BadPacketS` در شمارش محاسبه نشده‌اند، چون در این نسخه وجود ندارند.

---

## 💬 دستورات آنتی‌چیت

دستور اصلی: `/anticheat`  
مخفف‌ها: `/ac`، `/aac`، `/adac`

| 💬 دستور | 📖 کاربرد |
|---|---|
| `/ac help` | نمایش لیست کامل دستورات |
| `/ac check <player>` | درصد اطمینان چیتر بودن، قوی‌ترین مدارک و دکمه کلیکی **FREEZE** |
| `/ac info <player>` | VL تمام چک‌ها و مجموع فلگ‌های قبلی بازیکن |
| `/ac history <player> [n]` | نمایش n فلگ آخر: نام چک، زمان و اطلاعات دیباگ |
| `/ac top` | مشکوک‌ترین بازیکنان آنلاین |
| `/ac checks [name]` | لیست همه چک‌ها یا جزئیات یک چک؛ سبز فعال، قرمز غیرفعال و `*` تقریبی |
| `/ac alerts [on/off]` | روشن/خاموش کردن آلرت برای خودتان |
| `/ac stats` | آمار کلی پلاگین |
| `/ac freeze <player>` | فریز بازیکن؛ معادل `/esmpl freeze` |
| `/ac unfreeze <player>` | آزاد کردن بازیکن |
| `/ac toggle <check>` | فعال/غیرفعال کردن یک چک تا Reload |
| `/ac reset <player\|all>` | ریست VL یک بازیکن یا همه بازیکنان |
| `/ac exempt <player> [minutes]` | معافیت موقت بازیکن از چک‌ها |
| `/ac unexempt <player>` | حذف معافیت بازیکن |
| `/ac reload` | بارگذاری مجدد کانفیگ |

---

## 🧊 دستورات اسکرین‌شر

دستور اصلی: `/esmpl`

| 💬 دستور | 📖 کاربرد |
|---|---|
| `/esmpl freeze <player>` | فریز بازیکن برای اسکرین‌شر |
| `/esmpl unfreeze <player\|all>` | آزاد کردن یک نفر یا همه |
| `/esmpl <player>` | فریز/آنفریز سریع با یک دستور |
| `/esmpl list` | لیست فریزشده‌ها، حتی آفلاین‌ها |
| `/esmpl tp <player>` | تلپورت به بازیکن مشکوک |
| `/esmpl check <player>` | معادل `/ac check <player>` |

---

## 🔑 پرمیشن‌ها

| 🔐 پرمیشن | 👤 پیش‌فرض | 📖 کاربرد |
|---|:---:|---|
| `anticheat.admin` | OP | دسترسی کامل: reload، reset، toggle، exempt و سایر مدیریت‌ها |
| `anticheat.staff` | OP | ابزارهای استاف: check، info، history، top، checks، alerts و stats |
| `anticheat.notify` | OP | دریافت آلرت فلگ‌ها |
| `anticheat.bypass` | هیچ‌کس | معافیت کامل از همه چک‌ها |
| `esmpl.use` | OP | استفاده از دستورات `/esmpl` |
| `esmpl.bypass` | OP | فریز نشدن |

---

## 📦 نصب

۱. فایل `AdvancedAntiCheat-2.0.0.jar` را داخل پوشه `plugins/` قرار دهید.

۲. سرور را **ری‌استارت** کنید؛ از `/reload` استفاده نکنید.

۳. فایل زیر ساخته می‌شود:

</div>

```text
plugins/AdvancedAntiCheat/config.yml
```

<div dir="rtl">

۴. حساسیت‌ها و پیام‌ها را ویرایش کنید و دستور `/ac reload` را اجرا کنید.

۵. برای شروع امن، ابتدا این مقدار را قرار دهید:

</div>

```yaml
punishments:
  enabled: false
```

<div dir="rtl">

پس از چند روز بررسی آلرت‌ها و رفع False Positiveها، مجازات خودکار را فعال کنید.

---

## 🛠️ ساخت از سورس

پیش‌نیازها: **Java 8+** و **Maven**

</div>

```bash
git clone https://github.com/alilegend608/Anti-cheat.git
cd Anti-cheat
mvn clean package
```

<div dir="rtl">

فایل خروجی در مسیر زیر ساخته می‌شود:

</div>

```text
target/AdvancedAntiCheat-2.0.0.jar
```

<div dir="rtl">

---

## 📁 فایل‌های پلاگین

</div>

```text
plugins/AdvancedAntiCheat/
├── 📄 config.yml                       # تنظیمات چک‌ها، VL، آلرت، فریز و مجازات
├── 📊 players.yml                      # آمار کیک/بن و فلگ‌های قبلی بازیکنان
├── 🧊 frozen.yml                       # بازیکنان فریزشده
└── 📂 logs/
    └── 📜 flags-YYYY-MM-DD.log         # لاگ روزانه فلگ‌ها و اطلاعات دیباگ
```

<div dir="rtl">

---

## ⚠️ نکات مهم، سازگاری و محدودیت‌ها

- 📡 **دسترسی به پکت خام:** پلاگین‌های Bukkit دسترسی مستقیم به پکت‌های خام شبکه ندارند. فلگ‌های «تقریبی/Heuristic» با Eventها و منطق رفتاری پیاده‌سازی شده‌اند، نه بررسی بایت‌به‌بایت پکت مثل Grim یا Vulcan.
- 🧪 **اول بدون بن تست کنید:** هیچ آنتی‌چیتی کاملاً عاری از False Positive نیست. چند روز در حالت Alert-Only اجرا کنید و سپس کیک/بن را فعال کنید.
- 🔌 **پلاگین‌های دارای Event مصنوعی:** mcMMO، VeinMiner، TreeCapitator و پلاگین‌های Ability ممکن است باعث فلگ `BadPacketH`، `Reach`، `Aims` یا `FastBreak` شوند. در صورت نیاز `punish: false` کنید یا بازیکن را Exempt کنید.
- 🌍 **بازیکنان Bedrock:** بازیکنان Geyser/Floodgate با پیشوند `.` به‌صورت پیش‌فرض نادیده گرفته می‌شوند؛ تنظیم `general.exempt-name-prefix`.
- 📶 **پینگ بالا:** بازیکنان با پینگ بیشتر از `general.max-ping` — پیش‌فرض `1200ms` — چک نمی‌شوند. هنگام لگ سرور نیز چک‌های زمان‌بندی محدود می‌شوند.
- ✨ **Grace Period:** بعد از Join، Teleport و Respawn، چک‌های حرکتی برای چند ثانیه طبق `join-grace-ms` و `teleport-grace-ms` غیرفعال می‌شوند.
- ↩️ **Setback:** بعد از رسیدن VL حرکتی به `mitigation.setback-after-vl`، بازیکن به آخرین مکان امن بازگردانده می‌شود. برای خاموش کردن لغو Eventها: `mitigation.cancel-events: false`.
- 🪨 **XRay:** این فلگ آماری است و فقط نسبت غیرعادی کشف اورهای پنهان به بلاک‌های کنده‌شده را بررسی می‌کند.
- 🧪 **وضعیت تست:** طبق یادداشت پروژه، روی Paper `1.20.4` با بات واقعی موارد Load، دستورات، حرکت/اسپرینت/پرش عادی بدون فلگ اشتباه، تشخیص Speed و Hover، AntiKB، Freeze با ریل‌بک کامل و بن خودکار هنگام خروج در فریز تست شده‌اند. سایر چک‌ها کامپایل و لود شده‌اند؛ بااین‌حال روی سرور خودتان پیش از فعال‌سازی مجازات تست کنید.

</div>

---

<div align="center">

## 🚀 Quick Start / شروع سریع

### 📥 Install → 🧪 Alert-Only Test → ⚙️ Tune Config → 🛡️ Enable Punishments

<br>

## 🏆 Credits / سازنده

Developed & Maintained with ❤️  
### **⚡ Powered By `zArthxz`**

<br>

⭐ If you find this project useful, consider starring the repository!  
⭐ اگر پروژه براتون مفید بود، به ریپازیتوری ستاره بدید!

</div>
