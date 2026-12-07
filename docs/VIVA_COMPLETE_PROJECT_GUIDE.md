# ClassDrop — Complete Viva / Project Understanding Guide

**Project:** ClassDrop — Offline Classroom File Sharing Hub  
**Stack:** Java 17 · Swing (host) · JDK `HttpServer` · Maven · optional MySQL · student browser (HTML/CSS/JS)  
**One-line pitch:** *The teacher’s laptop becomes a temporary classroom server. Students join over Hotspot/LAN (or optional Internet Share) in the browser — no app install, no cloud required for the core classroom path.*

Use this document to explain **what** the system is, **where** code lives, **how** it is built, and **how** connect + file-share logic works.

---

## 1. What problem does ClassDrop solve?

| Problem | ClassDrop answer |
|--------|-------------------|
| Campus Wi‑Fi often **isolates** phones from the teacher laptop | Use **Windows Mobile Hotspot** (`192.168.137.1`) so phones talk directly to the host |
| Cloud tools need internet / accounts | Core mode is **local HTTP** on the host; files stay under `data/` |
| Students shouldn’t install apps | **Browser-only** client (`index.html` + `app.js`) |
| Teacher needs to see / open student uploads | Host Swing UI lists transfers; **Open Selected / Save As** opens local disk files |

**Not claimed:** One QR that magically works from mobile data *and* offline hotspot without a tunnel. Physics still applies: phones must reach the host IP (Hotspot/LAN) **or** use **Internet Share** (Cloudflare tunnel + passphrase).

---

## 2. High-level architecture

```text
┌──────────────────────────── Host laptop ─────────────────────────────┐
│  App.main()                                                          │
│    ├─ RoomService / FileService / ClipboardService / TunnelService   │
│    ├─ ClassDropServer (0.0.0.0:8080)  ← HTTP APIs + static web       │
│    └─ ClassDropFrame (Swing)         ← teacher dashboard + QR        │
│                                                                      │
│  Disk: data/<sessionId>/…   optional MySQL audit metadata            │
└──────────────────────┬───────────────────────────────────────────────┘
                       │  HTTP (LAN / Hotspot / Tunnel)
                       ▼
              Student phones (Chrome)
              index.html + app.js → /join, /upload, /files, /download…
```

**Roles**

| Role | Runs | Job |
|------|------|-----|
| **Host (teacher)** | Java JAR + Swing | Creates session, shows room code/QR, shares files, opens student uploads, firewall/hotspot helpers |
| **Student** | Browser only | Joins with 6-digit code (+ passphrase if Internet), uploads/downloads, clipboard |

---

## 3. Repository map (where are the files?)

```text
d:\ShareDrop\
├── pom.xml                          # Maven build (Java 17, shade fat JAR)
├── application.properties           # Optional local overrides (hotspot SSID/password, etc.)
├── launch-classdrop.bat             # Windows launcher (build if needed + run)
├── README.md
├── docs\                            # Plans, guides, THIS viva doc
├── scripts\
│   ├── allow-firewall-8080.bat      # Admin: allow TCP 8080 (all profiles)
│   ├── enable-mobile-hotspot.ps1    # Try start Windows Mobile Hotspot
│   └── open-mobile-hotspot-settings.bat
├── data\                            # Runtime uploads (created when running)
├── src\main\java\com\classdrop\
│   ├── App.java                     # Entry point
│   ├── model\                       # RoomSession, Device, SharedItem, NetworkMode…
│   ├── service\                     # Business logic (rooms, files, tunnel, network…)
│   ├── server\                      # HTTP handlers (join, upload, download…)
│   ├── ui\                          # Swing host UI (ClassDropFrame, theme…)
│   ├── db\                          # Optional JDBC repositories
│   ├── util\                        # Config, QR URLs, sanitizer, JSON…
│   └── exception\                   # Domain errors
├── src\main\resources\
│   ├── application.properties       # Defaults (port 8080, max size, internet share…)
│   └── web\                         # Student UI: index/connect/about/privacy + app.css/js
└── src\test\java\…                  # JUnit 5 (~99 tests)
```

### Package cheat sheet (say this in viva)

