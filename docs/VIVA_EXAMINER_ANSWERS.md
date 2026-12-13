# ClassDrop — Examiner Q&A Notes

Use this sheet in the oral examination. Speak in your own words; the points below are the facts to cover.

---

## 1. Why did you choose this project?

I wanted a project that is **useful in a real classroom** and also forces me to practise **core Java** end to end—not only UI screens.

Concretely, I wanted to learn:

1. **How file sharing works over HTTP** — multipart upload, streaming download, size limits, safe filenames.  
2. **How offline / local connectivity works** — why campus Wi‑Fi often fails (client isolation), and how a **teacher hotspot** (`192.168.137.1`) creates a small network where phones can reach the laptop.  
3. **How to host a server from Java** — using the JDK `HttpServer`, binding `0.0.0.0:8080`, routing handlers, and serving a browser client with **no student app install**.  
4. **How syllabus Java concepts appear in a full application** — OOP, threads, collections, exceptions, JDBC, Swing, file I/O, serialisation.

ClassDrop combines those goals: the teacher laptop is the hub; students join with a room code in the browser; files stay on the host for the normal Hotspot/LAN path.

---

## 2. One-minute project pitch

> ClassDrop turns the teacher’s laptop into a temporary classroom server. Students connect over Hotspot or LAN, open a link or QR, enter a six-digit room code, and share files or short clipboard text. There is no mandatory cloud upload for the offline path. The host uses a Swing dashboard; students use a normal mobile browser.

---

## 3. Problem and solution (short)

| Problem | Solution in ClassDrop |
|---------|------------------------|
| Campus Wi‑Fi isolates clients | Prefer **Windows Mobile Hotspot**; phones talk to `192.168.137.1:8080` |
| Cloud tools need data / accounts | Default store is **local disk** under `data/<sessionId>/` |
| App installation friction | **Browser-only** student UI |
| Teacher must control the room | Swing UI: devices, transfers, Open/Save, end session |

---

## 4. How do you “bypass” needing the internet?

We do **not** hack the campus firewall. We **change the network path**:

1. Teacher enables **Mobile Hotspot**.  
2. ClassDrop runs in **HOTSPOT** mode and listens on all interfaces (`0.0.0.0:8080`).  
3. Students join that hotspot and ideally turn **mobile data off** so the phone does not prefer cellular routing.  
4. Students open `http://192.168.137.1:8080` (or the Room QR).  

Traffic stays on the private hotspot network. No public internet is required for that path.

**LAN mode** works only if phones can already route to the laptop IP. On many campus SSIDs that fails because of client isolation—that is why Hotspot is recommended for demos.

**Internet Share (RELAY)** is the opposite case: when phones *cannot* join hotspot, the host runs an optional **cloudflared** tunnel and students use a public HTTPS URL **with a passphrase**. That path *does* need internet on the host (and usually on the phone).

---

## 5. How do you host / start the server?

1. `App.main` wires services and creates a `RoomSession`.  
2. `ClassDropServer.start(port)` creates a JDK `HttpServer`, binds **`0.0.0.0`**, registers contexts (`/join`, `/upload`, `/files`, `/download`, …).  
3. A fixed thread pool handles concurrent requests.  
4. Static files under `resources/web` are served to browsers.  
5. Swing UI opens for the teacher (unless `--headless`).

Students never install the JAR; only the teacher runs it (for example `launch-classdrop.bat` or `java -jar target/classdrop-1.0.0.jar`).

---

## 6. How does joining a room work?

1. Browser loads join page; may call `/session-info` (mode, passphrase needed?).  
2. Student submits room code + name → `POST /join`.  
3. `JoinHandler` → `RoomService.join` validates code (and passphrase if RELAY).  
4. Response includes a **device token**.  
5. Later upload/download calls send that token; handlers accept device token or host token.

In **HOTSPOT** mode the UI may ask students to confirm hotspot + mobile data off. In **LAN** mode that checkbox is not required.

---

## 7. How does file sharing work?

**Student → host**

- `POST /upload` with token  
- Stream parsed by `MultipartParser` / `FileService`  
- Written in chunks to `data/<sessionId>/`  
- `SharedItem` added to session; Swing table updates  

