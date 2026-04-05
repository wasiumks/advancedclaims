# AdvancedClaims

Advanced land protection plugin for Minecraft Paper 1.21.1 servers. Combines claim system, economy, coop management, time-limited claims, granular permissions, claim flags, and an admin panel with full i18n support.

## Features

- **Chunk Protection** — Select two corners with a wooden axe and purchase protected territory
- **Land Management** — Expand existing claims in any direction
- **Coop Management** — Add trusted players with granular per-member permissions (8 categories: blocks, entities, containers, doors, workstations, redstone, liquids, interactions)
- **Claim Flags** — Per-claim toggles: PvP, TNT Damage, Creeper Damage, Mob Combat, Animal Spawning, Villager Trading, Monster Spawning
- **Time Management** — Claims expire after a configurable period; extend for a fee
- **Teleport System** — Set a home point per claim, teleport with cost and daily limit
- **Economy** — Built-in balance system with admin commands
- **GUI Menu** — Full inventory-based interface: claim list, claim actions (teleport/settings/members), flag toggles, permission management, admin panel
- **Particle Borders** — Visualize claim boundaries following terrain level
- **Admin Panel** — In-game GUI + commands for managing max claim dimensions and plugin admins
- **Internationalization** — All messages configurable via language files (`messages_pl.yml`, `messages_en.yml`)
- **Database** — SQLite (default) or MySQL
- **Docker** — Ready to run in containers

## Requirements

- Java 21
- Maven
- Paper 1.21.1 server

## Build

```bash
mvn clean package
```

Output: `target/advancedclaims-1.0-SNAPSHOT.jar`

## Docker

```bash
docker build -t minecraft-server .
docker run -p 25565:25565 minecraft-server
```

## Commands

All commands use the unified `/advcl` prefix.

### General

| Command                  | Description                          |
|--------------------------|--------------------------------------|
| `/advcl`                 | Open GUI menu                        |
| `/advcl help`            | Show all commands                    |
| `/advcl show <nr>`       | Toggle claim border particles        |

### Claims

| Command                                              | Description                        |
|------------------------------------------------------|------------------------------------|
| `/advcl claim`                                       | Buy selected claim                 |
| `/advcl claim expand <nr> <direction> <blocks>`      | Expand claim (north/south/east/west) |
| `/advcl claim coop add/remove <nr> <player>`         | Manage trusted players             |
| `/advcl claim extend <nr>`                           | Extend claim expiration            |
| `/advcl claim sethome <nr>`                          | Set teleport point (stand inside)  |
| `/advcl claim tp <nr>`                               | Teleport to claim (costs money)    |
| `/advcl claim flag <nr> <flag>`                      | Toggle a claim flag                |
| `/advcl claim perm <nr> <player> <permission>`       | Toggle a member permission         |

### Economy

| Command                                  | Description                   |
|------------------------------------------|-------------------------------|
| `/advcl money`                           | Check your balance            |
| `/advcl money add <player> <amount>`     | Add money to player (OP)     |
| `/advcl money set <player> <amount>`     | Set player balance (OP)      |

### Admin

| Command                              | Description                       |
|--------------------------------------|-----------------------------------|
| `/advcl admin`                       | Open admin settings GUI           |
| `/advcl admin add <player>`          | Add a plugin admin                |
| `/advcl admin remove <player>`       | Remove a plugin admin             |
| `/advcl admin maxsize <x> <z>`       | Set max claim dimensions          |

### Available Flags

`pvp`, `tnt_damage`, `creeper_damage`, `mob_combat`, `animal_spawning`, `villager_trading`, `monster_spawning`

### Available Permissions

`block_permissions`, `entity_interactions`, `container_access`, `door_access`, `workstation_usage`, `redstone_usage`, `liquid_management`, `interaction_rights`

## GUI Flow

1. `/advcl` opens the main menu (balance + claims list)
2. Clicking a claim opens an action menu: **Teleport** / **Settings** / **Members**
3. **Settings** — toggle claim flags (PvP, TNT, spawning, etc.)
4. **Members** — view coop members, click one to manage their 8 permission categories or remove them

## Configuration (config.yml)

```yaml
database:
  type: "sqlite"
  mysql:
    host: "localhost"
    port: 3306
    database: "minecraft_db"
    username: "root"
    password: "password"

super-admin: ""                # UUID of the super admin

settings:
  language: "pl"               # pl, en, or custom messages_XX.yml
  claim-price: 500.0
  tool-material: "WOODEN_AXE"
  expand-price-per-block: 10.0
  extend-price: 200.0
  claim-duration-days: 30
  max-claim-size-x: 300
  max-claim-size-z: 300
  teleport-price: 50.0
  teleport-daily-limit: 5
```

## Internationalization

Messages are stored in `plugins/AdvancedClaims/messages_XX.yml`. Two languages included:
- `messages_pl.yml` — Polish (default)
- `messages_en.yml` — English

To add a new language, copy a file as `messages_XX.yml`, translate it, and set `settings.language: "XX"` in `config.yml`. Placeholders use `{0}`, `{1}`, `{2}` format.

## Admin System

1. Set `super-admin` in `config.yml` to your UUID (e.g. from mcuuid.net)
2. Use `/advcl admin` to open the admin GUI, or manage via commands:
   - `/advcl admin add/remove <player>` — manage admins
   - `/advcl admin maxsize <x> <z>` — set max claim dimensions
3. Both the super admin and added admins have full access

## License

Open Source — free for private and commercial use.