| Package | Responsibility |
|---------|----------------|
| `com.classdrop` | `App` boots everything |
| `model` | Domain objects: session, device, shared files, transfer records |
| `service` | Core logic: create room, join, store files, clipboard, hotspot detect, tunnel |
| `server` | Thin HTTP layer over services (`JoinHandler`, `UploadHandler`…) |
| `ui` | Teacher Swing dashboard |
| `db` | Optional persistence; app works **in-memory** if MySQL is down |
| `util` | Config, room codes, share URLs, filename sanitizer, Wi‑Fi QR payload |
| `resources/web` | Student SPA-like pages (no React — plain HTML/JS) |

---

## 4. How to build and run

### Requirements
- **JDK 17+**
- **Maven** (project may use portable `.tools\apache-maven-…` if PATH has no `mvn`)

### Build

```bat
mvn clean test
mvn package
```

- Tests: Surefire / JUnit 5  
- Package: **maven-shade-plugin** → fat JAR  
  - Output: `target\classdrop-1.0.0.jar` (and shaded twin)  
  - **Main-Class:** `com.classdrop.App`

### Run (teacher laptop)

```bat
launch-classdrop.bat
```

or

```bat
java -jar target\classdrop-1.0.0.jar
```

Headless (server only, no Swing):

```bat
java -jar target\classdrop-1.0.0.jar --headless
```

### What starts on launch (`App.main`)
1. Install FlatLaf theme (if GUI).  
2. Detect preferred IP / network mode (`NetworkInfoService`).  
3. Optional MySQL via `ConnectionFactory` — else **in-memory fallback**.  
4. Create `RoomService` → **new session** (6-digit code).  
5. Wire `FileService`, `ClipboardService`, `QrService`, `TunnelService`, `CleanupTask`.  
6. `ClassDropServer.start(port)` binds **`0.0.0.0:8080`**.  
7. Open `ClassDropFrame` (unless `--headless`).  
8. Shutdown hook: stop tunnel, optional snapshot, end session, stop server.

---

## 5. Network modes (how students get connected)

Configured in host UI **Mode** combo → `RoomService.createSession(mode, hostIp, passphrase?)`.

| Mode | Host IP idea | Student path | Internet needed? |
|------|--------------|--------------|------------------|
| **HOTSPOT** | Prefer `192.168.137.1` when Mobile Hotspot is ON | Join teacher hotspot → open Room URL/QR | **No** (best classroom path) |
| **LAN** | Laptop’s Wi‑Fi IP (e.g. `10.x` / `192.168.x`) | Same Wi‑Fi as teacher | No, but campus isolation often breaks it |
| **INTERNET (RELAY)** | Public HTTPS via `TunnelService` / cloudflared | Mobile data OK with **passphrase** | **Yes** on host |

### Offline classroom sequence (viva demo)

1. Host: Mode **HOTSPOT**, Start Hotspot → wait **OFFLINE READY**.  
2. Host: **Fix Firewall** as Admin (TCP **8080**, `profile=any`).  
3. Students: scan **Wi‑Fi QR** (SSID/password) → **mobile data OFF**.  
4. Students: scan **Room QR** *or* open `http://192.168.137.1:8080/r/<code>` *or* tap **Sign in to network**.  
5. Enter name → **Join** → upload/download.

**Important viva line:**  
*Wi‑Fi QR only joins Wi‑Fi. Room QR opens the website. Two different jobs.*

### Key connection classes

| Class | What it does |
|-------|----------------|
| `NetworkInfoService` | Lists IPv4s; detects hotspot (`192.168.137.1`); prefers host IP per mode |
| `ShareUrlBuilder` | Builds `http://host:port/r/CODE` or public tunnel URL |
| `WifiQrPayload` | Builds `WIFI:T:WPA;S:…;P:…;;` for Wi‑Fi QR |
| `QrService` | Generates QR bitmaps (Nayuki, offline) |
| `MdnsService` | Advertises `classdrop.local` on LAN/hotspot |
| `CaptivePortalHandler` | Phone connectivity probes → redirect/bounce into ClassDrop |
| `TunnelService` | Optional cloudflared public URL for INTERNET mode |
| `JoinHandler` + `RoomService.join` | Validates room code (+ passphrase) → issues device **token** |

