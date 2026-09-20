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
    """Generates a random 10-character string (letters, numbers, signs)."""
    characters = string.ascii_letters + string.digits + "!@#$%^&*-_=+"
    return ''.join(random.choices(characters, k=10))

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

def login_user(email: str, password: str) -> tuple:
    fetch_query = """
    SELECT identifier, password 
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
                return False, None
                
            user_id, stored_password = row
            
            if password == stored_password:
                cur.execute(update_status_query, (user_id,))
                conn.commit()
                
                logger.log(logger_source, f"Email '{email}' logged in successfully.")
                return True, user_id
            else:
                logger.log(logger_source, f"Login failed: Incorrect password for '{email}'.")
                return False, None
                
    except Exception as e:
        logger.log(logger_source, f"Database error during login: {e}")
        return False, None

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