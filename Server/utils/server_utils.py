import json
from threading import Lock
import socket

class Constants:
    BASE_PROTOCOL = "LNP\n"
    ACTION_ALLOWED = BASE_PROTOCOL + "400" + json.dumps(["action allowed"])
    ACTION_NOT_ALLOWED = BASE_PROTOCOL + "401" + json.dumps(["action not allowed"])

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