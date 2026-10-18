import sqlite3
import random
import string
import os
from logs import logger
import socket

logger_source = "CALLS-D"

DB_DIR = os.getenv("databases_base_dir", "data")
DB_FILE = os.path.join(DB_DIR, "calls.db")

PORT_MIN = int(os.getenv("calls_port_min", "50000"))
PORT_MAX = int(os.getenv("calls_port_max", "60000"))

MAX_CREATE_ATTEMPTS = 5

def get_db_connection():
    if not os.path.exists(DB_DIR):
        os.makedirs(DB_DIR)
    conn = sqlite3.connect(DB_FILE)
    conn.execute("PRAGMA foreign_keys = ON;")
    return conn

def setup_table():
    create_calls_query = """
    CREATE TABLE IF NOT EXISTS calls (
        call_id TEXT PRIMARY KEY,
        chat_id TEXT NOT NULL,
        caller_id TEXT NOT NULL,
        address TEXT NOT NULL,
        port INTEGER NOT NULL,
        status TEXT CHECK (status IN ('ongoing', 'ended', 'missed')) DEFAULT 'ongoing',
        start_time DATETIME DEFAULT CURRENT_TIMESTAMP,
        end_time DATETIME
    );
    """

    # One row per user per call. left_at is NULL while the user is still in the call.
    create_participants_query = """
    CREATE TABLE IF NOT EXISTS call_participants (
        call_id TEXT NOT NULL,
        user_id TEXT NOT NULL,
        joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,
        left_at DATETIME,
        PRIMARY KEY (call_id, user_id),
        FOREIGN KEY (call_id) REFERENCES calls (call_id) ON DELETE CASCADE
    );
    """

    # Guarantees no two *ongoing* calls share a port, even under concurrent inserts.
    # Ended/missed calls keep their port for history, and it becomes reusable.
    create_active_ports_index = """
    CREATE UNIQUE INDEX IF NOT EXISTS idx_active_call_ports 
    ON calls (port) WHERE status = 'ongoing';
    """

    create_participants_user_index = """
    CREATE INDEX IF NOT EXISTS idx_call_participants_user 
    ON call_participants (user_id);
    """

    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(create_calls_query)
            cur.execute(create_participants_query)
            cur.execute(create_active_ports_index)
            cur.execute(create_participants_user_index)
            conn.commit()
            print(f"Tables 'calls' and 'call_participants' successfully created in {DB_FILE}")
            logger.log(logger_source, "Tables 'calls' and 'call_participants' successfully created.")
    except Exception as e:
        print(e)
        logger.error(logger_source, f"Database error during calls setup: {e}")

"""
 --------------- PORTS ---------------
"""

def _pick_port(cur):
    cur.execute("SELECT port FROM calls WHERE status = 'ongoing'")
    used = {row[0] for row in cur.fetchall()}
    free = [p for p in range(PORT_MIN, PORT_MAX + 1) if p not in used]
    if not free:
        return None
    return random.choice(free)

def generate_available_port():
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            port = _pick_port(cur)
            if port is None:
                logger.error(logger_source, f"No free ports left in range {PORT_MIN}-{PORT_MAX}.")
            return port
    except Exception as e:
        logger.error(logger_source, f"Failed to generate an available port: {e}")
        return None

def get_call_port(chat_id: str):
    fetch_query = "SELECT address, port, call_id FROM calls WHERE chat_id = ? AND status = 'ongoing'"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(fetch_query, (chat_id,))
            row = cur.fetchone()
            return (row[0], row[1], row[2]) if row else None
    except Exception as e:
        logger.error(logger_source, f"Failed to fetch call port: {e}")
        return None

"""
 --------------- CALLS ---------------
"""

