class InvalidProtocolError(Exception):
    def __init__(self, message="Invalid Protocol Used"):
        self.message = message
        super().__init__(self.message)

class InvalidStructureOfProtocolError(Exception):
    def __init__(self, message="Invalid Data Structure"):
        self.message = message
        super().__init__(self.message)

class BuggedPythonReceiving(Exception):
    def __init__(self, message = "Python Received No Data From Closed Client"):
        self.message = message
        super().__init__(self.message)

class UnableToDecryptData(Exception):
    def __init__(self, message = "Failed in decrypting the data"):
        self.message = message
        super().__init__(self.message)

class UnableToEncryptData(Exception):
    def __init__(self, message = "Failed in encrypting the data"):
        self.message = message
        super().__init__(self.message)

class UnableToCreateCallServer(Exception):
    def __init__(self, message = "Failed to start a call because there aren't any available ports"):
        self.message = message
        super().__init__(self.message)