**Host → students**

- Teacher browses/drops a file in Swing → `FileService.send`  
- Same room listing; students download via `/download/{id}`  

**Host opens student file**

- File is already on disk → **Open Selected** / **Save As** uses the local path (no re-download).

Large files are not loaded entirely with `readAllBytes()`; streaming avoids `OutOfMemoryError` for classroom-sized PDFs.

---

## 8. Java concepts covered (map to code)

| Concept | Where it appears |
|---------|------------------|
| **Inheritance / polymorphism** | `SharedItem` ← `ImageFile`, `DocumentFile`, `CodeSnippet`; `getKind()` |
| **Interfaces** | `Transferable`, `SessionListener` |
| **Multithreading** | `HttpServer` thread pool; `CleanupTask` scheduled executor; Swing `invokeLater` |
| **Synchronization / concurrent collections** | Session device/item structures; concurrent maps/lists where shared across threads |
| **Custom exceptions** | `ClassDropException` hierarchy (`InvalidRoomCodeException`, `FileTooLargeException`, …) |
| **Method overloading** | e.g. `SharedItem` / `FileService` constructors and send variants |
| **Collections & generics** | Lists/maps of devices, items, transfer records |
| **File I/O & NIO** | Chunked streams, `Path`, disk store under `data/` |
| **Serialization** | `SessionSnapshot` / snapshot restore |
| **JDBC** | `ConnectionFactory`, repositories, `PreparedStatement` |
| **Swing GUI** | `ClassDropFrame`, table models, tabs, dialogs |
| **Enums** | `NetworkMode` (`LAN`, `HOTSPOT`, `RELAY`) |

**Line for examiner:** *I did not add these as toy examples; they sit on the real join/upload/session path.*

---

## 9. External libraries and tools (and why)

| Dependency / tool | Why used |
|-------------------|----------|
| **Nayuki qrcodegen** | Pure-Java QR; works offline for Room / Wi‑Fi QR |
| **FlatLaf** | Modern Swing look-and-feel without writing a custom L&F |
| **JmDNS** | Optional `classdrop.local` name on the local network |
| **MySQL Connector/J** | Optional durable metadata |
| **H2 (test only)** | JDBC tests without a live MySQL server |
| **JUnit 5** | Automated tests |
| **cloudflared (optional binary)** | Internet Share public URL — not required for Hotspot demos |
| **JDK HttpServer** | No Tomcat/Jetty required for the embedded classroom server |

Maven **shade** plugin packs a runnable fat JAR (`com.classdrop.App`).

---

## 10. Likely examiner questions (ready answers)

**Q. Why not WhatsApp / Google Drive?**  
A. They need accounts or data, put files on third-party servers, and do not give the teacher a controlled local room with devices and transfer logs on the laptop.

**Q. Why not WebRTC like ToffeeShare?**  
A. WebRTC often needs STUN/TURN and struggles on strict campus NATs. This project intentionally demonstrates a **client–server** Java hub with sockets/HTTP streaming—aligned with syllabus evaluation.

**Q. What if MySQL is down during the demo?**  
A. `ConnectionFactory.isAvailable()` fails soft; repositories fall back to **in-memory**; classroom sharing continues.

**Q. How do you prevent path traversal uploads?**  
A. `FilenameSanitizer` strips path components; dangerous extensions can be blocked; files land only under the session directory.

**Q. What is the difference between Wi‑Fi QR and Room QR?**  
A. Wi‑Fi QR joins the hotspot SSID/password. Room QR opens the ClassDrop HTTP URL. Both may be needed offline.

**Q. Why bind `0.0.0.0` instead of `127.0.0.1`?**  
A. `127.0.0.1` is only the laptop itself. Phones on hotspot must reach the host’s LAN/hotspot address; the server must listen on all interfaces.

**Q. Why turn mobile data off?**  
A. Some phones keep using cellular for DNS/HTTP even when Wi‑Fi shows connected with “No Internet,” so requests never hit `192.168.137.1`.

**Q. Is the join checkbox always required?**  
A. No. It is for **HOTSPOT** reminders. **LAN** / Internet Share do not force that confirmation.

**Q. Maximum file size?**  
A. Configurable; default **100 MB**, enforced while streaming.

