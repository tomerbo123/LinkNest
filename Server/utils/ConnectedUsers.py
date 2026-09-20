import socket
from threading import Lock

class ConnectedUsers:
    def __init__(self):
        # {identifier : (client, addr)} so a string to a tuple.
        self.connected_users : dict[socket.socket, str] = {}
        self.mutex = Lock()

    def add(self, client : socket.socket, identifier : str) -> bool:
        with self.mutex:
            self.connected_users[client] = identifier
        return True

    def delete(self, client : str) -> str:
        with self.mutex:
            if client in self.connected_users:
                return self.connected_users.pop(client)

    def get(self, client : str) -> str:
        with self.mutex:
            return self.connected_users[client]