def _create_call(chat_id: str, caller_id: str, participant_ids: list):
    insert_call_query = """
    INSERT INTO calls (call_id, chat_id, caller_id, address, port)
    VALUES (?, ?, ?, ?, ?)
    """
    insert_participant_query = """
    INSERT INTO call_participants (call_id, user_id)
    VALUES (?, ?)
    """
    
    # Generate a unique ID so we don't hit IntegrityErrors on subsequent calls
    characters = string.ascii_letters + string.digits
    
    for _ in range(MAX_CREATE_ATTEMPTS):
        call_id = "vc-" + ''.join(random.choices(characters, k=15))
        try:
            with get_db_connection() as conn:
                cur = conn.cursor()
                port = _pick_port(cur)
                if port is None:
                    return None
                print((call_id, chat_id, caller_id, socket.gethostbyname(socket.gethostname()), port))

                cur.execute(insert_call_query, (call_id, chat_id, caller_id, socket.gethostbyname(socket.gethostname()), port))
                cur.executemany(insert_participant_query, [(call_id, uid) for uid in participant_ids])
                conn.commit()
                return call_id
        except sqlite3.IntegrityError:
            continue
    return None

def start_call(caller_id: str, chat_id : str):
    return _create_call(chat_id, caller_id, [caller_id])

def end_call(call_id: str, status: str = 'ended') -> bool:
    if status not in ('ended', 'missed'):
        logger.error(logger_source, f"Invalid end status '{status}' for call {call_id}.")
        return False

    update_call_query = """
    UPDATE calls 
    SET status = ?, end_time = CURRENT_TIMESTAMP 
    WHERE call_id = ? AND status = 'ongoing'
    """
    update_participants_query = """
    UPDATE call_participants
    SET left_at = CURRENT_TIMESTAMP
    WHERE call_id = ? AND left_at IS NULL
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(update_call_query, (status, call_id))
            if cur.rowcount == 0:
                logger.log(logger_source, f"Call {call_id} not found or already finished.")
                return False

            cur.execute(update_participants_query, (call_id,))
            conn.commit()
            logger.log(logger_source, f"Call {call_id} marked as {status}.")
            return True
    except Exception as e:
        logger.error(logger_source, f"Failed to end call: {e}")
        return False

"""
 --------------- PARTICIPANTS ---------------
"""

def get_call_participants(chat_id: str, only_active: bool = True) -> list:
    fetch_query = """
        SELECT cp.user_id 
        FROM call_participants cp
        JOIN calls c ON cp.call_id = c.call_id
        WHERE c.chat_id = ? AND c.status = 'ongoing'
    """
    if only_active:
        fetch_query += " AND cp.left_at IS NULL"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(fetch_query, (chat_id,))
            return [row[0] for row in cur.fetchall()]
    except Exception:
        return []

def remove_call_participant(call_id: str, user_id: str) -> bool:
    update_query = """
    UPDATE call_participants
    SET left_at = CURRENT_TIMESTAMP
    WHERE call_id = ? AND user_id = ? AND left_at IS NULL
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(update_query, (call_id, user_id))
            conn.commit()

            if cur.rowcount == 0:
                logger.log(logger_source, f"User {user_id} is not currently in call {call_id}.")
                return False

            logger.log(logger_source, f"User {user_id} left call {call_id}.")
            return True
    except Exception as e:
        logger.error(logger_source, f"Failed to remove participant: {e}")
        return False


def add_call_participant(call_id: str, user_id: str) -> bool:
    status_query = "SELECT status FROM calls WHERE call_id = ?"
    upsert_query = """
    INSERT INTO call_participants (call_id, user_id)
    VALUES (?, ?)
    ON CONFLICT (call_id, user_id) DO UPDATE SET left_at = NULL
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            # Ensure the call is still ongoing
            cur.execute(status_query, (call_id,))
            row = cur.fetchone()
            if row is None or row[0] != 'ongoing':
                logger.log(logger_source, f"Cannot join: call '{call_id}' not found or not ongoing.")
                return False

            # Add or rejoin the participant
            cur.execute(upsert_query, (call_id, user_id))
            conn.commit()
            logger.log(logger_source, f"User {user_id} joined call {call_id}.")
            return True
    except Exception as e:
        logger.error(logger_source, f"Failed to add participant: {e}")
        return False