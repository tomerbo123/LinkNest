import socket
from threading import Lock


class DataSaver[A, B]:
    def __init__(self):
        # {client : identifier}
        self.data : dict[A, B] = {}
        self.mutex = Lock()

    def add(self, client : A, identifier : B) -> bool:
        with self.mutex:
            self.data[client] = identifier
        return True

    def delete(self, client : A) -> B:
        with self.mutex:
            if client in self.data:
                return self.data.pop(client)

    def get(self, client : A) -> B:
        with self.mutex:
            return self.data[client]

    def get_all(self) -> list:
        with self.mutex:
            return self.data.values()

    def find(self, identifier) -> A:
        with self.mutex:
            return list(self.data.keys())[list(self.data.values()).index(identifier)]

    def __iter__(self):
        return DataSaverIterator[A, B](self)


class DataSaverIterator[A, B]:
    def __init__(self, data : DataSaver[A, B]):
        with data.mutex:
            self._items = list(data.data.items())
        self.current = 0

    def __iter__(self):
        return self

    def __next__(self):
        if self.current >= len(self._items):
            raise StopIteration
        item = self._items[self.current]
        self.current += 1
        return item