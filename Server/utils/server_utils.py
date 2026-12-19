import json
from threading import Lock
import socket
from database import users
from utils.DataSaver import DataSaver
from my_cryptography.cryptography import CryptoHandler

BASE_PROTOCOL = "LNP"

#server sends:

# server statuses:
OK = "OK"
BAD_REQUEST = "BAD_REQUEST"
UNAUTHORIZED = "UNAUTHORIZED"
FORBIDDEN = "FORBIDDEN"
NOT_FOUND = "NOT_FOUND"
CONFLICT = "CONFLICT"
ERROR = "ERROR"

C_ALLOWED = "400"
C_NOT_ALLOWED = "401"
C_PASSIVE = "402"
C_P_TEXT = "410"

#client sends(server receives):

C_CONNECTION = "101"
C_NEW_USER = "102"
C_WATCHDOG = "900"
ACTION_ALLOWED = BASE_PROTOCOL + "\n" + C_ALLOWED + "\n"
ACTION_NOT_ALLOWED = BASE_PROTOCOL + "\n" + C_NOT_ALLOWED + "\n"
PASSIVE_MESSAGE = BASE_PROTOCOL + "\n" + C_PASSIVE + "\n"

class ServerUtils:
    @staticmethod
    def construct_message(msg_type: str, req_id: str, status: str, data: dict) -> dict:
        return {
            "version" : 1,
            "msg_type" : msg_type,
            "status": status,
            "req_id": req_id,
            "data": data
        }

    @staticmethod
    def send_passive_message(cryptos, connected_users, message: str, user_id: str) -> None:
        if user_id not in connected_users.get_all():
            return
        soc = connected_users.find(user_id)
        if not soc:
            return
        crypto : CryptoHandler = cryptos.get(soc)
        if not crypto:
            return
        try:
            soc.send(crypto.encrypt_with_symmetric_key(message.encode()))
        except Exception:
            pass

    @staticmethod
    def construct_passive_message(code : int, data):
        return PASSIVE_MESSAGE + code + "\n" + json.dumps([data])

