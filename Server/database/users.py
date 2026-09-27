import sqlite3
import random
import string
import json
import os
from logs import logger

logger_source = "USERS-D"

DB_DIR = os.getenv("databases_base_dir")
DB_FILE = os.path.join(DB_DIR, "users.db")

def get_db_connection():
    if not os.path.exists(DB_DIR):
        os.makedirs(DB_DIR)
    conn = sqlite3.connect(DB_FILE)
    # Needed every time a connection is opened -- SQLite does not persist this setting,
    # and it's required for the ON DELETE CASCADE clauses below to actually fire.
    conn.execute("PRAGMA foreign_keys = ON;")
    return conn

def setup_table():
    create_users_query = """
    CREATE TABLE IF NOT EXISTS users (
        identifier TEXT PRIMARY KEY,
        email TEXT UNIQUE NOT NULL,
        username TEXT NOT NULL,
        password TEXT NOT NULL,
        online TEXT CHECK (online IN ('F', 'T')) DEFAULT 'F',
        groups TEXT DEFAULT '[]'
    );
    """

    # One row per direction of a friendship (user_id -> friend_id).
    # Storing both directions keeps every query a plain "WHERE user_id = ?" lookup.
    create_friends_query = """
    CREATE TABLE IF NOT EXISTS friends (
        user_id TEXT NOT NULL,
        friend_id TEXT NOT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        PRIMARY KEY (user_id, friend_id),
        FOREIGN KEY (user_id) REFERENCES users (identifier) ON DELETE CASCADE,
        FOREIGN KEY (friend_id) REFERENCES users (identifier) ON DELETE CASCADE
    );
    """

    # A pending request from sender_id to receiver_id.
    create_friend_requests_query = """
    CREATE TABLE IF NOT EXISTS friend_requests (
        sender_id TEXT NOT NULL,
        receiver_id TEXT NOT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        PRIMARY KEY (sender_id, receiver_id),
        FOREIGN KEY (sender_id) REFERENCES users (identifier) ON DELETE CASCADE,
        FOREIGN KEY (receiver_id) REFERENCES users (identifier) ON DELETE CASCADE
    );
    """

    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(create_users_query)
            cur.execute(create_friends_query)
            cur.execute(create_friend_requests_query)
            conn.commit()
            print(f"Tables 'users', 'friends' and 'friend_requests' successfully created in {DB_FILE}")
    except Exception as e:
        logger.log(logger_source, f"An exception occured: {e}")

def generate_identifier() -> str:
    characters = string.ascii_letters + string.digits + "!@#$%^&*-_=+"
    return ''.join(random.choices(characters, k=10))

def get_username_by_id(identifier):
    fetch_query = """
        SELECT username 
        FROM users 
        WHERE identifier = ?
        """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(fetch_query, (identifier,))
            row = cur.fetchone()
            if row is None:
                logger.log(logger_source, f"Failed: user not found")
                return ""
            return row[0]
                
    except Exception as e:
        logger.log(logger_source, f"Database error: {e}")
        return ""
    


def add_new_user(email: str, username: str, password: str) -> tuple:
    user_id = generate_identifier()
    
    insert_query = """
    INSERT INTO users (identifier, email, username, password, online, groups)
    VALUES (?, ?, ?, ?, ?, ?)
    """
    
    groups_json = json.dumps([])

    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(insert_query, (
                user_id, 
                email, 
                username, 
                password, 
                'T', 
                groups_json
            ))
            conn.commit()
            logger.log(logger_source, f"User '{username}' created successfully with identifier: {user_id}")
            return True, user_id
    except sqlite3.IntegrityError:
        logger.log(logger_source, "Error: A user with this email already exists.")
    except Exception as e:
        logger.log(logger_source, f"An error occurred: {e}")
    return False, None

def login_user(email: str, password: str):
    fetch_query = """
    SELECT identifier, username, password 
    FROM users 
    WHERE email = ?
    """
    
    update_status_query = """
    UPDATE users 
    SET online = 'T' 
    WHERE identifier = ?
    """
    
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(fetch_query, (email,))
            row = cur.fetchone()
            if row is None:
                logger.log(logger_source, f"Login failed: Email '{email}' not found.")
                return False, None, None
                
            user_id, username, stored_password = row
            
            if password == stored_password:
                cur.execute(update_status_query, (user_id,))
                conn.commit()
                
                logger.log(logger_source, f"Email '{email}' logged in successfully.")
                return True, user_id, username
            else:
                logger.log(logger_source, f"Login failed: Incorrect password for '{email}'.")
                return False, None, None
                
    except Exception as e:
        logger.log(logger_source, f"Database error during login: {e}")
        return False, None, None

def logout_user(user_id: str):
    update_query = "UPDATE users SET online = 'F' WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(update_query, (user_id,))
            conn.commit()
            logger.log(logger_source, f"User {user_id} logged out (set to offline).")
    except Exception as e:
        logger.log(logger_source, f"Error logging out user {user_id}: {e}")

def change_password(id: str, old_password: str, new_password: str) -> bool:
    fetch_query = "SELECT password FROM users WHERE identifier = ?"
    update_query = "UPDATE users SET password = ? WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(fetch_query, (id,))
            row = cur.fetchone()

            if row is None:
                logger.log(logger_source, f"Password change failed: Id '{id}' not found.")
                return False

            stored_password = row[0]

            if old_password == stored_password:
                cur.execute(update_query, (new_password, id))
                conn.commit()
                logger.log(logger_source, f"Password for user '{id}' updated successfully.")
                return True
            else:
                logger.log(logger_source, f"Password change failed: Incorrect old password for '{id}'.")
                return False
                
    except Exception as e:
        logger.log(logger_source, f"Database error during password change: {e}")
        return False

