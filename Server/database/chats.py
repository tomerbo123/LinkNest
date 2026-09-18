import sqlite3
import random
import string
import json
import os
from logs import logger

logger_source = "CHATS-D"

DB_DIR = os.getenv("databases_base_dir", "data")
DB_FILE = os.path.join(DB_DIR, "groups.db")
CHATS_DIR = os.getenv("chats_database", "data")

def get_chat_db_connection(chat_id: str):
    if not os.path.exists(CHATS_DIR):
        os.makedirs(CHATS_DIR)
        
    safe_chat_id = "".join(c for c in chat_id if c.isalnum() or c in "-_")
    db_file = os.path.join(CHATS_DIR, f"{safe_chat_id}.db")
    
    return sqlite3.connect(db_file)

def setup_chat_db(chat_id: str):
    create_table_query = """
    CREATE TABLE IF NOT EXISTS messages (
        message_id TEXT PRIMARY KEY,
        sender_id TEXT NOT NULL,
        content TEXT NOT NULL,
        timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
    );
    """
    
    create_index_query = """
    CREATE INDEX IF NOT EXISTS idx_time ON messages (timestamp DESC);
    """
    
    try:
        with get_chat_db_connection(chat_id) as conn:
            cur = conn.cursor()
            cur.execute(create_table_query)
            cur.execute(create_index_query)
            conn.commit()
    except Exception as e:
        logger.error(logger_source, f"Database setup error for {chat_id}: {e}")

def generate_msg_id() -> str:
    characters = string.ascii_letters + string.digits
    return "m-" + ''.join(random.choices(characters, k=15))

def send_message(chat_id: str, sender_id: str, content: str):
    setup_chat_db(chat_id) 
    
    message_id = generate_msg_id()
    insert_query = """
    INSERT INTO messages (message_id, sender_id, content)
    VALUES (?, ?, ?)
    """
    
    try:
        with get_chat_db_connection(chat_id) as conn:
            cur = conn.cursor()
            cur.execute(insert_query, (message_id, sender_id, content))
            conn.commit()
            logger.log(logger_source, f"Message sent to chat {chat_id} by {sender_id}")
    except Exception as e:
        logger.error(logger_source, f"Failed to send message to {chat_id}: {e}")

def get_recent_messages(chat_id: str, limit: int = 50):
    if not os.path.exists(os.path.join(CHATS_DIR, f"{chat_id}.db")):
        return []

    fetch_query = """
    SELECT message_id, sender_id, content, timestamp 
    FROM messages 
    ORDER BY timestamp DESC 
    LIMIT ?
    """
    
    try:
        with get_chat_db_connection(chat_id) as conn:
            conn.row_factory = sqlite3.Row 
            cur = conn.cursor()
            cur.execute(fetch_query, (limit,))
            
            rows = cur.fetchall()
            messages = [dict(row) for row in rows][::-1] 
            
            logger.log(logger_source, f"Fetched {len(messages)} messages for chat {chat_id}")
            return messages
    except Exception as e:
        logger.error(logger_source, f"Failed to fetch messages for {chat_id}: {e}")
        return []