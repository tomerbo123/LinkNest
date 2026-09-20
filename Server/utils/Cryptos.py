import socket
from threading import Lock
from my_cryptography.cryptography import CryptoHandler

class Cryptos:
    def __init__(self):
        # {client socket : CryptoHandler} so it will be easy to access a clients crypto file (which has the symmetric key).
        self.cryptos : dict[socket.socket, CryptoHandler] = {}
        self.mutex = Lock()

    def add(self, client : socket.socket, crypto : CryptoHandler) -> bool:
        with self.mutex:
            self.cryptos[client] = crypto
        return True

    def delete(self, client : socket.socket) -> CryptoHandler:
        with self.mutex:
            if client in self.cryptos:
                return self.cryptos.pop(client)

    def get(self, client):
        with self.mutex:
            return self.cryptos[client]