### Join API (student → host)

`POST /join` with JSON `{ "roomCode", "deviceName", "passphrase?" }`  
→ `RoomService.join(...)`  
→ response `{ token, deviceId, deviceName, … }`  
Token is sent on later `/upload`, `/files`, `/download`, etc. (`HandlerSupport` accepts device token **or** host token).

---

## 6. File sharing logic (how files move)

### 6.1 Host shares a file (laptop → class)

1. Teacher drops file / **Browse Files** in Swing.  
2. `ClassDropFrame.shareFiles` → `FileService.send` / store into session.  
3. File saved under `data/<sessionId>/`.  
4. `TransferRecord` direction often treated as host share; UI updates via `SessionListener`.  
5. Students poll `/files` (or SSE `/events`) and **Download** via `/download/{id}?token=…`.

### 6.2 Student uploads (phone → laptop)

1. Browser `app.js` → `POST /upload` with token + multipart/stream.  
2. `UploadHandler` → `FileService.storeUpload` or `ingestTempFile`.  
3. **Sanitize** name (`FilenameSanitizer`: path traversal + blocked extensions).  
4. Stream to disk in chunks; enforce **max size** (default 100 MB).  
5. Create `SharedItem` (`ImageFile` / `DocumentFile` / …), `session.addItem`.  
6. Persist optional `TransferRepository.insert`.  
7. Notify listeners → Swing **Live Transfers** shows **UPLOAD**.  
8. Teacher: **Open Selected** / **Save As** / double-click → `Desktop.open` on `SharedItem.getStoredPath()` (files already local — no re-download needed).

### 6.3 Why “two-way” felt broken before

Uploads **always** landed on disk. The gap was host UI (no Open/Save). That is wired now: Open Selected, Save As, double-click.

### Key file APIs

| Endpoint | Handler | Service |
|----------|---------|---------|
| `POST /upload` | `UploadHandler` | `FileService.storeUpload` / ingest |
| `GET /files` | `FilesHandler` | list session items |
| `GET /download/{id}` | `DownloadHandler` | stream file + auth |
| `GET /download-all.zip` | `ZipDownloadHandler` | zip pack |
| `POST/DELETE remove` | `RemoveFileHandler` | `FileService.removeFile` |
| `GET /preview` | `PreviewHandler` | image preview |

---

## 7. Other features worth mentioning

| Feature | Where | One-liner |
|---------|-------|-----------|
| Classroom clipboard | `ClipboardService` + `/clipboard` | Post short text/code snippets to the room |
| Live devices | `DeviceTableModel` + kick | See who joined; host can kick |
| History / search | `SearchPanel` + transfer repo | Audit metadata when DB available |
| Snapshots | `SnapshotService` | Save/restore session state |
| USB drop folder | `DropFolderWatcher` | Copy files into `data/drop-inbox` to share |
| Poster export | `PosterExportService` | PNG for projector |
| Cleanup | `CleanupTask` | Expire session / staged files on timeout |
| Student UI theme | `web/app.css` | Ink Navy / Pearl / Coral |

---

## 8. Configuration

**Classpath default:** `src/main/resources/application.properties`  
**Working-directory override:** `application.properties` next to where you run the JAR (loaded first by `Config`).

Important keys:

| Key | Meaning |
|-----|---------|
| `server.port` | Default `8080` |
| `max.file.size.bytes` | Default 100 MB |
| `internet.share.enabled` | Show INTERNET mode |
| `tunnel.command` | Default `cloudflared` |
| `room.passphrase` | Optional default passphrase |
| `hotspot.ssid` / `hotspot.password` | Prefill Wi‑Fi QR (must match Windows Mobile Hotspot) |
| `db.url` / `db.user` / `db.password` | Optional MySQL |

---

## 9. HTTP surface (quick map)

