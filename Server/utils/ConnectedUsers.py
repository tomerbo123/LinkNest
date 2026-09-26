import socket
from threading import Lock

class ConnectedUsers:
    def __init__(self):
        # {client : identifier}
        self.connected_users : dict[socket.socket, str] = {}
        self.mutex = Lock()

    def add(self, client : socket.socket, identifier : str) -> bool:
        with self.mutex:
            self.connected_users[client] = identifier
        return True

    def delete(self, client : socket.socket) -> str:
        with self.mutex:
            if client in self.connected_users:
                return self.connected_users.pop(client)

    def get(self, client : socket.socket) -> str:
        with self.mutex:
            return self.connected_users[client]

    def get_all(self) -> list:
        with self.mutex:
            return self.connected_users.values()

    def find(self, identifier) -> socket.socket:
        with self.mutex:
            return list(self.connected_users.keys())[list(self.connected_users.values()).index(identifier)]
