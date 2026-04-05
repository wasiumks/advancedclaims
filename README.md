# AdvancedClaims

Advanced land protection plugin for Minecraft Paper 1.21.1 servers. Combines claim system, economy, coop management, time-limited claims, and an admin panel with full i18n support.

## Features

- **Chunk Protection** — Select two corners with a wooden axe and purchase protected territory with `/claim`
- **Land Management** — Expand existing claims in any direction with `/claim expand`
- **Coop Management** — Add trusted players to your claims with `/claim coop`
- **Time Management** — Claims expire after a configurable period; extend with `/claim extend`
- **Economy** — Built-in balance system with admin commands for managing player money
- **GUI Menu** — Inventory-based interface for claim management, teleportation, and statistics
- **Particle Borders** — Visualize claim boundaries with `/menu show <nr>`
- **Admin Panel** — In-game GUI for managing max claim dimensions and plugin admins
- **Internationalization** — All messages configurable via language files (`messages_pl.yml`, `messages_en.yml`)
- **Database** — SQLite (default) or MySQL for persistent storage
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

| Command | Permission | Description |
|---------|-----------|-------------|
| `/claim` | Player | Buy selected claim |
| `/claim expand <nr> <direction> <blocks>` | Player | Expand claim (north/south/east/west) |
| `/claim coop add/remove <nr> <player>` | Player | Manage trusted players |
| `/claim extend <nr>` | Player | Extend claim expiration |
| `/claim admin` | Admin | Open admin settings panel |
| `/money` | Player | Check balance |
| `/money add <player> <amount>` | OP | Add money to player |
| `/money set <player> <amount>` | OP | Set player balance |
| `/menu` | Player | Open GUI menu |
| `/menu show <nr>` | Player | Toggle claim border particles |

## Configuration (config.yml)

```yaml
database:
  type: "sqlite"          # sqlite or mysql
  mysql:
    host: "localhost"
    port: 3306
    database: "minecraft_db"
    username: "root"
    password: "password"

super-admin: ""            # UUID of the super admin (from mcuuid.net)

settings:
  language: "pl"           # pl, en, or custom messages_XX.yml
  claim-price: 500.0
  tool-material: "WOODEN_AXE"
  expand-price-per-block: 10.0
  extend-price: 200.0
  claim-duration-days: 30
  max-claim-size-x: 300
  max-claim-size-z: 300
```

## Internationalization

Messages are stored in `plugins/AdvancedClaims/messages_XX.yml`. Two languages are included:
- `messages_pl.yml` — Polish (default)
- `messages_en.yml` — English

To add a new language, copy one of the files as `messages_XX.yml` (e.g. `messages_de.yml`), translate the strings, and set `settings.language: "de"` in `config.yml`.

Placeholders use `{0}`, `{1}`, `{2}` format.

## Admin System

1. Set `super-admin` in `config.yml` to your UUID
2. Use `/claim admin` in-game to open the admin panel
3. From the panel you can:
   - Adjust max claim dimensions (X/Z) with +/- buttons
   - View, add, and remove plugin admins
4. Both the super admin and added admins can manage the panel

## License

Open Source — free for private and commercial use.
