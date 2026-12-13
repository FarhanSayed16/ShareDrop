# ClassDrop  
## Project Detail Report

| Field | Detail |
|-------|--------|
| **Project title** | ClassDrop — Offline Classroom File & Clipboard Sharing Hub |
| **Student** | Farhan Sayed |
| **Programme** | Master of Computer Applications (MCA) |
| **Institute** | K. J. Somaiya Institute of Management (KJSIM) |
| **Academic year** | 2026–2027 |
| **Primary technology** | Java 17, Swing, JDK `HttpServer`, JDBC (MySQL optional), HTML/CSS/JavaScript |
| **Version** | 1.0.0 |

---

## 1. Abstract

ClassDrop is a classroom-oriented file and short-text sharing system in which the **teacher’s laptop acts as a temporary local server**. Students join from mobile browsers using a six-digit room code (and optionally a QR code). The default operating path does **not** require public cloud storage: files are written to disk on the host under a session folder. The system supports three connectivity modes—**Windows Mobile Hotspot**, **LAN**, and optional **Internet Share** (public tunnel with passphrase)—so the same application can be demonstrated offline in a closed room or, when needed, reached from mobile data.

The host interface is a Java Swing desktop application. The student interface is a zero-install web client served by the same process. Persistence of session metadata can use MySQL 8; if the database is unavailable, the application continues in an in-memory mode so a classroom demo is not blocked by infrastructure.

---

## 2. Problem statement

In many campus labs and classrooms the following constraints appear together:

1. **Client isolation on campus Wi‑Fi** — student phones and the teacher laptop may share the same SSID but cannot open each other’s private IP addresses.
2. **Dependence on cloud tools** — Google Drive, WhatsApp, or similar services require cellular data or logged-in accounts and place classroom files on third-party servers.
3. **Friction of installation** — asking every student to install a desktop or mobile app is impractical for a short lecture slot.
4. **Need for teacher control** — the presenter should see who joined, which files arrived, open student submissions locally, and end the session cleanly.

ClassDrop addresses these constraints by making the presenter machine the hub, exposing a simple HTTP API and browser UI on port **8080**, and documenting an offline Hotspot workflow that does not depend on campus Wi‑Fi peer connectivity.

---

## 3. Objectives

| # | Objective |
|---|-----------|
| 1 | Build a **local HTTP hub** on the teacher laptop using standard Java APIs. |
| 2 | Provide a **browser-only student client** (no app store install). |
| 3 | Support **reliable offline joining** via Windows Mobile Hotspot (`192.168.137.1`). |
| 4 | Stream uploads and downloads in **fixed-size chunks** so large files do not load fully into RAM. |
| 5 | Demonstrate core **MCA Java syllabus** topics: OOP, multithreading, collections, exceptions, JDBC, Swing, file I/O. |
| 6 | Keep MySQL **optional** with graceful degradation. |
| 7 | Offer optional Internet Share for exceptional cases without making it the default classroom path. |

---

## 4. Scope

### In scope

- Room creation with a six-digit code and QR join link  
- Hotspot / LAN / optional Internet (relay) modes  
- File upload, download, ZIP download-all, image preview  
- Classroom clipboard for short text or code snippets  
- Host Swing console: live transfers, devices, history, logs, Open / Save As  
- Session snapshots, cleanup on timeout/exit  
- Firewall helper script for TCP 8080  
- Captive-portal style redirects to help phones open the site on a “No Internet” hotspot  

### Out of scope (current version)

- End-to-end TLS (HTTPS) on the local hub  
- Native mobile applications  
- Permanent cloud storage as the primary store  
- Full peer-to-peer WebRTC mesh between student devices  

---

## 5. System overview

ClassDrop is a **client–server** application colocated on one host process:

```
Students (Chrome / Safari / Edge)
        │  HTTP :8080
        ▼
┌───────────────────────────────────────┐
│           Teacher laptop              │
│  Swing UI  ←→  Services  ←→  HttpServer│
│                 ↓                     │
│         Disk: data/<sessionId>/       │
│         Optional: MySQL 8             │
└───────────────────────────────────────┘
```

