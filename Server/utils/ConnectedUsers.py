import socket
from threading import Lock

class ConnectedUsers:
    def __init__(self):
        # {identifier : (client, addr)} so a string to a tuple.
        self.connected_users : dict[str, tuple[socket.socket, tuple]]
        self.mutex = Lock()

    def add(self, identifier : str, client_data : tuple[socket.socket, tuple]) -> bool:
        with self.mutex:
            self.connected_users[identifier] = client_data
        return True

    def delete(self, identifier : str) -> tuple:
        with self.mutex:
            r = self.connected_users.pop(identifier)
        return r

    def get(self, identifier : str) -> tuple:
        with self.mutex:
            r = self.connected_users[identifier]
        return r