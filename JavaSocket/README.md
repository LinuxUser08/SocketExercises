# Room Environmental Monitoring System (Java Client-Server)

A simple Java client-server project using TCP sockets. The server collects and stores sensor data (like temperature, humidity, and CO2) from different rooms, and clients can add new data or ask for reports.

---

## 1. Aim of the Communication

The goal of this project is to build a network communication between a **Server (`DataServer`)** and one or more **Clients (`DataClient`)**:

* **Sending Data (`PUT`):** Clients connect to the server and send new sensor measurements for a specific room.
* **Reading Data (`GET`):** Clients ask the server for a report with the **latest values** saved for one room or for all rooms.
* **Memory Limit:** The server keeps a maximum of **1000 measures** (`MAX_MEASURES = 1000`). When the list is full, the server deletes the oldest measure and shifts the other items to make space for new data.

---

## 2. Information Exchanged & Protocol

The client and the server communicate over **TCP Port `4444`** using text lines separated by the pipe symbol (`|`). The server waits up to `1000 ms` (1 second) for the client to send data.

### Request Format
Every request has a **header line** with 3 parts, followed by `N` data lines:

```text
METHOD|NUMBER_OF_LINES|ROOM_NAME
LINE_1
LINE_2
...
```

| Part | Meaning | Allowed Values |
| :--- | :--- | :--- |
| **`METHOD`** | What the client wants to do | `PUT` or `GET` |
| **`NUMBER_OF_LINES`** | How many lines follow the header | A number `>= 0` |
| **`ROOM_NAME`** | Name of the room | Room name (ex. `Kitchen`) or `ALL` / `*` (only for `GET`) |

---

### How `PUT` Works (Save Data)
The client sends new parameter values for a room. The server saves them and adds the current date and time (`LocalDateTime`).

* **Request Example:**
  ```text
  PUT|2|Kitchen
  temperature|22.8
  humidity|48.0
  ```
* **Server Response:**
  ```text
  OK|2
  ```
  *(This means 2 measures were saved).*

---

### How `GET` Works (Read Latest Data)
The server looks through the saved measures from the newest to the oldest and returns **only the latest value** for each room and parameter. There are 4 ways to use `GET`:

1. **Get all parameters of ALL rooms (`0` lines, room = `ALL`):**
   ```text
   GET|0|ALL
   ```
2. **Get specific parameters of ALL rooms (`N` lines, room = `ALL`):**
   ```text
   GET|2|ALL
   temperature
   humidity
   ```
3. **Get all parameters of ONE room (`0` lines, room = `Kitchen`):**
   ```text
   GET|0|Kitchen
   ```
4. **Get specific parameters of ONE room (`N` lines, room = `Kitchen`):**
   ```text
   GET|1|Kitchen
   temperature
   ```

* **Server Response Example:**
  ```text
  OK|2
  Kitchen|temperature|22.8|2026-12-13T18:50:12.410
  Bedroom|temperature|19.2|2026-12-13T18:50:12.405
  ```

---

### Error Messages (`KO`)
If something is wrong with the request, the server throws a `RequestException` and sends back an error message:

```text
KO|<CODE>|<MESSAGE>
```

| Code | Message | Why it happens |
| :--- | :--- | :--- |
| **`001`** | `Timeout reached` | The client took more than `1000 ms` to send data |
| **`002`** | `Malformed request` / `Incomplete request payload` | The header is wrong or some lines are missing |
| **`003`** | `Invalid lines number` | The second part of the header is not a valid positive number |
| **`004`** | `Unsupported request method` | The method is not `PUT` or `GET` |
| **`005`** | `Communication error` | Network problem while reading data |
| **`006`** | `Malformed data line` | A `PUT` line does not have the `PARAMETER|VALUE` format |
| **`007`** | `Invalid measure value` | The value is not a valid number |
| **`008`** | `Invalid room name for PUT` | The client tried to `PUT` data using `ALL`, `*`, or an empty name |

---

## 3. Project Structure (Design Report)

The project is made of 4 Java classes:

1. **`Measure.java`:**
   * Stores one sensor reading with 4 fields: `room`, `parameter`, `value`, and `timestamp` (set automatically when created).
2. **`RequestException.java`:**
   * A custom exception class that stores both an error `code` and a `message`.
3. **`DataServer.java`:**
   * Opens a `ServerSocket` on port `4444` and creates a new `Thread` for every client.
   * Uses a `Vector<Measure>` to store data safely across threads.
   * Limits the `Vector` to `1000` items: when full, it removes element `0` (the oldest) and shifts the others.
   * Reads the `Vector` backwards in `handleGet()` to quickly find the newest values without needing complex data structures.
4. **`DataClient.java`:**
   * Provides easy methods for every action (`sendPut`, `getAllRoomsAllParams`, `getAllRoomsSpecificParams`, `getRoomAllParams`, `getRoomSpecificParams`).
   * Sends test data to the server as soon as it starts (`loadTestData()`).
   * Shows a simple text menu in the terminal (`startCli()`) so the user can test all features.

---

## 4. How to Compile and Run

### Requirements
* Java (**JDK 8** or newer) installed on your computer.

### Step 1: Compile
Open a terminal in the folder with the `.java` files and run:
```bash
javac *.java
```

### Step 2: Start the Server
In the first terminal window, run:
```bash
java DataServer
```
You will see:
```text
DataServer listening on port 4444
```

### Step 3: Start the Client
Open a second terminal window and run:
```bash
java DataClient
```

---

## 5. Live Demo Output

When `DataClient` starts, it automatically sends 3 `PUT` requests to load test data (including updating `Kitchen` temperature from `21.5` to `22.8`) and then opens the menu:

```text
--- Loading initial test data to server ---
PUT Kitchen: OK|2
PUT Bedroom: OK|3
PUT Kitchen (update): OK|1
-------------------------------------------

=== DATA CLIENT MENU ===
1. PUT - Send new measures for a room
2. GET - Latest data (ALL parameters) of ALL rooms
3. GET - Latest data (SPECIFIC parameters) of ALL rooms
4. GET - Latest data (ALL parameters) of ONE room
5. GET - Latest data (SPECIFIC parameters) of ONE room
0. Exit
Choose an option: 2

Server Response:
OK|5
Kitchen|temperature|22.8|2026-12-13T18:50:12.415
Bedroom|co2|410.0|2026-12-13T18:50:12.410
Bedroom|humidity|52.5|2026-12-13T18:50:12.410
Bedroom|temperature|19.2|2026-12-13T18:50:12.410
Kitchen|humidity|48.0|2026-12-13T18:50:12.402
```

### What this proves:
* **Only the newest data is shown:** `Kitchen` temperature was sent twice (`21.5` and `22.8`), and option `2` shows only the latest value (`22.8`).
* **Different parameters work together:** `Bedroom` has `co2`, `humidity`, and `temperature`, while `Kitchen` has `temperature` and `humidity`.
* **Filtering by room and parameter works (Option `5`):**
  ```text
  Choose an option: 5
  Enter room name: Kitchen
  Enter parameters separated by comma (e.g. temperature, humidity): temperature

  Server Response:
  OK|1
  Kitchen|temperature|22.8|2026-12-13T18:50:12.415
  ```

## Author:
Rizzi Paolo