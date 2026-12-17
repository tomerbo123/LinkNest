# Database Schema Documentation

**Calls**.

---

## 1. Users & Social

Manages user accounts, online presence, friendships, and pending friend requests.

### `users`
Stores core user account information and status.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `identifier` | `TEXT` | `PRIMARY KEY` | Unique user ID. |
| `email` | `TEXT` | `UNIQUE NOT NULL` | User's email address. |
| `username` | `TEXT` | `NOT NULL` | Display name or handle. |
| `password` | `TEXT` | `NOT NULL` | User's password (hashed). |
| `online` | `TEXT` | `CHECK (online IN ('F', 'T'))`, `DEFAULT 'F'` | Online status flag (`'T'` for online, `'F'` for offline). |

### `friends`
Tracks established friendships between users.

* **Design Note:** Friendships are stored **bidirectionally** (one row for `A -> B` and one row for `B -> A`). This allows any user's friend list to be fetched with a simple `WHERE user_id = ?` query.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `user_id` | `TEXT` | `PRIMARY KEY`, `FOREIGN KEY` → `users(identifier)` (`ON DELETE CASCADE`) | The user who owns this friendship record. |
| `friend_id` | `TEXT` | `PRIMARY KEY`, `FOREIGN KEY` → `users(identifier)` (`ON DELETE CASCADE`) | The friend's user ID. |
| `created_at` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | When the friendship was established. |

### `friend_requests`
Stores pending friend requests from one user to another.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `sender_id` | `TEXT` | `PRIMARY KEY`, `FOREIGN KEY` → `users(identifier)` (`ON DELETE CASCADE`) | User who sent the request. |
| `receiver_id` | `TEXT` | `PRIMARY KEY`, `FOREIGN KEY` → `users(identifier)` (`ON DELETE CASCADE`) | User who received the request. |
| `created_at` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | When the request was sent. |

---

## 2. Groups & Channels

Manages multi-user groups, group memberships, and text/voice channels within those groups.

### `groups`
Stores metadata for each group.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique group ID. |
| `name` | `TEXT` | `NOT NULL` | Name of the group. |
| `owner_id` | `TEXT` | `NOT NULL` | User ID of the group owner. |
| `created_at` | `TEXT` | `NOT NULL` | Timestamp of when the group was created. |

### `group_members`
Maps users to the groups they belong to.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `group_id` | `INTEGER` | `PRIMARY KEY`, `FOREIGN KEY` → `groups(id)` (`ON DELETE CASCADE`) | ID of the group. |
| `user_id` | `TEXT` | `PRIMARY KEY` | ID of the user. |
| `joined_at` | `TEXT` | `NOT NULL` | Timestamp of when the user joined. |

### `group_channels`
Defines individual text or voice channels within a group.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `channel_id` | `TEXT` | `PRIMARY KEY` | Unique channel ID. |
| `group_id` | `INTEGER` | `NOT NULL`, `FOREIGN KEY` → `groups(id)` (`ON DELETE CASCADE`) | Parent group ID. |
| `name` | `TEXT` | `NOT NULL` | Name of the channel. |
| `type` | `TEXT` | `NOT NULL` | Channel type: `'TEXT'` or `'VOICE'`. |

---

## 3. Messaging

Handles chat history and per-user conversation settings (such as mute status).

### `messages`
Stores individual chat messages across conversations (DMs or group channels).

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique message ID (also used for ordering). |
| `conversation_id` | `TEXT` | `NOT NULL` | Identifier for the conversation or channel. |
| `sender_id` | `TEXT` | `NOT NULL` | User ID of the message author. |
| `text` | `TEXT` | `NOT NULL` | Message content. |
| `sent_at` | `TEXT` | `NOT NULL` | Timestamp of when the message was sent. |

* **Indexes:**
  * `idx_messages_conv` on `(conversation_id, id)`: Optimizes fetching and paginating message history for a specific conversation.

### `conversation_participants`
Tracks which users are part of a conversation and their notification preferences.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `conversation_id` | `TEXT` | `PRIMARY KEY` | Identifier for the conversation. |
| `user_id` | `TEXT` | `PRIMARY KEY` | ID of the participating user. |
| `muted` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | Boolean flag (`0` = unmuted, `1` = muted). |

---

## 4. Calls

Tracks active and historical voice/video calls, port allocation, and participant attendance.

### `calls`
Stores call sessions, network endpoints, and lifecycle state.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `call_id` | `TEXT` | `PRIMARY KEY` | Unique call session ID. |
| `chat_id` | `TEXT` | `NOT NULL` | Associated conversation or channel ID. |
| `caller_id` | `TEXT` | `NOT NULL` | User ID of the person who initiated the call. |
| `address` | `TEXT` | `NOT NULL` | Network address (IP/host) for the call. |
| `port` | `INTEGER` | `NOT NULL` | Network port assigned to the call. |
| `status` | `TEXT` | `CHECK (status IN ('ongoing', 'ended', 'missed'))`, `DEFAULT 'ongoing'` | Current state of the call. |
| `start_time` | `DATETIME` | `DEFAULT CURRENT_TIMESTAMP` | When the call started. |
| `end_time` | `DATETIME` | *Nullable* | When the call ended (`NULL` while ongoing). |

* **Indexes:**
  * `idx_active_call_ports` (`UNIQUE` on `port WHERE status = 'ongoing'`): A partial unique index that guarantees no two **ongoing** calls can share the same port, even under concurrent inserts. Once a call is marked `'ended'` or `'missed'`, its port is retained for history while becoming available for reuse.

### `call_participants`
Tracks who joined a call and when they left.

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `call_id` | `TEXT` | `PRIMARY KEY`, `FOREIGN KEY` → `calls(call_id)` (`ON DELETE CASCADE`) | ID of the call. |
| `user_id` | `TEXT` | `PRIMARY KEY` | ID of the participating user. |
| `joined_at` | `DATETIME` | `DEFAULT CURRENT_TIMESTAMP` | When the user joined the call. |
| `left_at` | `DATETIME` | *Nullable* | When the user left (`NULL` while still in the call). |

* **Indexes:**
  * `idx_call_participants_user` on `(user_id)`: Speeds up lookups for finding active or past calls for a specific user.


