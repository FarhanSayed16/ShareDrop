# ClassDrop — Viva Code Walkthrough

**How to use this file:** For each topic, learn the **one-line answer**, then the **file + method** to open if sir says “show me in code.” Keep the IDE ready on these paths.

---

## 0. 60-second map of the project

| Layer | Package / folder | Job |
|-------|------------------|-----|
| Start | `com.classdrop.App` | Wires services, starts server, opens Swing |
| Live room (RAM) | `model.RoomSession` + `service.RoomService` | Who joined, file list, tokens |
| Files (disk) | `service.FileService` + folder `data/` | Save / stream bytes |
| HTTP | `server.ClassDropServer` + `*Handler` | `/join`, `/upload`, `/download`, … |
| Host UI | `ui.ClassDropFrame` | Room code, QR, transfers |
| Student UI | `src/main/resources/web/` | `index.html`, `app.js`, `app.css` |
| DB (optional) | `db.ConnectionFactory` + `*Repository` | Metadata only |
| QR | `service.QrService` + Nayuki lib | Encode URL → PNG |

**Main class:** `com.classdrop.App`  
**JAR:** `java -jar target/classdrop-1.0.0.jar`

---

## 1. “How is the connection established?”

### Say this
> Students do not connect with sockets we write by hand. Windows Hotspot puts the phone on the same private network as the laptop. ClassDrop starts JDK `HttpServer` on `0.0.0.0:8080`. The phone opens `http://192.168.137.1:8080` (or the LAN IP). That is normal HTTP over TCP. Join is `POST /join`; after that the phone sends a token on upload/download.

### Show this code

| Step | File | What to point at |
|------|------|------------------|
| Detect IP / hotspot | `service/NetworkInfoService.java` | `getPreferredIP()`, `isHotspotAvailable()`, `WINDOWS_HOTSPOT_IP = "192.168.137.1"` |
| Create HTTP server | `server/ClassDropServer.java` | `HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0)` |
| Thread pool | same file | `Executors.newFixedThreadPool(...)` → `server.setExecutor(executor)` |
| Register URLs | same file | `server.createContext("/join", ...)`, `/upload`, `/files`, `/download`, … |
| Listen | same file | `server.start()` |
| Boot order | `App.java` | `server.start(port)` then open `ClassDropFrame` |

### Join path (identity)

| Step | File | Method |
|------|------|--------|
| HTTP entry | `server/JoinHandler.java` | `handle(HttpExchange)` |
| Business logic | `service/RoomService.java` | `join(roomCode, displayName, ip, passphrase)` |
| RAM store | `model/RoomSession.java` | `addDevice(Device)` — list is `CopyOnWriteArrayList` |
| Browser call | `resources/web/app.js` | `fetch("/join", { method: "POST", ... })` |

**If asked “where is connectivity code?”** → open **`ClassDropServer.java`** first, then **`JoinHandler.java`**.

---

## 2. “How are files shared / made downloadable?”

### Say this
> Upload streams the file to disk under `data/<sessionId>/` using a 64 KB buffer. We also add a `SharedItem` in RAM so everyone can list it. Download looks up that item, opens the disk path, and streams bytes back in the HTTP response. Teacher Open/Save uses the same local path — files are already on the laptop.

### Upload — show this

| Step | File | Method / detail |
|------|------|-----------------|
| HTTP | `server/UploadHandler.java` | `handle` → calls `FileService` |
| Save stream | `service/FileService.java` | `storeUpload(...)` |
| Chunk loop | same | `byte[] buf` + `in.read(buf)` + `os.write(...)` |
| Buffer size | `util/Constants.java` | `CHUNK_BUFFER_SIZE = 65536` (64 KB) |
| Max size | same | `MAX_FILE_SIZE` (100 MB default) |
| Safe name | `util/FilenameSanitizer.java` | strips `../`, blocks bad extensions |
| Multipart | `util/MultipartParser.java` | parse upload body without loading all into RAM |
| Index in RAM | `model/RoomSession.java` | `addItem(SharedItem)` |
| Browser | `resources/web/app.js` | `FormData` / `fetch("/upload", ...)` |

### List + download — show this

| Step | File | Method / detail |
|------|------|-----------------|
| List | `server/FilesHandler.java` | returns JSON of room items |
| Download | `server/DownloadHandler.java` | `handle` → path `/download/{id}` |
| Open file | `service/FileService.java` | resolve `SharedItem.getStoredPath()` / stream out |
| ZIP all | `server/ZipDownloadHandler.java` | `/download-all.zip` |
| Host share into room | `ui/ClassDropFrame.java` + `FileService.send(...)` | Browse / drop on host |
| Host open student file | `ClassDropFrame` | Open Selected / Save As on local `Path` |