| Path | Purpose |
|------|---------|
| `/`, `/r/{code}` | Student join UI |
| `/connect`, `/about`, `/privacy` | Help / info pages |
| `/static/*` | CSS/JS |
| `/join` | Join room |
| `/upload`, `/files`, `/download/*` | File exchange |
| `/clipboard` | Snippets |
| `/session-info`, `/network-status` | Diagnostics for UI |
| `/events` | SSE live updates |
| `/generate_204`, `/hotspot-detect.html`, … | Captive portal bounce into ClassDrop |
| `/health` | Health JSON |

Server: JDK `com.sun.net.httpserver.HttpServer` in `ClassDropServer` — **no Tomcat/Spring**.

---

## 10. Data on disk

```text
data/
  <session-uuid>/
    <file-id>.pdf
    …
  drop-inbox/          # optional USB watcher
  classdrop-poster-….png
```

Session end / cleanup can invalidate tokens and remove staged files (policy in `CleanupTask` / end session).

---

## 11. Testing

```bat
mvn test
```

Coverage includes: server integration, join/passphrase, network status / captive redirect, file sanitizer, share URL builder, hotspot helpers, snapshots, etc.

---

## 12. Deployment stance (viva-safe answer)

| Mode | Deploy? |
|------|---------|
| **Classroom Hotspot/LAN** | **Local only** — JAR on teacher laptop. No cloud deploy required. |
| **Internet Share** | Optional tunnel (`cloudflared`); host must stay online. Not the primary offline USP. |

Do **not** claim ClassDrop is a multi-tenant SaaS. It is a **host-laptop classroom hub**.

---

## 13. Likely viva Q&A

**Q: Why not only campus Wi‑Fi?**  
A: Client isolation blocks phone↔laptop. Hotspot creates a private AP where the PC is the gateway (`192.168.137.1`).

**Q: Why HTTP not HTTPS locally?**  
A: Offline hotspot has no public cert CA story; HTTP on a private AP is the practical classroom path. Internet Share uses HTTPS at the tunnel edge.

**Q: Where do files go?**  
A: Host disk under `data/<sessionId>/`, not a cloud bucket.

**Q: How do you stop random Internet joiners?**  
A: INTERNET mode requires a **passphrase**; LAN/Hotspot relies on being on the teacher network + room code.

**Q: What if MySQL is down?**  
A: `ConnectionFactory` falls back to in-memory; sharing still works.

**Q: Wi‑Fi connected but site blank?**  
A: (1) Firewall TCP 8080, (2) mobile data off, (3) open Room URL / Room QR — Wi‑Fi QR alone is not enough.

**Q: Main class / build artifact?**  
A: `com.classdrop.App` → shaded `target/classdrop-1.0.0.jar`.

---

## 14. One-minute oral summary (memorize)

> ClassDrop turns the teacher’s laptop into a temporary HTTP classroom server. Students join from the browser using a six-digit room code over the teacher’s Mobile Hotspot—no internet and no app install. Files are streamed to the host disk and listed for everyone in the room. Optional Internet Share uses a tunnel and passphrase for remote phones. The system is a Maven Java 17 fat JAR with a Swing host UI and a static web student client.

---

## 15. Related docs (optional deeper reading)

| File | Topic |
|------|--------|
| `docs/OFFLINE_CHEAT_SHEET.md` | Quick offline steps |
| `docs/FULL_OFFLINE_CONNECTION_PLAN.md` | Offline deep dive |
| `docs/INTERNET_SHARE_GUIDE.md` | Tunnel / passphrase |
| `docs/VIVA_AIRPLANE_MODE_DEMO.md` | Demo script |
| `docs/VIVA_DAY_CHECKLIST.md` | Day-of checklist |
| `docs/PROJECT_REPORT.md` | Longer report style |

---

## 16. Concept deep-dive (libraries + functions — explain properly)

### 16.1 Libraries / technologies we use (and why)