**Host role:** create session, display room code and QR, share files, monitor devices, open/save uploads.  
**Student role:** join with room code and display name, upload/download files, use clipboard.

Printed UML diagrams (architecture and class model) accompany this report as separate PlantUML sources under `docs/diagrams/`.

---

## 6. Technology stack

| Layer | Choice | Role |
|-------|--------|------|
| Language | Java 17 | Application logic, server, Swing UI |
| Build | Apache Maven 3.9+, shade plugin | Fat JAR `classdrop-1.0.0.jar` |
| Desktop UI | Swing + FlatLaf | Host dashboard |
| HTTP server | `com.sun.net.httpserver.HttpServer` | Embedded server on `0.0.0.0:8080` |
| Student UI | HTML5, CSS3, Vanilla JavaScript | Join, upload, download, clipboard |
| QR codes | Nayuki `qrcodegen` 1.8.0 | Offline Room / Wi‑Fi QR generation |
| Local discovery | JmDNS 3.5.9 | Optional `classdrop.local` advertisement |
| Database | MySQL Connector/J 8.4.0 | Optional audit / history |
| Tests | JUnit 5, H2 (test scope) | Automated unit tests |
| Optional relay | `cloudflared` (external binary) | Internet Share public HTTPS URL |

No React/Angular SPA framework is used for the student client; the intent is a small, understandable front end suitable for explanation in an oral examination.

---

## 7. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-01 | Host shall create an active room with a unique six-digit code. |
| FR-02 | Students shall join by code (and passphrase when Internet Share is on). |
| FR-03 | Authenticated devices shall upload files up to the configured size limit (default 100 MB). |
| FR-04 | Devices shall list and download files present in the room. |
| FR-05 | Host shall share files from the desktop UI into the same room. |
| FR-06 | Host shall open or save student uploads from disk. |
| FR-07 | Short clipboard entries may be posted and listed in the room. |
| FR-08 | Host shall see connected devices and transfer activity. |
| FR-09 | Session may be ended with cleanup of staged data according to policy. |
| FR-10 | System shall operate without MySQL when the database is unreachable. |

---

## 8. Non-functional requirements

| ID | Requirement |
|----|-------------|
| NFR-01 | Uploads/downloads stream in ~64 KB chunks (avoid full-file buffering). |
| NFR-02 | Server binds all interfaces (`0.0.0.0`) so Hotspot clients can connect. |
| NFR-03 | Filenames are sanitized against path traversal and blocked extensions. |
| NFR-04 | Join attempts are rate-limited / locked out on repeated bad codes (room service policy). |
| NFR-05 | UI remains usable on phone-sized viewports. |
| NFR-06 | Core classroom path works with **no internet** on student phones (Hotspot + mobile data off). |

---

## 9. Network modes and offline operation

| Mode | Typical host address | Student requirement | Internet on phones |
|------|----------------------|---------------------|--------------------|
| **HOTSPOT** | `192.168.137.1` (Windows Mobile Hotspot gateway) | Join teacher hotspot | Not required (recommended **off**) |
| **LAN** | Laptop Wi‑Fi IP (e.g. `192.168.0.106`) | Same private network as host | Not required; campus isolation may still block access |
| **INTERNET (RELAY)** | Public HTTPS URL from tunnel | Use tunnel URL + passphrase | Required |

### Why Hotspot is the primary offline path

Enterprise campus APs frequently enable **client isolation**. Two devices on “Somaiya Wi‑Fi” may be unable to open `http://<laptop-ip>:8080`. Windows Mobile Hotspot creates a small private network where the laptop is the gateway (`192.168.137.1`). Phones that associate with that hotspot can reach the ClassDrop server without traversing the campus firewall.

### Practical host checklist

1. Enable Mobile Hotspot.  
2. Set ClassDrop Mode to **HOTSPOT**; wait until the banner reports offline-ready.  
3. Run `scripts/allow-firewall-8080.bat` once as Administrator (TCP 8080).  
4. Keep the ClassDrop window open.  
5. Students: connect to hotspot, disable mobile data, open Room QR or `http://192.168.137.1:8080`.

**Note:** A Wi‑Fi QR only joins the wireless network. A Room QR opens the website. They solve different steps.

