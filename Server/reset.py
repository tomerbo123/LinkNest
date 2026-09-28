from dotenv import load_dotenv
load_dotenv()

from database import users, groups, calls, chats

calls.setup_table()
users.setup_table()
groups.setup_table()
chats.setup_table()