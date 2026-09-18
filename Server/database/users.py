import sqlite3
import random
import string
import json
import os

#TODO: switch all prints to log outputs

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
        print(f"Database error: {e}")

def generate_identifier() -> str:
    """Generates a random 10-character string (letters, numbers, signs)."""
    characters = string.ascii_letters + string.digits + "!@#$%^&*-_=+"
    return ''.join(random.choices(characters, k=10))

def add_new_user(email: str, username: str, password: str):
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
            print(f"User '{username}' created successfully with identifier: {user_id}")
    except sqlite3.IntegrityError:
        print("Error: A user with this email already exists.")
    except Exception as e:
        print(f"An error occurred: {e}")