def get_user_data(user_id: str) -> str:
    fetch_query = "SELECT email, username FROM users WHERE identifier = ?"

    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(fetch_query, (user_id,))
            row = cur.fetchone()

            if row:
                user_data_list = [row[0], row[1]]
                return json.dumps(user_data_list)
            else:
                logger.log(logger_source, f"User data fetch failed: ID '{user_id}' not found.")
                return None

    except Exception as e:
        logger.log(logger_source, f"Database error during user data fetch: {e}")
        return None


"""
 --------------- FRIENDS AND FRIEND REQUESTS ---------------
"""


def get_friends_list(user_id: str):
    #Returns a JSON string: a list of {"identifier": ..., "username": ...}
    
    check_query = "SELECT 1 FROM users WHERE identifier = ?"
    fetch_query = """
        SELECT u.identifier, u.username
        FROM friends f
        JOIN users u ON u.identifier = f.friend_id
        WHERE f.user_id = ?
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(check_query, (user_id,))
            if cur.fetchone() is None:
                logger.log(logger_source, f"Friends list fetch failed: ID '{user_id}' not found.")
                return None

            cur.execute(fetch_query, (user_id,))
            rows = cur.fetchall()
            friends = [{"id": r[0], "name": r[1]} for r in rows]
            return json.dumps(friends)

    except Exception as e:
        logger.log(logger_source, f"Database error during friends list fetch: {e}")
        return None

def get_friend_requests(user_id: str):
    """
    Returns a JSON string: a list of {"identifier": ..., "username": ...}
    objects, one per pending incoming request (i.e. sent TO user_id).
    Returns None if user_id doesn't exist, "[]" if there are none pending.
    """
    check_query = "SELECT 1 FROM users WHERE identifier = ?"
    fetch_query = """
        SELECT u.identifier, u.username
        FROM friend_requests fr
        JOIN users u ON u.identifier = fr.sender_id
        WHERE fr.receiver_id = ?
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(check_query, (user_id,))
            if cur.fetchone() is None:
                logger.log(logger_source, f"Friend requests list fetch failed: ID '{user_id}' not found.")
                return None

            cur.execute(fetch_query, (user_id,))
            rows = cur.fetchall()
            requests = [{"id": r[0], "name": r[1]} for r in rows]
            return json.dumps(requests)

    except Exception as e:
        logger.log(logger_source, f"Database error during friend requests fetch: {e}")
        return None

def add_friend_request(sender_id: str, receiver_id: str) -> bool:
    if sender_id == receiver_id:
        logger.log(logger_source, "Failed: cannot send a friend request to yourself.")
        return False

    check_query = "SELECT 1 FROM users WHERE identifier = ?"
    insert_query = """
        INSERT OR IGNORE INTO friend_requests (sender_id, receiver_id)
        VALUES (?, ?)
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(check_query, (receiver_id,))
            if cur.fetchone() is None:
                logger.log(logger_source, f"Failed: Id '{receiver_id}' not found.")
                return False

            cur.execute(insert_query, (sender_id, receiver_id))
            conn.commit()
            logger.log(logger_source, "Added friend request successfully.")
            return True

    except Exception as e:
        logger.log(logger_source, f"Database error during friend request insert: {e}")
        return False

def accept_friend_request(user_id: str, sender_id: str) -> bool:
    delete_request_query = """
        DELETE FROM friend_requests
        WHERE sender_id = ? AND receiver_id = ?
    """
    insert_friend_query = """
        INSERT OR IGNORE INTO friends (user_id, friend_id)
        VALUES (?, ?)
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(delete_request_query, (sender_id, user_id))

            # Friendship goes both ways, so a row is written for each direction.
            cur.execute(insert_friend_query, (user_id, sender_id))
            cur.execute(insert_friend_query, (sender_id, user_id))

            conn.commit()
            logger.log(logger_source, "Accepted friend request successfully.")
            return True

    except Exception as e:
        logger.log(logger_source, f"Database error during friend request accept: {e}")
        return False

def decline_friend_request(user_id: str, sender_id: str) -> bool:
    delete_query = """
        DELETE FROM friend_requests
        WHERE sender_id = ? AND receiver_id = ?
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(delete_query, (sender_id, user_id))
            conn.commit()

            if cur.rowcount == 0:
                logger.log(logger_source, f"No pending friend request from '{sender_id}' to '{user_id}'.")
                return False

            logger.log(logger_source, "Removed friend request successfully.")
            return True

    except Exception as e:
        logger.log(logger_source, f"Database error during friend request decline: {e}")
        return False

def remove_friend(user_id: str, friend_id: str) -> bool:
    delete_query = """
        DELETE FROM friends
        WHERE (user_id = ? AND friend_id = ?)
           OR (user_id = ? AND friend_id = ?)
    """
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(delete_query, (user_id, friend_id, friend_id, user_id))
            conn.commit()

            if cur.rowcount == 0:
                logger.log(logger_source, f"'{friend_id}' was not a friend of '{user_id}'.")
                return False

            logger.log(logger_source, "Removed friend successfully.")
            return True

    except Exception as e:
        logger.log(logger_source, f"Database error during friend removal: {e}")
        return False