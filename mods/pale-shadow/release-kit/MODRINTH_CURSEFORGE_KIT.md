# Pale Shadow v1.0.0 — Modrinth & CurseForge Release + Monetization Kit

Everything you need to publish **Pale Shadow** on **Modrinth** and **CurseForge** and start earning creator payouts legally under the Minecraft EULA.

---

## 1. Ready-to-Upload Files in This Workspace

- **Project Icon (512×512 PNG):** `mods/pale-shadow/release-kit/icon-512x512.png`
- **Gallery Cover Banner (1280×640 PNG):** `mods/pale-shadow/release-kit/banner-1280x640.png`
- **All 6 Verified Mod JARs:** `public/downloads/`
  1. `pale-shadow-1.0.0+1.21.4-fabric.jar`
  2. `pale-shadow-1.0.0+1.21.4-neoforge.jar`
  3. `pale-shadow-1.0.0+1.21.1-fabric.jar`
  4. `pale-shadow-1.0.0+1.21.1-neoforge.jar`
  5. `pale-shadow-1.0.0+1.20.1-fabric.jar`
  6. `pale-shadow-1.0.0+1.20.1-forge.jar`

---

## 2. Copy-Paste Project Metadata

- **Project Name:** `Pale Shadow`
- **Slug / URL:** `pale-shadow`
- **Short Summary (max ~150 chars):**
  > A supernatural rival stalks you from Day 1, learns how you fight, raids your chests with real clues, and commands the Hollow Enclave.
- **Categories:** `Mobs`, `Adventure`, `Combat`, `Horror` (on CurseForge: `Mobs`, `Adventure and RPG`, `World Gen`)
- **Environment / Side:** `Client and Server` (Required on both)
- **License:** `MIT`
- **Source Code URL:** `https://github.com/ip7629778-boop/minecraft-schematics/tree/main/mods/pale-shadow`
- **Issue Tracker URL:** `https://github.com/ip7629778-boop/minecraft-schematics/issues`
- **Website / Wiki URL:** `https://ip7629778-boop.github.io/minecraft-schematics/`

---

## 3. Copy-Paste Full Project Description (Modrinth & CurseForge)

