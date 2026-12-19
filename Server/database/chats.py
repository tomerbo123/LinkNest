import sqlite3
from datetime import datetime, timezone
import os
import string, random
import database.users as users

DB_DIR = os.getenv("databases_base_dir")
DB_FILE = os.path.join(DB_DIR, "chats.db")


def get_db_connection():
    if not os.path.exists(DB_DIR):
        os.makedirs(DB_DIR)
    conn = sqlite3.connect(DB_FILE)
    conn.row_factory = sqlite3.Row 

    conn.execute("PRAGMA foreign_keys = ON;")
    return conn

def setup_table():
    with get_db_connection() as conn:
        cur = conn.cursor()
        cur.execute("""
            CREATE TABLE IF NOT EXISTS messages (
                id              INTEGER PRIMARY KEY AUTOINCREMENT,
                conversation_id TEXT NOT NULL,
                sender_id       TEXT NOT NULL,
                text            TEXT NOT NULL,
                sent_at         TEXT NOT NULL
            )
        """)
        cur.execute("CREATE INDEX IF NOT EXISTS idx_messages_conv ON messages(conversation_id, id)")

        cur.execute("""
            CREATE TABLE IF NOT EXISTS conversation_participants (
                conversation_id TEXT NOT NULL,
                user_id         TEXT NOT NULL,
                muted           INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (conversation_id, user_id)
            )
        """)
        conn.commit()

def generate_identifier() -> str:
    characters = string.ascii_letters + string.digits + "!@#$%^&*-_=+"
    return ''.join(random.choices(characters, k=10))

def get_chat_participants(conversation_id):
    with get_db_connection() as conn:
        conn.row_factory = sqlite3.Row 
        cur = conn.cursor()
        rows = cur.execute(
            "SELECT user_id FROM conversation_participants WHERE conversation_id = ?", 
            (conversation_id,)
        ).fetchall()
        
        return [str(r["user_id"]) for r in rows]

def save_message(sender_id, conversation_id, text):
    sent_at = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    with get_db_connection() as conn:
        cur = conn.cursor()
        cur.execute(
            "INSERT INTO messages (conversation_id, sender_id, text, sent_at) VALUES (?, ?, ?, ?)",
            (conversation_id, str(sender_id), text, sent_at),
        )
        conn.commit()
        message_id = cur.lastrowid
    return {"chatId" : conversation_id, "id": message_id, "text": text, "sentAt": sent_at, "sentBy": sender_id, "senderName" : users.get_username_by_id(sender_id)}

def get_chat_recipients(chat_id):
    with get_db_connection() as conn:
        cur = conn.cursor()
        rows = cur.execute(
            "SELECT user_id, muted FROM conversation_participants WHERE conversation_id = ?",
            (chat_id,)
        ).fetchall()
        return [(str(r["user_id"]), bool(r["muted"])) for r in rows]


def is_muted(chat_id, user_id):
    with get_db_connection() as conn:
        cur = conn.cursor()
        row = cur.execute(
            "SELECT muted FROM conversation_participants WHERE conversation_id = ? AND user_id = ?",
            (chat_id, str(user_id))
        ).fetchone()
        return bool(row["muted"]) if row else False


def set_muted(chat_id, user_id, muted):
    with get_db_connection() as conn:
        cur = conn.cursor()
        cur.execute(
            """
            INSERT INTO conversation_participants (conversation_id, user_id, muted)
            VALUES (?, ?, ?)
            ON CONFLICT(conversation_id, user_id) DO UPDATE SET muted = excluded.muted
            """,
            (chat_id, str(user_id), 1 if muted else 0)
        )
        conn.commit()
        return cur.rowcount > 0
    
def get_messages(my_id, chat_identifier, before_id, limit=50):
    query = "SELECT * FROM messages WHERE conversation_id = ?"
    args = [chat_identifier]
    if before_id != -1:
        query += " AND id < ?"
        args.append(before_id)
    query += " ORDER BY id DESC LIMIT ?"
    args.append(limit)

    with get_db_connection() as conn:
        cur = conn.cursor()
        rows = cur.execute(query, args).fetchall()

    return [
        {
            "chatId" : chat_identifier,
            "id": r["id"],
            "text": r["text"],
            "sentAt": r["sent_at"],
            "sentBy": r["sender_id"],
            "senderName" : users.get_username_by_id(r["sender_id"])
        }
        for r in reversed(rows)
    ]

def get_or_create_dm(my_id, f_id):
    my_id, f_id = str(my_id), str(f_id)
    
    with get_db_connection() as conn:
        cur = conn.cursor()

        cur.execute("""
            SELECT cp1.conversation_id 
            FROM conversation_participants cp1
            JOIN conversation_participants cp2 ON cp1.conversation_id = cp2.conversation_id
            WHERE cp1.user_id = ? AND cp2.user_id = ?
            GROUP BY cp1.conversation_id
            HAVING (SELECT COUNT(*) FROM conversation_participants WHERE conversation_id = cp1.conversation_id) = 2
        """, (my_id, f_id))

        row = cur.fetchone()
        
        if row:
            return row["conversation_id"]
            
        new_conv_id = generate_identifier()
        cur.execute("INSERT INTO conversation_participants (conversation_id, user_id) VALUES (?, ?)", (new_conv_id, my_id))
        cur.execute("INSERT INTO conversation_participants (conversation_id, user_id) VALUES (?, ?)", (new_conv_id, f_id))
        conn.commit()
        
        return new_conv_id