| Library / tech | Maven / source | Role in ClassDrop |
|----------------|----------------|-------------------|
| **JDK `com.sun.net.httpserver.HttpServer`** | Built into JDK | Embedded HTTP server on `0.0.0.0:8080` — no Tomcat/Spring |
| **Java Swing + AWT** | JDK | Teacher host UI (`ClassDropFrame`) |
| **FlatLaf** | `com.formdev:flatlaf` | Modern dark Look & Feel for Swing |
| **Nayuki qrcodegen** | `io.nayuki:qrcodegen` | Offline QR generation (Room URL + Wi‑Fi payload) — no Google Charts |
| **JmDNS** | `org.jmdns:jmdns` | mDNS so phones may resolve `http://classdrop.local:8080` on the same link |
| **MySQL Connector/J** | `com.mysql:mysql-connector-j` | Optional audit DB; if unavailable → in-memory fallback |
| **cloudflared** (external CLI) | Not a JAR — OS process | Optional Internet Share tunnel (`TunnelService`) |
| **Browser `fetch` + FormData** | Student `app.js` | Join/upload/download from phone with no native app |
| **Custom `MultipartParser`** | Our code (`util`) | Parse `multipart/form-data` uploads on the embedded server |

**Viva line:** *We are not a cloud product. The “backend” is a Java process on the teacher laptop that speaks plain HTTP.*

---

### 16.2 How campus Wi‑Fi fails — and how Hotspot “bypasses” it

**Concept (client isolation):**  
On many college APs, phones and laptops are on the same SSID but the AP **blocks device-to-device traffic**. So `http://<teacher-LAN-IP>:8080` never reaches the laptop even though both have “Wi‑Fi.”

```text
Campus Wi‑Fi (often fails)
  Phone ──► AP ──✗──► Teacher laptop   (isolation)

Teacher Mobile Hotspot (works offline)
  Phone ──► Teacher hotspot AP ──► 192.168.137.1:8080 (ClassDrop)
```

**What we do instead (HOTSPOT mode):**

1. Windows Mobile Hotspot turns the laptop into a small AP.  
2. Windows assigns the host **`192.168.137.1`** on the hotspot adapter (`NetworkInfoService.WINDOWS_HOTSPOT_IP`).  
3. Students join that SSID (e.g. `ClassDrop-Hub`).  
4. Browser opens `http://192.168.137.1:8080/r/<code>`.  
5. Traffic never needs the public internet or campus AP isolation path.

**LAN mode** uses the laptop’s normal Wi‑Fi IP (`NetworkInfoService.getPreferredIP()` / `resolveHostIp(LAN)`). It works only when the network **allows** client-to-client traffic (home Wi‑Fi sometimes yes; campus often no).

**Functions to name:**

| Function / check | Class | Meaning |
|------------------|-------|---------|
| `isHotspotAvailable()` | `NetworkInfoService` | Is `192.168.137.1` present? → OFFLINE READY |
| `resolveHostIp(NetworkMode)` | `NetworkInfoService` | Pick IP for HOTSPOT vs LAN |
| `detectMode(hostIp)` | `NetworkInfoService` | Startup guess HOTSPOT/LAN |
| `ShareUrlBuilder.localRoomUrl(ip, port, code)` | `ShareUrlBuilder` | Build student link |
| `WifiQrPayload.wpa(ssid, pass)` | `WifiQrPayload` | Wi‑Fi QR string (join network only) |
| `QrService.generateQr(text, size)` | `QrService` | Bitmap for Swing / poster |

**Firewall concept:** Even on hotspot, Windows may block inbound TCP 8080 (Public profile). Script `allow-firewall-8080.bat` runs `netsh advfirewall … localport=8080 profile=any`. Without it, Wi‑Fi connects but the **site times out**.

---

### 16.3 How a student “gets connected” (join pipeline)

```text
Phone browser
  → GET /r/644527          (StaticHandler / RoomLinkHandler serves index.html)
  → app.js fills room code
  → POST /join  { roomCode, deviceName, passphrase? }
       → JoinHandler.handle()
       → RoomService.join(code, name, clientIp, passphrase)
       → returns { token, deviceId, deviceName }
  → later calls send header/query token
       → HandlerSupport.requireToken(...)
```

| Step | Code | What professor wants to hear |
|------|------|------------------------------|
| Serve UI | `StaticHandler`, `RoomLinkHandler` | HTML/JS from JAR resources, no CDN required for core UI |
| Authenticate to room | `JoinHandler` → `RoomService.join` | Validates 6-digit code; Internet mode also checks passphrase |
| Session identity | `Device` + token | Token authorizes upload/download (not a full OAuth stack) |
| Live updates | `EventsHandler` (SSE) + polling `/files` | Students see new files without installing an app |

