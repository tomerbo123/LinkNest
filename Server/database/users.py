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
    return sqlite3.connect(DB_FILE)

def setup_table():
    create_table_query = """
    CREATE TABLE IF NOT EXISTS users (
        identifier TEXT PRIMARY KEY,
        email TEXT UNIQUE NOT NULL,
        username TEXT NOT NULL,
        password TEXT NOT NULL,
        online TEXT CHECK (online IN ('F', 'T')) DEFAULT 'F',
        friends TEXT DEFAULT '[]',
        friendRequests TEXT DEFAULT '[]', 
        groups TEXT DEFAULT '[]'
    );
    """
    
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(create_table_query)
            conn.commit()
            print(f"Table 'users' successfully created in {DB_FILE}")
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
    INSERT INTO users (identifier, email, username, password, online, friends, groups)
    VALUES (?, ?, ?, ?, ?, ?, ?)
    """
    
    friends_json = json.dumps([])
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
                friends_json, 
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


def get_friends_list(user_id : str):
    fetch_query = "SELECT friends FROM users WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(fetch_query, (user_id,))
            row = cur.fetchone()

            if row:
                friends_data = row[0]
                if not friends_data:
                    return "[]"
                return friends_data
            else:
                logger.log(logger_source, f"Friends list fetch failed: ID '{user_id}' not found.")
                return None

    except Exception as e:
        logger.log(logger_source, f"Database error during user data fetch: {e}")
        return None

def get_friend_requests(user_id : str):
    fetch_query = "SELECT friendRequests FROM users WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(fetch_query, (user_id,))
            row = cur.fetchone()

            if row:
                friends_data = row[0]
                if not friends_data:
                    return "[]"
                return friends_data
            else:
                logger.log(logger_source, f"Friend requests list fetch failed: ID '{user_id}' not found.")
                return None

    except Exception as e:
        logger.log(logger_source, f"Database error during user data fetch: {e}")
        return None

def add_friend_request(user_constructed : str, friend_id : str):
    fetch_query = "SELECT friendRequests FROM users WHERE identifier = ?"
    update_query = "UPDATE users SET friendRequests = ? WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(fetch_query, (friend_id,))
            row = cur.fetchone()

            if row is None:
                logger.log(logger_source, f"Failed: Id '{friend_id}' not found.")
                return False
            
            requests = json.loads(row[0])
            requests.append(user_constructed)
            requests = json.dumps(requests)

            cur.execute(update_query, (requests, friend_id))
            conn.commit()
            logger.log(logger_source, f"Added friend request successfully.")
            return True
                
    except Exception as e:
        logger.log(logger_source, f"Database error during password change: {e}")
        return False

def remove_friend_request(user_id : str, friend_constructed : str):
    fetch_query = "SELECT friendRequests FROM users WHERE identifier = ?"
    update_query = "UPDATE friendRequests SET friendRequests = ? WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(fetch_query, (user_id,))
            row = cur.fetchone()

            if row is None:
                logger.log(logger_source, f"Failed: Id '{user_id}' not found.")
                return False
            
            requests = json.loads(row[0])
            requests.remove(friend_constructed)
            requests = json.dumps(requests)

            cur.execute(update_query, (requests, user_id))
            conn.commit()
            logger.log(logger_source, f"Added friend request successfully.")
            return True
                
    except Exception as e:
        logger.log(logger_source, f"Database error during password change: {e}")
        return False

def add_friend(user_id : str, friend_constructed : str):
    remove_friend_request(user_id, friend_constructed)

    fetch_query = "SELECT friends FROM users WHERE identifier = ?"
    update_query = "UPDATE friends SET friends = ? WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(fetch_query, (user_id,))
            row = cur.fetchone()

            if row is None:
                logger.log(logger_source, f"Failed: Id '{user_id}' not found.")
                return False
            
            friends = json.loads(row[0])
            friends.append(friend_constructed)
            friends = json.dumps(friends)

            cur.execute(update_query, (friends, user_id))
            conn.commit()
            logger.log(logger_source, f"Added friend successfully.")
            return True
                
    except Exception as e:
        logger.log(logger_source, f"Database error during password change: {e}")
        return False

def remove_friend(user_id : str, friend_constructed : str):
    fetch_query = "SELECT friends FROM users WHERE identifier = ?"
    update_query = "UPDATE friends SET friends = ? WHERE identifier = ?"
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()

            cur.execute(fetch_query, (user_id,))
            row = cur.fetchone()

            if row is None:
                logger.log(logger_source, f"Failed: Id '{user_id}' not found.")
                return False
            
            friends = json.loads(row[0])
            friends.remove(friend_constructed)
            friends = json.dumps(friends)

            cur.execute(update_query, (friends, user_id))
            conn.commit()
            logger.log(logger_source, f"Added friend successfully.")
            return True
                
    except Exception as e:
        logger.log(logger_source, f"Database error during password change: {e}")
        return False

def construct_friend(f_id : str, f_name : str):
    return f_name + "   " + f_id