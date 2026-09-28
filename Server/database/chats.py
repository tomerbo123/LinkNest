import sqlite3
from datetime import datetime, timezone
import os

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
        conn.commit()


def _conversation_id(a, b):
    return "_".join(sorted([str(a), str(b)]))


def save_message(sender_id, receiver_id, text):
    sent_at = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    with get_db_connection() as conn:
        cur = conn.cursor()
        cur.execute(
            "INSERT INTO messages (conversation_id, sender_id, text, sent_at) VALUES (?, ?, ?, ?)",
            (_conversation_id(sender_id, receiver_id), str(sender_id), text, sent_at),
        )
        conn.commit()
        message_id = cur.lastrowid
    return {"id": message_id, "text": text, "sentAt": sent_at, "sentByMe": True}


def get_messages(my_id, f_id, before_id, limit=50):
    query = "SELECT * FROM messages WHERE conversation_id = ?"
    args = [_conversation_id(my_id, f_id)]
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
            "id": r["id"],
            "text": r["text"],
            "sentAt": r["sent_at"],
            "sentByMe": r["sender_id"] == str(my_id),
        }
        for r in reversed(rows)
    ]