**If asked “where is file sharing code?”** → **`FileService.java`** + **`UploadHandler.java`** + **`DownloadHandler.java`**.

---

## 3. “How is the QR code generated?”

### Say this
> We build a URL string like `http://192.168.137.1:8080/r/610127`. Nayuki `qrcodegen` encodes that text into QR modules offline (no internet API). We draw a `BufferedImage` and return PNG bytes. The host UI and `/qr` endpoint both use `QrService`. There is also a separate Wi‑Fi QR (`WIFI:T:WPA;S:...;P:...;;`) so students can join the hotspot SSID — that is not the same as the Room QR.

### Show this code

| Step | File | Method |
|------|------|--------|
| Encode | `service/QrService.java` | `generateQr(String url, int size)` |
| Library call | same | `QrCode.encodeText(url, QrCode.Ecc.MEDIUM)` |
| Pixels | same | `qr.getModule(x, y)` → `BufferedImage.setRGB` |
| PNG bytes | same | `generateQrPngBytes` → `ImageIO.write(..., "png", ...)` |
| HTTP image | `server/QrHandler.java` | serves PNG for `/qr` |
| Room URL string | `util/ShareUrlBuilder.java` | `localRoomUrl(hostIp, port, roomCode)` |
| Wi‑Fi QR payload | `util/WifiQrPayload.java` | builds `WIFI:...` string |
| Host shows QR | `ui/ClassDropFrame.java` | paints Room QR / Wi‑Fi QR |

**Library:** `io.nayuki:qrcodegen` (in `pom.xml`).

**If asked “where is QR code?”** → open **`QrService.java`** and point at `QrCode.encodeText`.

---

## 4. “Where is the room code created?”

| Topic | File | Method |
|-------|------|--------|
| Generate 6 digits | `util/RoomCodeGenerator.java` | generates code |
| Create session | `service/RoomService.java` | `createSession(mode, hostIp, passphrase?)` |
| Hold code | `model/RoomSession.java` | `getRoomCode()` |
| Show on host | `ui/ClassDropFrame.java` | large room-code label |

---

## 5. Libraries & why (pom.xml)

| Library | Artifact | Why we use it | Where used |
|---------|----------|---------------|------------|
| Nayuki QR | `io.nayuki:qrcodegen` | Offline QR, pure Java | `QrService` |
| FlatLaf | `com.formdev:flatlaf` | Modern Swing look | `UiLookAndFeel` |
| JmDNS | `org.jmdns:jmdns` | Optional `classdrop.local` | `MdnsService` |
| MySQL | `com.mysql:mysql-connector-j` | Optional JDBC | `ConnectionFactory` |
| H2 | `com.h2database:h2` | Tests only | test scope |
| JUnit 5 | `org.junit.jupiter` | Unit tests | `src/test/java` |
| JDK HttpServer | built into JDK | No Tomcat needed | `ClassDropServer` |
| cloudflared | external binary (optional) | Internet Share tunnel | `TunnelService` |

**Say:** *Core classroom path needs JDK + our JAR. MySQL and cloudflared are optional.*

---

## 6. Important Java concepts ↔ exact places

| Concept | Where to show |
|---------|----------------|
| Inheritance / polymorphism | `model/SharedItem.java` → `ImageFile`, `DocumentFile`, `CodeSnippet` |
| Interface | `model/Transferable.java`, `service/SessionListener.java` |
| Multithreading | `HttpServer` + `Executors.newFixedThreadPool` in `ClassDropServer` |
| Synchronization | `RoomSession` `synchronized` + `CopyOnWriteArrayList` |
| Custom exceptions | `exception/ClassDropException.java` and subclasses |
| Collections | device/item lists in `RoomSession` |
| File I/O / NIO | `FileService` — `Files.newOutputStream`, chunk loop |
| Serialization | `model/SessionSnapshot.java` + `SnapshotService` |
| JDBC | `db/ConnectionFactory.java`, `*Repository.java` |
| Swing | `ui/ClassDropFrame.java`, table models |
| Enum | `model/NetworkMode.java` — `LAN`, `HOTSPOT`, `RELAY` |

---

## 7. Quick “sir asks → open this file” cheat sheet

