# AGENTS.md

This file provides guidance to Agents when working with code in this repository.

## Project Overview

AdvancedClaims is a Minecraft Paper 1.21.1 plugin (Java 21) providing land claiming, economy, coop management, time-limited claims, admin panel, and full i18n support. Persists to SQLite (default) or MySQL.

## Build & Run

```bash
mvn clean package                          # outputs target/advancedclaims-1.0-SNAPSHOT.jar
docker build -t minecraft-server . && docker run -p 25565:25565 minecraft-server
```

No test framework configured.

## Architecture

Domain-driven package layout under `com.advancedclaims`:

```
├── AdvancedClaims.java       — Plugin main: thin orchestrator, wires dependencies
├── domain/
│   └── ClaimData.java        — Mutable claim model (bounds, expiry, coop members)
├── service/
│   ├── ClaimService.java     — Claim business logic (CRUD, collision, coop)
│   ├── EconomyService.java   — Balance operations (canAfford, deduct, add, set)
│   └── AdminService.java     — Admin list (super-admin from config + DB admins)
├── command/
│   ├── ClaimCommand.java     — /claim and subcommands (expand, coop, extend, admin)
│   ├── MoneyCommand.java     — /money (balance, add, set)
│   └── MenuCommand.java      — /menu (GUI, show particles)
├── listener/
│   └── ClaimListener.java    — Block protection, axe selection, first-join axe
├── gui/
│   ├── MenuGUI.java          — All inventory GUIs + particle borders
│   └── ItemBuilder.java      — Static ItemStack/button factory
├── persistence/
│   └── DatabaseManager.java  — JDBC (SQLite/MySQL), tables: players, claims, claim_coops, admins
└── util/
    ├── Messages.java         — i18n: loads messages_XX.yml, placeholder substitution, Component factory
    └── SpatialUtil.java      — AABB math: isInside, isColliding
```

## Key Patterns

- **Dependency flow**: Main → Services → DatabaseManager. Commands/GUI depend on Services, never on DB directly.
- **ClaimService** is the single source of truth for in-memory claims. All reads/writes go through it.
- **Messages** handles all user-facing strings via `messages_XX.yml` files with `{0}`-style placeholders. Two built-in langs: `pl`, `en`.
- **ItemBuilder** eliminates repeated ItemStack/meta boilerplate in GUI code.
- **SpatialUtil** centralizes AABB collision and point-in-bounds checks.
- **ClaimData.canInteract(uuid)** checks both owner and coop — used by listener protection.
- Claims auto-extend Y by -20/+50 from selected points.
- Claims have `expiresAt` (epoch millis, 0 = never). Expired claims are skipped in protection checks.
- Admin system: `super-admin` UUID in config.yml + additional admins stored in DB `admins` table, manageable via in-game GUI.
- Uses Paper Adventure API for all chat messages.
- `maven-shade-plugin` produces a fat JAR.