```markdown
# Pale Shadow

**Pale Shadow** adds a persistent supernatural rival and an entire dark faction to your Minecraft world. Instead of randomly spawning like ordinary monsters, the Rival watches you from Day 1, escalates through a multi-day horror cycle, adapts to how you fight, launches coordinated chest heists, and builds a raidable dark village called the **Hollow Enclave**.

---

## The 7-Day Escalation Cycle

- **Day 1 — Silent Stalking:** With zero warnings or chat alerts, pale figures crouch and watch from nearby cover, creeping closer before vanishing into shadow when spotted.
- **Days 2–4 — Scare-Punches & Creeping:** Sudden non-lethal ambush punches and unsettling close encounters ramp up the tension.
- **Day 4 — The Hollow Enclave Appears:** A sprawling dark village generates `460–780` blocks from your base, complete with cottages, irrigated farmlands, 4 descendable watchtowers staffed by bow-wielding Shadow Scouts, 5 patrolling Pale Shadows, gate Wardens, and a guarded two-level **Vault Sanctum** (4 upper guards + 2 lower vault guards).
- **Days 5–6.5 — Challenging Phase:** Your Rival steps out for hit-and-run PvP skirmishes, learning your combat habits (shield usage, bow/crossbow spam, melee aggression) and equipping better counter-tactics.
- **Day 7+ — Coordinated Heists:** Raiders breach doors (wood, copper, or iron) to steal 1–3 valuable stacks from unprotected chests—never destroying your house. When you are home, **two raiders arrive together**: your Rival engages you as a distraction while a **Night Pilferer** slips past to loot your chests and leave a cheeky **Looted Note** plus a dark-ash escape trail leading back to the Hollow Enclave.

Every stolen item is preserved safely in the Enclave's Vault Sanctum until you raid the compound and reclaim it.

---

## 4-Tier Rival Progression

Defeating your Rival grants a **3.5-day breather** to loot the Hollow Enclave and upgrade your gear before the next stronger generation rises:

1. **Tier 1 (Wood):** Wooden Sword, no shield — fast, cunning starter rival.
2. **Tier 2 (Iron):** Iron gear + Shield, smarter strafing and healing behind cover.
3. **Tier 3 (Diamond):** Diamond gear + Shield, smoke-bomb escapes, Ender-Pearl flanking.
4. **Tier 4 (Netherite):** Netherite endgame boss with high-tier drops and adaptive PvP AI.

Want to end the cycle permanently? Use the **Pale Mask** dropped by your Rival to craft the **Banishment Seal**.

---

## New Entities

- **Pale Rival** — Named supernatural antagonist with adaptive PvP AI, shield blocking, tactical healing, and smoke/pearl mobility.
- **Shadow Scout** — Silent wild stalker; on Enclave watchtowers, fires warning arrows at approaching players and swaps to an Iron Sword to descend the stairs if you breach the compound.
- **Night Pilferer** — Agile stealth thief that breaches doors, snatches valuable drops and chest loot, and coordinates distractions with the Rival.
- **Enclave Warden** — Heavy armored sentinel patrolling the four gateways of the Hollow Enclave.

---

## Craftable Counterplay Tools

- **Tracker Compass** (`Compass + Calling Card`) — Pulses a soul-flame trail showing exact direction and distance to the Hollow Enclave.
- **Chest Ward Lock** (`Amethyst Shard + Iron Ingots + Chain`) — Right-click any chest or barrel to seal it against stealth heists.
- **Decoy Trap Chest** (`Iron + Redstone + Glow Ink Sac + Chest + Tripwire Hook`) — Baits raiders, marks them with **Glowing** + **Slowness**, and sounds an alarm.
- **Ender Snare** (`Crying Obsidian + Ender Pearl + Chain`) — Anchors a 24-block radius for 60 seconds so the Pale Rival cannot Ender-Pearl away mid-fight.
- **Banishment Seal** (`Obsidian + Soul Lanterns + Amethyst + Pale Mask`) — Permanently banishes the Pale Shadow bloodline from your world (reversible with `/paleshadow reset`).

---

## Commands (OP / Testing)

- `/paleshadow status` — View current Rival, Tier, Cycle Day, active combat adaptations, and Enclave status.
- `/paleshadow stalk` / `scare` / `challenge` / `ambush` / `heist` — Trigger faction encounters on demand.
- `/paleshadow enclave [1..4]` — Generate a Tier 1–4 Hollow Enclave nearby.
- `/paleshadow testhouse` — Spawn a furnished starter house with test gear for rapid playtesting.
- `/paleshadow banish` / `reset` — Permanently banish or reset the Rival campaign.

---

## Supported Loaders & Versions

- **Minecraft 1.21.4:** Fabric *(requires Fabric API)* · NeoForge
- **Minecraft 1.21.1:** Fabric *(requires Fabric API)* · NeoForge
- **Minecraft 1.20.1:** Fabric *(requires Fabric API)* · Forge

*Works in both Singleplayer and Dedicated Multiplayer Servers.*
```

---

## 4. Copy-Paste v1.0.0 Changelog

```markdown
### Pale Shadow v1.0.0 — Initial Multi-Loader Release
- Added 4 custom dark faction entities: **Pale Rival**, **Shadow Scout**, **Night Pilferer**, and **Enclave Warden**.
- Added full 7-day escalation cycle (Day 1 silent stalking, Days 2–4 scare-punches, Day 4 Hollow Enclave, Days 5–6.5 hit-and-run challenges, Day 7+ coordinated 2-entity distraction heists & remote raids).
- Added 4-tier Rival escalation (`Wood → Iron → Diamond → Netherite`) with adaptive combat memory and 3.5-day post-defeat breather windows.
- Added double-size **Hollow Enclave** compound with cottages, outer farmlands, 4 descendable bow watchtowers, and a guarded two-level Vault Sanctum (4 upper + 2 lower Vault Guards) holding 100% of stolen player loot plus enclave treasure.
- Added craftable counterplay tools: **Tracker Compass**, **Chest Ward Lock**, **Decoy Trap Chest**, **Ender Snare**, and **Banishment Seal**.
- Built and verified natively for **1.21.4 (Fabric, NeoForge)**, **1.21.1 (Fabric, NeoForge)**, and **1.20.1 (Fabric, Forge)**.
```

