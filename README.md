# LinkNest

A lightweight, Discord-inspired desktop messaging and voice/video communication application built from scratch. LinkNest features a **JavaFX** desktop client communicating with a multi-threaded **Python** backend over a custom encrypted network protocol, backed by **SQLite** storage.
this application runs on local host only (for now).

## Key Features

* **Real-Time Messaging & Groups:** Direct messages (DMs) with message pagination and multi-channel group servers (text & voice channels).

* **Voice & Video Calls:** Real-time audio/video communication over UDP alongside persistent TCP control channels.

* **End-to-End / Transport Security:** Hybrid encryption combining **RSA** key exchange and **AES-GCM** authenticated encryption.

* **Custom Application Protocol (LNP):** Built-in framing, status/action code routing, and background heartbeat/watchdog monitoring.

## Architecture & Tech Stack

| Component | Technology | Responsibility |
| :--- | :--- | :--- |
| **Desktop Client** | Java, JavaFX, FXML | UI views, asynchronous socket listeners, media capture & playback |
| **Backend Server** | Python 3 (Multi-threaded) | Client session management, message routing, group/channel orchestration |
| **Database** | SQLite (`users.db`, `chats.db`, `groups.db`) | Persistent storage for accounts, friend lists, conversations, and servers |
| **Networking** | TCP & UDP Sockets | Reliable control/chat delivery (TCP) and media streaming (UDP) |

### Communication Protocol (`LNP`)
All control and messaging traffic follows a structured custom protocol over TCP:
```text
[ 4 bytes: payload length (N) ] [ N bytes: AES-GCM encrypted payload]
{
    "version": 1,
    "type": "",
    "req_id": "",
    "data": {
        
    }
}
```

### Start The Server

```bash
cd Server
pip install .
python reset.py
python main.py
```
### Run The Client

#### prerequisites
* **Java JDK 21**
* **JavaFX SDK 21**

#### run
* run launcher.java
