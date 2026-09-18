import sqlite3
import random
import string
import json
import os
from logs import logger

logger_source = "GROUPS-D"

DB_DIR = os.getenv("databases_base_dir")
DB_FILE = os.path.join(DB_DIR, "groups.db")

def get_db_connection():
    if not os.path.exists(DB_DIR):
        os.makedirs(DB_DIR)
    return sqlite3.connect(DB_FILE)

def setup_table():
    create_table_query = """
    CREATE TABLE IF NOT EXISTS groups (
        identifier TEXT PRIMARY KEY,
        groupname TEXT NOT NULL,
        owner TEXT NOT NULL,
        members TEXT DEFAULT '[]',
        text_chats TEXT DEFAULT '[]',
        voice_chats TEXT DEFAULT '[]'
    );
    """
    
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(create_table_query)
            conn.commit()
            print(f"Table 'groups' successfully created in {DB_FILE}")
            logger.log(f"Table 'groups' successfully created in {DB_FILE}")
    except Exception as e:
        logger.error(logger_source, f"Database error during setup: {e}")

def generate_identifier(prefix: str = "g-") -> str:
    characters = string.ascii_letters + string.digits + "!@#$%^&*-_=+"
    return prefix + ''.join(random.choices(characters, k=10))

def add_new_group(owner: str, groupname: str):
    group_id = generate_identifier("g-")
    
    default_text_channel = {"id": generate_identifier("tc-"), "name": "general"}
    default_voice_channel = {"id": generate_identifier("vc-"), "name": "general"}

    members_json = json.dumps([owner])
    text_chats_json = json.dumps([default_text_channel])
    voice_chats_json = json.dumps([default_voice_channel])

    insert_query = """
    INSERT INTO groups (identifier, groupname, owner, members, text_chats, voice_chats)
    VALUES (?, ?, ?, ?, ?, ?)
    """
    
    try:
        with get_db_connection() as conn:
            cur = conn.cursor()
            cur.execute(insert_query, (
                group_id, 
                groupname, 
                owner, 
                members_json,
                text_chats_json,
                voice_chats_json
            ))
            conn.commit()
            logger.log(logger_source, f"Group '{groupname}' created successfully with identifier: {group_id}")
    except sqlite3.IntegrityError:
        logger.error(logger_source, f"Integrity Error: A group with this identifier already exists (Collision).")
    except Exception as e:
        logger.error(logger_source, f"An error occurred while creating group: {e}")