---

## 5. Step-by-Step Upload Checklist

### A. Upload to Modrinth (Recommended First — Highest Per-Download Payouts)
1. Go to **https://modrinth.com** → Sign in (GitHub login works cleanly).
2. Click **`+` → New Project → Mod**.
3. Paste the **Name**, **Summary**, **Description**, **Categories**, and **MIT License** from Sections 2–3.
4. Upload **`mods/pale-shadow/release-kit/icon-512x512.png`** as the project icon.
5. In **Gallery**, upload **`mods/pale-shadow/release-kit/banner-1280x640.png`** (plus 2–3 in-game screenshots of the Pale Rival stalking you, the Hollow Enclave at dusk, and the Vault Sanctum — screenshots double download conversion!).
6. Go to **Versions → Create Version** and upload all **6** JARs from `public/downloads/` using this exact table:

| File to Upload | Version Number | Loader | Game Version | Required Dependency |
|---|---|---|---|---|
| `pale-shadow-1.0.0+1.21.4-fabric.jar` | `1.0.0+1.21.4-fabric` | Fabric | `1.21.4` | **Fabric API** (Required) |
| `pale-shadow-1.0.0+1.21.4-neoforge.jar` | `1.0.0+1.21.4-neoforge` | NeoForge | `1.21.4` | *None* |
| `pale-shadow-1.0.0+1.21.1-fabric.jar` | `1.0.0+1.21.1-fabric` | Fabric | `1.21.1` | **Fabric API** (Required) |
| `pale-shadow-1.0.0+1.21.1-neoforge.jar` | `1.0.0+1.21.1-neoforge` | NeoForge | `1.21.1` | *None* |
| `pale-shadow-1.0.0+1.20.1-fabric.jar` | `1.0.0+1.20.1-fabric` | Fabric | `1.20.1` | **Fabric API** (Required) |
| `pale-shadow-1.0.0+1.20.1-forge.jar` | `1.0.0+1.20.1-forge` | Forge | `1.20.1` | *None* |

7. Click **Submit for Review** (Modrinth moderation usually approves within 24–72 hours).
8. Once approved, open **Dashboard → Monetization / Payouts** to enable ad-revenue creator payouts and connect your payout method (PayPal / Wise / Bank / Gift card).

### B. Upload to CurseForge (Second Payout Stream + Huge Modpack Audience)
1. Go to **https://authors.curseforge.com** → Sign in.
2. Click **Create Project → Minecraft → Mods**.
3. Paste the same **Name**, **Summary**, **Description**, **MIT License**, and upload `icon-512x512.png`.
4. Under **Files**, upload all **6** JARs (select the matching loader + Minecraft version for each, and add `Fabric API` as a Required Dependency on the 3 Fabric files).
5. In **Project Settings → Rewards Program**, make sure **CurseForge Authors Rewards** is enabled so every download earns redeemable reward points (cash out via PayPal or Payoneer).

---

## 6. How to Maximize Earnings (100% EULA-Safe)

1. **Take 4 In-Game Screenshots Before Submitting:**
   - Pale Rival crouched watching you through trees at dusk (Day 1)
   - Two raiders arriving at your house (Rival fighting + Pilferer looting)
   - Wide view of the Hollow Enclave village & watchtowers at night
   - Inside the Vault Sanctum with loot chests & guards
2. **Post 1 Short-Form Video (YouTube Shorts / TikTok / Instagram Reels):**
   - Hook idea: *"Day 1: He just watches you silently. Day 7: He brings a friend to distract you while stealing your diamonds — and leaves a mocking note leading back to his dark village."*
   - Pin a comment linking to your **Modrinth** page (Modrinth tracks referral downloads cleanly and pays per download!).
3. **Add a Voluntary Ko-fi / Patreon Link:**
   - Once you create a free Ko-fi or Patreon page, paste the URL into Modrinth’s **Donation Links** and tell me so I can wire it into your website (`ip762 Mods`) too!
4. **Join a Server Host Affiliate Program (Optional, High RPM):**
   - Once your mod hits a few thousand downloads, programs like **Modrinth Hosting**, **BisectHosting**, or **Kinetic Hosting** give you a referral code (`25%–35%` commission per server signup) to display right on your Modrinth/CurseForge description.
