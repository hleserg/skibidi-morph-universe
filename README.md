<p align="center">
  <img src="src/main/resources/logo.png" alt="Skibidi Morph Universe" width="180" />
</p>

# Skibidi Morph Universe (`gman_morph`)

Transform into **6 original animated Astro bosses** right out of the box — and automatically unlock **up to 80 playable characters** across 6 factions when paired with optional Skibidi addon mods!

Built for **Minecraft 1.20.1 (Forge 47.2+)** + **GeckoLib 4**, with **100% English (`en_us`) and Russian (`ru_ru`) localization**.

---

## Key Features

- **6 Original Animated Astro Entities & Bosses (100% standalone):**
  - *Astro Interceptor*, *Astro Obliterator*, *Astro Carrier* (deploys Interceptors)
  - *Astro Duchess* (energy-whip lasso & warp flank)
  - *Titan Astro Duchess* (Red Notched BossBar, **Phase 2 Enrage <50% HP**, 6-orb spreads)
  - *Astro Mothership* (Colossal saucer, **Phase 2 Enrage**, double orbital sky-beams)
- **Kid-Friendly Controls & 3D Morph Menu (`G`):**
  - Rotatable live 3D preview with `[Idle / Attack]` pose toggle, `?` randomizer, search & Favorites (`★`)
  - Next-evolution hint (`Evo → Next`) right inside the preview card
  - **Radial Skill Wheel (`Left Alt`)** supporting both quick-tap and hold-release
  - **Dynamic Hotbar Skills (`1–4`)** + empty-hand `RMB / LMB / Shift+Scroll`
  - **Break Blocks toggle** (OFF by default so bases stay safe!)
- **Signature Combat & 1st-Person Feel:**
  - **5 distinct 3D First-Person weapon silhouettes**: Energy Katana, Astro Triple-Claw, Speaker Sonic Cannon, Camera Dual-Railgun, G-Man Core Gauntlet + holographic shield emitter
  - Duchess Energy-Whip Lasso & Throw, Detainer/Astro-Hand Projectile Catch & Reflect
  - Titan TV Man Black-Smoke Backstab & hovering **3D Mini-TV Drone**
  - G-Man Golden Hologram Decoy with rotating `HOLO_BEACON` rings
  - Live HUD status pills (`COMBO`, `LASSO`, `DEFLECT`, `SHIELD`, `DRONE`, `RAGE`) + cinematic Title banners & camera shake
- **5-Wave Astro Invasion & Titan Battle Director:**
  - Play as **Defend City (Alliance)**, **Lead Astro**, or **Lead G-Man**
  - 6 one-click Titan showdown presets with team roster tooltips, **`Random Battle!`**, live **Team A vs Team B BossBar** & cleanup button
  - Optional **Evolution Mode (`Evo: ON/OFF`)** across all characters
- **Alliance Command HQ v2 & Lost City Arch Portal:**
  - With **The Lost Cities** installed: builds a monumental Titan-sized **Arch Portal** near Overworld spawn leading to Lost City alongside Alliance HQ v2.
  - Standalone (without Lost Cities): builds **Alliance HQ v2** right near spawn!
  - 5 interactive Command Terminals: Invasion, Battles, Skill Kit, **Heal/Recharge Station**, and **2000-HP Holo-Dummy** with live 3-second rolling **DPS meter** (`Shift+RMB` to remove), plus a real cyan roof **Beacon** and showcase guards.

---

## Dependencies

| Mod | Type | Notes |
|---|---|---|
| **GeckoLib 4** (`geckolib`, `4.0+`) | **Required** | Required for 3D models & animations |
| **The Lost Cities** (`lostcities`) | Optional | Enables the Giant Arch Portal to Lost City |
| **Skibidi Toilet (VIT)** (`skibidi_toilet_vit`) | Optional | Dynamically unlocks addon character forms & sounds |
| **DNZ's Skibidi Toilet Mod** (`dnz_skibiditoiletmod`) | Optional | Dynamically unlocks G-Man, agents & sounds |
| **Skibidi Craft** (`skibidi_craft`) | Optional | Dynamically unlocks Titan G-Man, Juggernaut, Detainer, Camera-Astro |

> **Zero third-party assets bundled:** This repository and release `.jar` contain only original code, models, and textures. Optional addon character forms load dynamically only when you install those mods alongside this one.

---

## Quick Commands

- `/morph` — open 3D Morph Menu
- `/morph battle` — open Titan Battle Director (`/morph battle random` for random titans!)
- `/morph invasion <alliance|astro|gman|stop>` — start/stop 5-Wave Astro Invasion
- `/morph evolution <on|off|upgrade>` — toggle Evolution Mode
- `/morph dummy` — spawn a 2000-HP DPS Training Dummy
- `/morph portal [tp|build]` — teleport to or build the Arch Portal / HQ
- `/morph hq` — build Alliance Command HQ v2 ahead of you

---

## Building from Source

Requires **JDK 17**.

```bash
./gradlew build
```

Output jar: `build/libs/gman_morph-3.4.0.jar`

---

## Русский / Russian

**Skibidi Morph Universe** — мод для **Minecraft 1.20.1 (Forge)**, добавляющий **6 собственных анимированных Астро-боссов** и автоматически открывающий **до 80 персонажей** из опциональных Skibidi-модов!
- Удобное 3D-меню на **`G`**, радиальное колесо на **`Left Alt`**, навыки на **`1–4`**, **Блоки: ВЫКЛ** по умолчанию.
- **5-волновое Астро-Вторжение**, **Пульт Битв Титанов** (`Случайный бой!` + командный BossBar), **Режим Эволюции**, **Фаза 2** у боссов.
- **Штаб Альянса v2** с 5 терминалами (вкл. лечилку и Голо-Мишень с DPS-метром) и **гигантская Арка-Портал** в `Lost Cities`.
- Полная локализация на **русский и английский** языки. Чужие модели внутрь `.jar` не включены.

---

## License

Licensed under the [MIT License](LICENSE).
