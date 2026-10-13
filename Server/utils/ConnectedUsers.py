import socket
from threading import Lock


class ConnectedUsers[T]:
    def __init__(self):
        # {client : identifier}
        self.connected_users : dict[T, str] = {}
        self.mutex = Lock()
    def __init__(self):
        # {client : identifier}
        self.connected_users : dict[T, str] = {}
        self.mutex = Lock()

    def add(self, client : T, identifier : str) -> bool:
        with self.mutex:
            self.connected_users[client] = identifier
        return True

    def delete(self, client : T) -> str:
        with self.mutex:
            if client in self.connected_users:
                return self.connected_users.pop(client)

    def get(self, client : T) -> str:
        with self.mutex:
            return self.connected_users[client]

    def get_all(self) -> list:
        with self.mutex:
            return self.connected_users.values()

    def find(self, identifier) -> T:
        with self.mutex:
            return list(self.connected_users.keys())[list(self.connected_users.values()).index(identifier)]


class ConnectedUsersIterator[T]:
    def __init__(self, users : ConnectedUsers[T]):
        with users.mutex:
            self._items = list(users.connected_users.items())
        self.current = 0

    def __iter__(self):
        return self

    def __next__(self):
        if self.current >= len(self._items):
            raise StopIteration
        item = self._items[self.current]
        self.current += 1
        return item