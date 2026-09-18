import sqlite3
import random
import string
import json
import os
from logs import logger

logger_source = "CALLS-D"

DB_DIR = os.getenv("databases_base_dir", "data")
DB_FILE = os.path.join(DB_DIR, "calls.db")

def get_db_connection():
    if not os.path.exists(DB_DIR):
        os.makedirs(DB_DIR)
    return sqlite3.connect(DB_FILE)

def setup_table():
    create_table_query = """
    CREATE TABLE IF NOT EXISTS calls (
        call_id TEXT PRIMARY KEY,
        call_type TEXT CHECK (call_type IN ('user', 'group')) NOT NULL,
        caller_id TEXT NOT NULL,
        group_id TEXT,       -- Nullable: Only used for group calls
        channel_id TEXT,     -- Nullable: Only used for group calls
        status TEXT CHECK (status IN ('ongoing', 'ended', 'missed')) DEFAULT 'ongoing',
        participants TEXT DEFAULT '[]', -- JSON array of user_ids who joined
        start_time DATETIME DEFAULT CURRENT_TIMESTAMP,
        end_time DATETIME
    );
    """

    create_index_query = """
    CREATE INDEX IF NOT EXISTS idx_active_group_calls 
    ON calls (group_id, channel_id, status);
    """

    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(create_table_query)
            cur.execute(create_index_query)
            conn.commit()
            print(f"Table 'calls' successfully created in {DB_FILE}")
            logger.log(logger_source, "Table 'calls' successfully created.")
    except Exception as e:
        print(e)
        logger.error(logger_source, f"Database error during calls setup: {e}")

def generate_call_id() -> str:
    characters = string.ascii_letters + string.digits
    return "c-" + ''.join(random.choices(characters, k=15))

def start_user_call(caller_id: str, target_user_id: str):
    call_id = generate_call_id()
    participants = json.dumps([caller_id, target_user_id])
    
    insert_query = """
    INSERT INTO calls (call_id, call_type, caller_id, participants)
    VALUES (?, 'user', ?, ?)
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(insert_query, (call_id, caller_id, participants))
            conn.commit()
            logger.log(logger_source, f"User call {call_id} started by {caller_id}")
            return call_id
    except Exception as e:
        logger.error(logger_source, f"Failed to start user call: {e}")

def start_group_call(caller_id: str, group_id: str, channel_id: str):
    call_id = generate_call_id()
    participants = json.dumps([caller_id])
    
    insert_query = """
    INSERT INTO calls (call_id, call_type, caller_id, group_id, channel_id, participants)
    VALUES (?, 'group', ?, ?, ?, ?)
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(insert_query, (call_id, caller_id, group_id, channel_id, participants))
            conn.commit()
            logger.log(logger_source, f"Group call {call_id} started in channel {channel_id} by {caller_id}")
            return call_id
    except Exception as e:
        logger.error(logger_source, f"Failed to start group call: {e}")

def end_call(call_id: str, status: str = 'ended'):
    """Marks a call as ended and records the end time."""
    update_query = """
    UPDATE calls 
    SET status = ?, end_time = CURRENT_TIMESTAMP 
    WHERE call_id = ? AND status = 'ongoing'
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(update_query, (status, call_id))
            conn.commit()
            logger.log(logger_source, f"Call {call_id} marked as {status}.")
    except Exception as e:
        logger.error(logger_source, f"Failed to end call: {e}")