# ClassDrop

**Offline classroom file & clipboard sharing** — the teacher laptop is the hub; students join from any browser. No app install. No cloud upload for local sessions.

> Files stay on the host. Students open a link, enter a room code, and share.

**Stack:** Java 17 · Swing host UI · JDK `HttpServer` · MySQL 8 (optional) · HTML/CSS/JS student client · Nayuki QR

---

## Screenshots

### Host desktop

<p align="center">
  <img src="project_images/host-main.png" alt="ClassDrop host — room code, QR, live transfers" width="820" />
</p>

<p align="center">
  <img src="project_images/host-mode-select.png" alt="Mode selector — Hotspot, LAN, Internet" width="520" />
  &nbsp;
  <img src="project_images/host-connect-help.png" alt="How students connect offline" width="420" />
</p>

### Student web (phone)

<p align="center">
  <img src="project_images/student-join.jpeg" alt="Join room on phone" width="280" />
  &nbsp;
  <img src="project_images/student-room.jpeg" alt="Share and download files in the room" width="280" />
</p>

---

## Why ClassDrop

Campus Wi‑Fi often isolates clients (phones cannot talk to each other). Cloud drives burn mobile data and leave classroom files on third-party servers. ClassDrop turns the **presenter laptop** into a local hub:

| Mode | When to use | Students open |
|------|-------------|---------------|
| **HOTSPOT** | Reliable offline classroom (recommended) | `http://192.168.137.1:8080` |
| **LAN** | Same private Wi‑Fi / lab LAN | `http://<host-ip>:8080` |
| **INTERNET** | Phones cannot join hotspot | Public tunnel URL + passphrase |

---

## Quick start

**Requirements:** JDK 17+, Windows 10/11 (for Mobile Hotspot). MySQL 8 optional — the app runs in memory if the DB is offline.

```cmd
launch-classdrop.bat
```

Or:

```bash
mvn clean package
java -jar target/classdrop-1.0.0.jar
```

### Classroom (offline hotspot)

1. Turn on **Windows Mobile Hotspot**.
2. Launch ClassDrop → Mode **HOTSPOT** → wait for **OFFLINE READY**.
3. Once: run `scripts/allow-firewall-8080.bat` as Administrator.
4. Students join the hotspot Wi‑Fi, turn **mobile data off**, scan the Room QR (or open `http://192.168.137.1:8080`).
5. Enter the 6-digit room code and a display name.

Use **How Students Connect** / **Copy Invite Pack** in the host UI for the exact script.

### Same Wi‑Fi (LAN)

Set Mode to **LAN**. Students open the Direct URL shown on the host (for example `http://192.168.0.106:8080/r/610127`). The hotspot confirmation checkbox is **not** required in LAN mode.

### Internet Share (optional)

Mode **INTERNET** + room passphrase. Needs host uplink and `cloudflared`. See [docs/INTERNET_SHARE_GUIDE.md](docs/INTERNET_SHARE_GUIDE.md).

More detail: [docs/FULL_OFFLINE_CONNECTION_PLAN.md](docs/FULL_OFFLINE_CONNECTION_PLAN.md) · [docs/OFFLINE_CHEAT_SHEET.md](docs/OFFLINE_CHEAT_SHEET.md)

---

## Features

- **6-digit rooms** with QR join links and optional room passphrase (Internet Share)
- **Streaming uploads/downloads** (64 KB chunks, 100 MB cap) — no full-file RAM load
- **Classroom clipboard** for short text / code snippets
- **Host Swing console** — live transfers, devices, history, logs, Open / Save As
- **Snapshots** — serialize session state and restore later
- **MySQL persistence** with automatic in-memory fallback
- **Captive-portal bounce** helpers so phones can find the site on a “no internet” hotspot

---

## Architecture

```
 Student browsers  ──HTTP :8080──►  Host laptop
                                      │
                    ┌─────────────────┴──────────────────┐
                    │  Swing UI  ◄──►  JDK HttpServer     │
                    │  Room / File / Clipboard services   │
                    │  MySQL (optional) or in-memory      │
                    └────────────────────────────────────┘
```

Key pieces: `RoomService`, `FileService` + `MultipartParser`, `ClipboardService`, `SnapshotService`, `CleanupTask`, JDBC repositories under `com.classdrop.db`.

---

## Database (optional)

Schema lives in `schema.sql` (`sessions`, `devices`, `transfers`, `snippets`). If MySQL is unreachable, repositories degrade gracefully and the classroom session continues in memory.

---

## Project layout

```
src/main/java/com/classdrop/   # Java host + HTTP API
src/main/resources/web/        # Student UI (index.html, app.css, app.js)
scripts/                       # Hotspot / firewall helpers
docs/                          # Setup & connection guides
project_images/                # README screenshots
```

---

## Known limits

- Campus enterprise Wi‑Fi with client isolation usually needs **Hotspot**, not LAN-only.
- Internet Share depends on a working tunnel (`cloudflared`); a dead tunnel surfaces as a Cloudflare error, not ClassDrop.
- HTTPS on the local hub is out of scope for the local MVP.

Enhancement history: [docs/ENHANCEMENT_PLAN.md](docs/ENHANCEMENT_PLAN.md)

---

## Documentation pack

| Document | Purpose |
|----------|---------|
| [docs/PROJECT_REPORT.md](docs/PROJECT_REPORT.md) | Full project detail report |
| [docs/VIVA_EXAMINER_ANSWERS.md](docs/VIVA_EXAMINER_ANSWERS.md) | Oral exam talking points |
| [docs/VIVA_CODE_WALKTHROUGH.md](docs/VIVA_CODE_WALKTHROUGH.md) | Where is the code? Functions, QR, files, libraries |
| [docs/diagrams/01-system-architecture.puml](docs/diagrams/01-system-architecture.puml) | PlantUML source — system architecture |
| [docs/diagrams/ClassDrop_System_Architecture.png](docs/diagrams/ClassDrop_System_Architecture.png) | Ready-to-print architecture figure |
| [docs/diagrams/02-core-class-model.puml](docs/diagrams/02-core-class-model.puml) | PlantUML source — core class model |
| [docs/diagrams/ClassDrop_Core_Class_Model.png](docs/diagrams/ClassDrop_Core_Class_Model.png) | Ready-to-print class model figure |
| [docs/diagrams/04-simple-classroom-flow.puml](docs/diagrams/04-simple-classroom-flow.puml) · [PNG](docs/diagrams/ClassDrop_Simple_Flow.png) | **Easy** step flow (print this) |
| [docs/diagrams/05-simple-where-data-lives.puml](docs/diagrams/05-simple-where-data-lives.puml) · [PNG](docs/diagrams/ClassDrop_Where_Data_Lives.png) | **Easy** where data lives (print this) |
| [docs/diagrams/03-data-flow-and-offline-connect.puml](docs/diagrams/03-data-flow-and-offline-connect.puml) · [PNG](docs/diagrams/ClassDrop_Data_Flow_Offline.png) | Detailed sequence (optional) |

PlantUML sources stay separate from the report body. Print the PNGs, or re-render from the `.puml` files if you edit them.

---

## License / author

Built for classroom file sharing — Farhan Sayed · KJSIM MCA.