---

## 10. Architecture and module design

### 10.1 Packages

| Package | Responsibility |
|---------|----------------|
| `com.classdrop` | `App` — process entry, wiring, shutdown |
| `com.classdrop.model` | Domain: session, device, shared items, transfer records, network mode |
| `com.classdrop.service` | Business logic: rooms, files, clipboard, QR, tunnel, network, cleanup, snapshots |
| `com.classdrop.server` | HTTP handlers over the JDK `HttpServer` |
| `com.classdrop.ui` | Swing host frame, tables, theme |
| `com.classdrop.db` | JDBC connection factory and repositories |
| `com.classdrop.util` | Config, IDs, room codes, share URLs, multipart parsing, sanitizer |
| `com.classdrop.exception` | Domain exception hierarchy |

### 10.2 Startup sequence (`App.main`)

1. Install FlatLaf look-and-feel (GUI runs).  
2. Detect preferred IPv4 and network mode via `NetworkInfoService`.  
3. Initialise `ConnectionFactory`; create schema if MySQL is up, else log in-memory mode.  
4. Construct repositories and `RoomService`; create the first `RoomSession`.  
5. Construct `FileService`, `ClipboardService`, `QrService`, `TunnelService`, `CleanupTask`.  
6. Start `ClassDropServer` on the configured port (default 8080).  
7. Open `ClassDropFrame` unless `--headless` is passed.  
8. On JVM shutdown: stop tunnel, optionally snapshot, end session, stop HTTP server.

### 10.3 Representative HTTP endpoints

| Path | Purpose |
|------|---------|
| `POST /join` | Join room; receive device token |
| `POST /upload` | Multipart / streamed upload |
| `GET /files` | List room files |
| `GET /download/{id}` | Stream download |
| `GET /download-all.zip` | ZIP of room files |
| `GET/POST /clipboard` | Classroom clipboard |
| `GET /qr` | Room QR image |
| `GET /session-info` | Public join metadata (mode, passphrase required) |
| `GET /events` | Server-sent events for live updates |
| Captive probe paths | Redirect phones toward ClassDrop on hotspot |

Static student pages are served from `src/main/resources/web/`.

---

## 11. Data design

### 11.1 On-disk files

Uploaded and host-shared files are stored under:

```text
data/<sessionId>/…
```

The HTTP layer streams bytes to and from these paths. The teacher’s **Open Selected** / **Save As** actions operate on the local `Path` already on disk.

### 11.2 Optional MySQL schema (summary)

Tables defined in `schema.sql`:

- **sessions** — room lifecycle, mode, host IP  
- **devices** — joined devices per session  
- **transfers** — file transfer metadata  
- **snippets** — clipboard entries  

All application SQL uses parameterized `PreparedStatement` calls.

### 11.3 Domain model (files)

Abstract class `SharedItem` implements `Transferable` and is extended by concrete kinds such as `ImageFile`, `DocumentFile`, and `CodeSnippet`. This structure demonstrates inheritance and polymorphism used when listing and classifying room content.

---

## 12. File transfer design

1. Client opens an authenticated upload (`token` from `/join`).  
2. `UploadHandler` delegates to `FileService` / `MultipartParser`.  
3. Bytes are written in buffered chunks; size is capped by configuration.  
4. `FilenameSanitizer` removes path segments and rejects unsafe extensions.  
5. A `SharedItem` subtype is registered on the `RoomSession`.  
6. Optional `TransferRepository.insert` records metadata.  
7. `SessionListener` updates the Swing transfer table.  
8. Other clients refresh via `/files` or `/events` and download via `/download/...`.

This design avoids `Files.readAllBytes()` for classroom-sized PDFs and archives.

---

## 13. Security and safety measures

| Measure | Implementation |
|---------|----------------|
| Room isolation | Six-digit code; wrong-code lockout policy in room service |
| Internet Share | Mandatory passphrase when mode is RELAY |
| Auth on APIs | Device token or host token checked in handlers |
| Filename safety | Sanitizer + extension blocklist |
| Size limit | Configurable maximum upload size |
| No cloud default | Local disk store for Hotspot/LAN sessions |