**Q. How do you clean up?**  
A. `CleanupTask` runs periodically; ending the session and JVM shutdown hook tear down tunnel/session/server as configured.

---

## 11. Live demo flow (2–3 minutes)

1. Show Mode **HOTSPOT** or **LAN** and the room code / QR on the host.  
2. On phone: open join URL → enter name → Join.  
3. Upload a small PDF or image from the phone.  
4. On host: show **Live Transfers** → **Open Selected**.  
5. Optionally share a file from the host and download it on the phone.  
6. Mention Hotspot + firewall only if demonstrating the offline story.

---

## 12. Personal clarity checklist

Before the viva, be able to open and narrate:

- `App.java` — wiring and server start  
- `ClassDropServer.java` — contexts and port  
- `RoomService.java` — create/join  
- `FileService.java` + `MultipartParser.java` — streaming store  
- `NetworkInfoService.java` — Hotspot IP detection  
- `SharedItem.java` — inheritance  
- `ConnectionFactory.java` — DB fallback  
- `web/app.js` — join and upload from the browser  

If asked “show me in code,” navigate to these first.

---

## 13. Java used for RAM, disk, and connectivity (say this clearly)

### RAM — live room only (not full file bytes)

| What | Java used | Class |
|------|-----------|--------|
| List of joined phones | `CopyOnWriteArrayList<Device>` | `RoomSession` |
| List of files in room (metadata + path) | `CopyOnWriteArrayList<SharedItem>` | `RoomSession` |
| Safe updates from many HTTP threads | `synchronized` methods (`addDevice`, `addItem`, …) | `RoomSession` |
| Active-user counter | `static synchronized` + `volatile` | `RoomSession` |
| Current session pointer | field inside `RoomService` (in-heap object graph) | `RoomService` |

**Viva line:** *RAM holds Java objects for the active room. When a student joins, we `addDevice`. When a file is uploaded, we `addItem` with a `Path` pointing to disk — we do not keep the whole PDF in a `byte[]` in RAM.*

### Disk — real file storage

| What | Java used | Class |
|------|-----------|--------|
| Base folder | `Paths.get("data")` | `FileService` |
| Create / write file | `Files.newOutputStream(path)` | `FileService` |
| Stream copy | `byte[] buf` + `InputStream.read` / `OutputStream.write` in a loop | `FileService` |
| Size check | `Files.size(...)` | `FileService` |
| Multipart parse | custom `MultipartParser` (sliding buffer) | util |

**Viva line:** *We use Java NIO `Files` and a fixed chunk buffer (`Constants.CHUNK_BUFFER_SIZE`, typically 64 KB) so large files stream to `data/<sessionId>/` without `readAllBytes()`.*

### Connectivity — how phones talk to the laptop

| Step | Java / OS piece |
|------|-----------------|
| Offline network | Windows **Mobile Hotspot** (OS) → phone on same Wi‑Fi as `192.168.137.1` |
| Detect host IP / hotspot | `NetworkInfoService` (enumerates network interfaces / IPv4) |
| Open TCP port | `HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0)` |
| Many students at once | `Executors.newFixedThreadPool(...)` + `server.setExecutor(...)` |
| Start listening | `server.start()` |
| Routes | `server.createContext("/join", ...)`, `/upload`, `/files`, `/download`, … |
| Request/response | `HttpExchange` (read body, write headers/bytes) |
| Optional DB | `DriverManager.getConnection(...)` + `PreparedStatement` |

**Viva line:** *Connectivity is normal HTTP over the hotspot LAN. Java’s built-in `com.sun.net.httpserver.HttpServer` binds all interfaces (`0.0.0.0:8080`). The browser calls `/join`, then `/upload` or `/download`. No special “RAM protocol” — HTTP handlers read/write the in-memory `RoomSession` and stream files from disk.*

### End-to-end in one breath

1. Hotspot gives Layer‑2/3 reachability to the laptop.  
2. `HttpServer` accepts the TCP connection.  
3. Handler updates **RAM** (`RoomSession` lists).  
4. `FileService` writes/reads **disk** with chunked I/O.  
5. Optional MySQL stores **metadata** via JDBC — not required for the share to work.