| Question | Open first |
|----------|------------|
| How does the server start? | `App.java` → `ClassDropServer.java` |
| How do students connect / join? | `JoinHandler.java` → `RoomService.join` |
| How is Hotspot IP chosen? | `NetworkInfoService.java` |
| How is upload done? | `UploadHandler.java` → `FileService.storeUpload` |
| How is download done? | `DownloadHandler.java` → `FileService` |
| Where are files on disk? | folder `data/<sessionId>/` + `FileService` |
| How is QR made? | `QrService.java` |
| What URL is inside the QR? | `ShareUrlBuilder.java` |
| Wi‑Fi QR vs Room QR? | `WifiQrPayload.java` vs `QrService` + room URL |
| Is DB mandatory? | `ConnectionFactory.isAvailable()` — no, fallback in-memory |
| Swing host UI? | `ClassDropFrame.java` |
| Student browser logic? | `resources/web/app.js` |
| Captive portal bounce? | `CaptivePortalHandler.java` |
| Internet Share? | `TunnelService.java` + mode `RELAY` |
| Cleanup / timeout? | `CleanupTask.java` |
| How is RAM storage done? | `RoomSession.java` + `RoomService.currentSession` |
| How is MySQL connected? | `ConnectionFactory.java` |
| Where is SQL insert? | `SessionRepository` / `DeviceRepository` / `TransferRepository` |
| Snapshot restore? | `SnapshotService.java` |

---

## 8. RAM storage — what code / logic (important viva topic)

### Say this
> We do **not** keep full uploaded files in RAM. The **active classroom room** is a Java object `RoomSession` living on the heap. It holds lists of devices and file *metadata* (name, size, id, and a `Path` pointing to disk). `RoomService` keeps one `currentSession` reference. When the app ends the session or closes, that object graph goes away — so the web UI looks empty even if old files still exist in a folder on disk.

### Exact Java used for RAM

| What is in RAM | Java construct | File |
|----------------|----------------|------|
| Pointer to live room | `private volatile RoomSession currentSession` | `service/RoomService.java` |
| Joined students | `CopyOnWriteArrayList<Device> devices` | `model/RoomSession.java` |
| Files in room (catalog) | `CopyOnWriteArrayList<SharedItem> items` | `model/RoomSession.java` |
| Thread-safe add/remove | `synchronized void addDevice` / `addItem` / `removeDevice` | `RoomSession` |
| Active user count | `static volatile int` + `static synchronized` increment/decrement | `RoomSession` |
| Device auth token | field on `Device` (String); looked up by token on later requests | `model/Device.java` + `RoomService` |
| File pointer (not bytes) | `SharedItem` holds `Path` / path string → real bytes on disk | `model/SharedItem.java` |

### Logic flow (RAM)

1. `RoomService.createSession(...)` → `currentSession = new RoomSession(...)`  
2. `join(...)` → create `Device` → `currentSession.addDevice(device)` → return token to browser  
3. Upload finishes → `currentSession.addItem(sharedItem)`  
4. `GET /files` → read `currentSession.getItems()` (copy / unmodifiable list)  
5. `endSession()` → `currentSession.end()` → room no longer active for joins/lists  

**Show first:** `RoomSession.java` (the two `CopyOnWriteArrayList` fields) and `RoomService.java` (`currentSession`).

**Why `CopyOnWriteArrayList`?** Many HTTP threads may read the list while one thread adds a device/file; COW list is safe for concurrent readers without locking every read.

---

## 9. Disk storage — file bytes (not the database)

### Say this
> Actual PDFs and images are written under `data/<sessionId>/` using Java NIO. Upload uses a 64 KB buffer loop. Download opens that same path and streams it out.

### Show this

| Topic | File | Logic |
|-------|------|--------|
| Base folder | `FileService` constructor | `Paths.get("data")` |
| Write file | `FileService.storeUpload` | `Files.newOutputStream(targetPath)` + read/write loop |
| Chunk size | `Constants.CHUNK_BUFFER_SIZE` | `65536` (64 KB) |
| Size cap | `Constants.MAX_FILE_SIZE` | 100 MB default |
| Safe names | `FilenameSanitizer` | block `../` and bad extensions |

**Viva trap:** “Is the image in RAM?” → *No. Bytes on disk; RAM has the catalog entry.*

---

## 10. Database (MySQL) — optional metadata

### Say this
> MySQL is **optional**. If MySQL is running, we store **history/metadata** (session, device, transfer rows, clipboard snippets) with JDBC `PreparedStatement`. If MySQL is down, `ConnectionFactory.isAvailable()` is false and repositories return early — classroom sharing still works from RAM + disk.

### How connection is made

| Step | File | Code / logic |
|------|------|----------------|
| Config URL | `application.properties` / `Config` | default `jdbc:mysql://localhost:3306/classdrop` |
| Factory | `db/ConnectionFactory.java` | constructor reads url, user, password |
| Open JDBC | same | `DriverManager.getConnection(url, user, password)` |
| Probe DB | `isAvailable()` | try connect with short login timeout; cache result ~15s |
| Create tables | `initSchema()` | runs statements from classpath `/schema.sql` |
| Boot check | `App.java` | if available → `initSchema()` and log CONNECTED; else log in-memory fallback |

