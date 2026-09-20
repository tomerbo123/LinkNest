import json
from threading import Lock
import socket

class Constants:
    BASE_PROTOCOL = "LNP"

    C_ALLOWED = "400"
    C_NOT_ALLOWED = "401"

    C_CONNECTION = "101"
    C_NEW_USER = "102"
    C_WATCHDOG = "900"

    ACTION_ALLOWED = BASE_PROTOCOL + "\n" + C_ALLOWED + "\n" + json.dumps(["action allowed"])
    ACTION_NOT_ALLOWED = BASE_PROTOCOL + "\n" + C_NOT_ALLOWED + "\n" + json.dumps(["action not allowed"])

class ServerUtils:
    def get_client_by_identifier(self, identifier : str, connected_users : dict, mutex : Lock) -> tuple:
        with mutex:
            for id, client_tuple in connected_users.items():
                if id == identifier: 
                    return client_tuple
        return None
                    
    def get_crypto_by_client(self, client :  socket.socket, cryptos : dict, mutex : Lock):
        with mutex:
            for client_, crypto in cryptos.items():
                if client_ == client:
                    return crypto
        return None