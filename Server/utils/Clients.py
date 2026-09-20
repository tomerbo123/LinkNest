import socket
from threading import Lock

class Clients:
    def __init__(self):
        self.clients : list[socket.socket] = []
        self.mutex = Lock()

    def add(self, client : socket.socket) -> None:
        with self.mutex:
            self.clients.append(client)
    
    def delete(self, client : socket.socket):
        with self.mutex:
            if client in self.clients:
                self.clients.remove(client)
            else:
                return False