### What tables / repositories

| Table | Repository | Typical methods | When called |
|-------|------------|-----------------|-------------|
| `sessions` | `SessionRepository` | `insert`, `updateEndTime` | create / end session |
| `devices` | `DeviceRepository` | `insert`, `updateLastSeen` | join / activity |
| `transfers` | `TransferRepository` | `insert`, search/list | after upload/share |
| `snippets` | `SnippetRepository` | `insert`, list | clipboard posts |

**Pattern in every repository (say this):**
> First line often checks `if (!connectionFactory.isAvailable()) return false;` then `PreparedStatement` with `?` placeholders — so SQL injection is avoided and offline mode is safe.

### Example logic (session insert)

File: `db/SessionRepository.java` → `insert(RoomSession)`  
- SQL: `INSERT INTO sessions (id, room_code, started_at, ended_at, mode, host_ip) VALUES (?, ?, ?, ?, ?, ?)`  
- `ps.setString` / `setTimestamp` → `ps.executeUpdate()`

Same idea in `DeviceRepository.insert`, `TransferRepository.insert`.

### What MySQL does **not** store

- Full file binary of student uploads (those are in `data/`)  
- The live “who is online right now” list used by the join page (that is RAM `RoomSession`)

**If MySQL is off during demo:** show console line *Database: OFFLINE (In-memory fallback)* and still upload a file — that proves the point.

---

## 11. Extra topics sir may ask

### A. Three layers together (memorise)

```text
HTTP request
    → update / read RAM (RoomSession)
    → read / write DISK (data/<sessionId>/)
    → optional INSERT into MySQL (metadata)
```

### B. Why web goes blank after restart

- Browser has no permanent classroom store.  
- New run creates a **new** `RoomSession` (new room code).  
- Old files may still sit under an old `data/<oldId>/` folder but UI only lists **current** session items in RAM.  
- Optional: `SnapshotService` can save/restore session state (`SessionSnapshot` serialisation) — file `service/SnapshotService.java`.

### C. Token auth (extra)

After join, phone keeps a **device token**. Handlers check token (or host token) via `RoomService` / `HandlerSupport` before upload/download — so random users on the network cannot pull files without joining.

### D. Cleanup (extra)

`CleanupTask` — scheduled executor; expires idle sessions / staged files so RAM and disk do not grow forever.

### E. Captive portal (extra)

Phones on hotspot often hit OS “captive check” URLs. `CaptivePortalHandler` is registered on those paths in `ClassDropServer` and can bounce the browser toward ClassDrop.

### F. Internet Share vs offline (extra)

- Offline: Hotspot/LAN → local IP URL.  
- Internet: `NetworkMode.RELAY` + `TunnelService` (cloudflared) + passphrase on join.  
Show: `TunnelService.java`, `RoomSession.isInternetShare()`.

---

## 12. Mini scripts (memorise these)

### A. Connection
`Hotspot → phone on Wi‑Fi → HttpServer 0.0.0.0:8080 → POST /join → token in RAM`

### B. Upload
`POST /upload → MultipartParser → FileService chunk write → data/ → RoomSession.addItem → optional TransferRepository.insert`

### C. Download
`GET /files (from RAM list) → GET /download/{id} → open disk Path → stream response`

### D. QR
`ShareUrlBuilder makes URL → QrCode.encodeText → BufferedImage → PNG → /qr or Swing`

### E. RAM
`RoomService.currentSession → CopyOnWriteArrayList devices/items → synchronized addDevice/addItem`

### F. Database
`ConnectionFactory.isAvailable → DriverManager.getConnection → PreparedStatement INSERT → else skip and stay in-memory`

---

## 13. Practice order the day before viva

1. Run the app once; join from phone; upload one image; download it.  
2. Bookmark in IDE: `App`, `ClassDropServer`, `JoinHandler`, `FileService`, `QrService`, `RoomSession`, `RoomService`, `ConnectionFactory`, `SessionRepository`, `NetworkInfoService`.  
3. Out loud: connection → RAM lists → disk write → optional MySQL insert → QR.  
4. Fixed line: “Files on **disk**; live room in **RAM**; MySQL **optional metadata** only.”

---

## 14. Related docs

| Doc | Use |
|-----|-----|
| `docs/VIVA_EXAMINER_ANSWERS.md` | Why project, likely Q&A, Java API §13 |
| `docs/PROJECT_REPORT.md` | Formal written report |
| `docs/diagrams/ClassDrop_Simple_Flow.png` | Easy print diagram |
| `docs/diagrams/ClassDrop_Where_Data_Lives.png` | RAM vs disk picture |
| `schema.sql` | MySQL table definitions |