---

### 16.4 How file sharing works (exact path)

**Upload (student → teacher disk)**

```text
app.js  FormData / fetch  →  POST /upload  (multipart/form-data)
  → UploadHandler.handle()
       requireToken()
       MultipartParser.parse(...)          // extract file parts
       FileService.ingestTempFile(...)  or  storeUpload(...)
            FilenameSanitizer.rejectIfPathTraversal / blocked ext
            stream bytes to data/<sessionId>/<id>.ext
            session.addItem(SharedItem)
            TransferRepository.insert (optional)
            notifyTransferCompleted → Swing Live Transfers
```

**Important functions:**

| Function | Class | Job |
|----------|-------|-----|
| `UploadHandler.handle` | `server` | HTTP entry for uploads |
| `MultipartParser.extractBoundary` / parse | `util` | Read multipart body without Spring |
| `FileService.storeUpload` | `service` | Chunked write + size cap + `SharedItem` |
| `FileService.ingestTempFile` | `service` | Move parsed temp part into session store |
| `FilenameSanitizer.sanitize` | `util` | Safe names; block dangerous extensions |
| `session.addItem` | `RoomSession` | Register file in live room |
| `DownloadHandler.handle` | `server` | `GET /download/{id}` stream to browser |
| `FileService.openDownloadStream` / `get` | `service` | Locate path on disk |
| `ClassDropFrame.openSelectedFile` | `ui` | Teacher opens local path via `Desktop.open` |

**Download (anyone in room with token)**  
`GET /download/{fileId}?token=…` → auth → open `Path` under `data/` → stream response.

**Host share outward**  
Swing Browse/Drop → `FileService.send(Path)` → same session item list → students download.

**Buffering:** uploads use a byte buffer (`Constants.CHUNK_BUFFER_SIZE`) so large files are not held entirely in RAM.

---

### 16.5 Two QR codes — two different protocols

| QR | Payload builder | What phone does |
|----|-----------------|-----------------|
| **Wi‑Fi QR** | `WifiQrPayload` → `WIFI:T:WPA;S:ClassDrop-Hub;P:…;;` | Joins Wi‑Fi only |
| **Room QR** | `ShareUrlBuilder` URL → `QrService.generateQr` | Opens HTTP page in browser |

There is **no single standard QR** that both joins Wi‑Fi and opens a URL on every phone OS. ClassDrop uses a **two-step** design (or captive-portal bounce after Wi‑Fi).

**Captive portal idea:** phones probe URLs like `/generate_204`. `CaptivePortalHandler` redirects/bounces them to `http://192.168.137.1:8080/r/CODE` so “Sign in to network” can open ClassDrop.

---

### 16.6 Internet Share (optional bypass of local network)

When students are on **mobile data** and not on hotspot:

1. Mode **INTERNET** → `TunnelService` starts `cloudflared` (or uses `public.base.url`).  
2. Public `https://….trycloudflare.com` is shown.  
3. `RoomService` requires **passphrase**.  
4. `JoinHandler` rejects wrong passphrase (`InvalidPassphraseException`).

This is **not** the offline USP; it is the remote fallback.

---

### 16.7 Short “concept” sentences for viva

1. **Server model:** Teacher laptop runs an embedded JDK HTTP server; students are HTTP clients.  
2. **Isolation bypass:** Hotspot places phones on a private AP where the laptop is `192.168.137.1`, avoiding campus client isolation.  
3. **File path:** Multipart upload → sanitize → stream to `data/` → list/download by token.  
4. **Security boundaries:** Room code + same local network (offline); + passphrase for public tunnel.  
5. **Libraries:** qrcodegen (QR), FlatLaf (UI), JmDNS (local name), MySQL optional, cloudflared optional — core loop is plain Java I/O + HTTP.

---

*Generated for viva preparation — keep ClassDrop window open during demos; Hotspot + Firewall + Room QR are the three host checklist items.*