Local HTTP without TLS is accepted for a short-lived classroom LAN/hotspot; Internet Share uses HTTPS at the tunnel edge.

---

## 14. Testing and quality

- Automated tests with **JUnit 5** under `src/test/java`  
- H2 used where JDBC repositories are tested without a live MySQL instance  
- Build command: `mvn clean test` then `mvn package`  
- Deliverable artefact: shaded JAR with main class `com.classdrop.App`

---

## 15. How to run (summary)

**Prerequisites:** JDK 17 or newer; Windows 10/11 for Mobile Hotspot demos; MySQL optional.

```text
launch-classdrop.bat
```

or

```text
mvn clean package
java -jar target/classdrop-1.0.0.jar
```

Headless server only:

```text
java -jar target/classdrop-1.0.0.jar --headless
```

Screenshots of the host UI and student web UI are collected under `project_images/` and summarised in the project `README.md`.

---

## 16. Results achieved

| Area | Outcome |
|------|---------|
| Offline classroom | Hotspot path with room code, QR, and connection help page |
| Two-way sharing | Students upload; host opens/saves; host can also share into the room |
| Resilience | Works without MySQL; cleanup and snapshots available |
| Syllabus alignment | OOP, threads, I/O, JDBC, Swing, collections, custom exceptions demonstrated in real flows |
| Optional reach | Internet Share via tunnel when hotspot join is impossible |

---

## 17. Limitations and future work

| Limitation | Possible extension |
|------------|--------------------|
| Local HTTP is not TLS-terminated | Optional local HTTPS certificate workflow |
| Hotspot depends on Windows adapter behaviour | Deeper OS automation / clearer captive UX |
| Internet Share needs a working `cloudflared` process | Bundled installer or clearer failure diagnostics |
| No native apps | Lightweight PWA packaging |

---

## 18. Conclusion

ClassDrop shows that a practical classroom sharing tool can be built as a **single Java process**: an embedded HTTP server, a Swing operator console, and a browser client. The project emphasises **offline-first connectivity** (Hotspot), **streaming I/O**, and **optional persistence**, matching both real campus constraints and MCA learning outcomes in networking-facing Java applications.

---

## 19. References and external components

1. Oracle JDK documentation — `com.sun.net.httpserver`  
2. Nayuki Project — QR Code generator library (`io.nayuki:qrcodegen`)  
3. FormDev — FlatLaf Swing look and feel  
4. JmDNS — multicast DNS service discovery  
5. Oracle / MySQL — Connector/J  
6. Cloudflare — `cloudflared` quick tunnels (optional Internet Share only)  
7. JUnit 5 — unit testing  

---

## Appendix A — Document set for submission

| Document | Location | Purpose |
|----------|----------|---------|
| This project report | `docs/PROJECT_REPORT.md` | Formal written detail |
| Examiner Q&A notes | `docs/VIVA_EXAMINER_ANSWERS.md` | Oral defence talking points |
| Architecture diagram (PlantUML + PNG) | `docs/diagrams/01-system-architecture.puml` · `ClassDrop_System_Architecture.png` | Printable system view |
| Class diagram (PlantUML + PNG) | `docs/diagrams/02-core-class-model.puml` · `ClassDrop_Core_Class_Model.png` | Printable OOP structure |
| Simple classroom flow (PlantUML + PNG) | `docs/diagrams/04-simple-classroom-flow.puml` · `ClassDrop_Simple_Flow.png` | Easy 9-step offline share flow |
| Where data lives (PlantUML + PNG) | `docs/diagrams/05-simple-where-data-lives.puml` · `ClassDrop_Where_Data_Lives.png` | Phone → server → disk / RAM |
| Detailed sequence (optional) | `docs/diagrams/03-data-flow-and-offline-connect.puml` · `ClassDrop_Data_Flow_Offline.png` | Full connect/store/retrieve sequence |
| User-facing README | `README.md` | Setup and screenshots |
| Connection guides | `docs/FULL_OFFLINE_CONNECTION_PLAN.md`, `docs/OFFLINE_CHEAT_SHEET.md` | Operational detail |

*PlantUML sources are intentionally separate from this report so they can be rendered and printed as standalone figures.*
