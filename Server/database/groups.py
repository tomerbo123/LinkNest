import sqlite3
import random
import string
import json
import os
from logs import logger
from datetime import timezone, datetime
import database.users as users

logger_source = "GROUPS-D"

DB_DIR = os.getenv("databases_base_dir")
DB_FILE = os.path.join(DB_DIR, "groups.db")

def get_db_connection():
    if not os.path.exists(DB_DIR):
        os.makedirs(DB_DIR)
    conn = sqlite3.connect(DB_FILE)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON;")
    return conn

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
 
        # 1. The main groups table (IDs match user ID format, integer here but you can change to TEXT if your user IDs are strings)
        cur.execute("""
            CREATE TABLE IF NOT EXISTS groups (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                name        TEXT NOT NULL,
                owner_id    TEXT NOT NULL,
                created_at  TEXT NOT NULL
            )
        """)
 
        # 2. Tracks who is in what group
        cur.execute("""
            CREATE TABLE IF NOT EXISTS group_members (
                group_id    INTEGER NOT NULL,
                user_id     TEXT NOT NULL,
                joined_at   TEXT NOT NULL,
                PRIMARY KEY (group_id, user_id),
                FOREIGN KEY (group_id) REFERENCES groups(id) ON DELETE CASCADE
            )
        """)
 
        # 3. Channels (Text and Voice)
        cur.execute("""
            CREATE TABLE IF NOT EXISTS group_channels (
                channel_id  TEXT PRIMARY KEY,
                group_id    INTEGER NOT NULL,
                name        TEXT NOT NULL,
                type        TEXT NOT NULL,     -- 'TEXT' or 'VOICE'
                FOREIGN KEY (group_id) REFERENCES groups(id) ON DELETE CASCADE
            )
        """)
        conn.commit()
 
def generate_identifier() -> str:
    characters = string.ascii_letters + string.digits + "!@#$%^&*-_=+"
    return ''.join(random.choices(characters, k=10))
 
def create_group(owner_id, group_name):
    now = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
 
    with get_db_connection() as conn:
        cur = conn.cursor()
        cur.execute("INSERT INTO groups (name, owner_id, created_at) VALUES (?, ?, ?)",
                    (group_name, str(owner_id), now))
        group_id = cur.lastrowid
 
        cur.execute("INSERT INTO group_members (group_id, user_id, joined_at) VALUES (?, ?, ?)",
                    (group_id, str(owner_id), now))
 
        text_channel_id = generate_identifier()
        voice_channel_id = generate_identifier()
 
        cur.execute("INSERT INTO group_channels (channel_id, group_id, name, type) VALUES (?, ?, ?, ?)",
                    (text_channel_id, group_id, "general", "TEXT"))
        cur.execute("INSERT INTO group_channels (channel_id, group_id, name, type) VALUES (?, ?, ?, ?)",
                    (voice_channel_id, group_id, "General Voice", "VOICE"))
        conn.commit()
 
    return json.dumps([{
        "groupId": group_id,
        "name": group_name,
        "textChannelId": text_channel_id,
        "voiceChannelId": voice_channel_id
    }])
 
def add_channel(group_id, name, channel_type):
    channel_type = channel_type.upper()
    if channel_type not in ("TEXT", "VOICE"):
        raise ValueError(f"channel_type must be 'TEXT' or 'VOICE', got: {channel_type!r}")
 
    channel_id = generate_identifier()
    with get_db_connection() as conn:
        cur = conn.cursor()
        cur.execute("INSERT INTO group_channels (channel_id, group_id, name, type) VALUES (?, ?, ?, ?)",
                    (channel_id, group_id, name, channel_type))
        conn.commit()
 
    return {"id": channel_id, "name": name, "type": channel_type}
 
def add_member_to_group(group_id, user_id):
    try:
        parsed_group_id = int(group_id)
    except (TypeError, ValueError):
        return False

    now = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            exists = cur.execute("SELECT 1 FROM groups WHERE id = ?", (parsed_group_id,)).fetchone()
            if exists is None:
                return False
            cur.execute("INSERT OR IGNORE INTO group_members (group_id, user_id, joined_at) VALUES (?, ?, ?)",
                        (parsed_group_id, str(user_id), now))
            conn.commit()
        return True
    except sqlite3.Error as e:
        logger.log(logger_source, f"Database error during group join: {e}")
        return False
 
def remove_member(group_id, user_id):
    with get_db_connection() as conn:
        cur = conn.cursor()
 
        group_row = cur.execute("SELECT owner_id FROM groups WHERE id = ?", (group_id,)).fetchone()
        if group_row is not None and group_row["owner_id"] == str(user_id):
            return False
 
        cur.execute("DELETE FROM group_members WHERE group_id = ? AND user_id = ?",
                    (group_id, str(user_id)))
        conn.commit()
        return cur.rowcount > 0
 
def get_user_groups(user_id):
    with get_db_connection() as conn:
        cur = conn.cursor()
        # Gets all groups a specific user belongs to
        rows = cur.execute("""
            SELECT g.id, g.name, g.owner_id
            FROM groups g
            JOIN group_members gm ON g.id = gm.group_id
            WHERE gm.user_id = ?
        """, (str(user_id),)).fetchall()
 
        return json.dumps([{"id": r["id"], "name": r["name"], "ownerId": r["owner_id"]} for r in rows])
 
def get_group_details(group_id):
    with get_db_connection() as conn:
        cur = conn.cursor()
 
        group_row = cur.execute("SELECT owner_id FROM groups WHERE id = ?", (group_id,)).fetchone()
        owner_id = group_row["owner_id"] if group_row else None
        owner_name = users.get_username_by_id(owner_id) if owner_id else None
 
        members = cur.execute("SELECT user_id FROM group_members WHERE group_id = ?", (group_id,)).fetchall()
        member_list = [
            {"id": str(m["user_id"]), "name": users.get_username_by_id(m["user_id"])}
            for m in members
        ]
 
        channels = cur.execute("SELECT channel_id, name, type FROM group_channels WHERE group_id = ?", (group_id,)).fetchall()
        channel_list = [{"id": c["channel_id"], "name": c["name"], "type": c["type"]} for c in channels]
 
        return json.dumps([{
            "groupId": group_id,
            "ownerId": owner_id,
            "ownerName": owner_name,
            "members": member_list,
            "channels": channel_list
        }])

def is_owner(group_id, user_id):
    with get_db_connection() as conn:
        cur = conn.cursor()
        row = cur.execute("SELECT owner_id FROM groups WHERE id = ?", (group_id,)).fetchone()
        return row is not None and row["owner_id"] == str(user_id)

def get_channel_member_ids(channel_id: str) -> list[str]:
    with get_db_connection() as conn:
        cur = conn.cursor()
        rows = cur.execute("""
            SELECT gm.user_id
            FROM group_members gm
            JOIN group_channels gc ON gc.group_id = gm.group_id
            WHERE gc.channel_id = ?
        """, (str(channel_id),)).fetchall()
        return [str(r["user_id"]) for r in rows]