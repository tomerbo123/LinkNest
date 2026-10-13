import socket
import os
from logs import logger
from database import calls
from utils.ConnectedUsers import ConnectedUsers, ConnectedUsersIterator

from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend
from cryptography.hazmat.primitives import padding


CONNECTION = 0X01
#(CONNECTION + IDENTIFIER)16 BYTES
DISCONNECTION = 0X02
#(DISCONNECTION + IDENTIFIER)16 BYTES
AUDIO = 0X03
#(AUDIO + IDENTIFIER)16 BYTES + (audio data) the rest of the 640 message
VIDEO = 0X04
#(VIDEO + IDENTIFIER)16 BYTES + (image data) the rest of the 640 message
IMAGESTART = 0x05
#(IMAGESTART + IDENTIFIER)16 BYTES + (AMOUNT OF SENDINGS FOR THE FULL PICTURE)4 BYTES
ALREADYCONNECTED = 0x06
#(ALREADYCONNECTED + IDENTIFIER)16 BYTES
STOPPEDCAMERA = 0x07
#(STOPPEDCAMERA + IDENTIFIER)16 BYTES
KEEPALIVE = 0x08
#(KEEPALIVE + IDENTIFIER)16 BYTES


class CallServer:
    def __init__(self):
        self.port : int = calls.generate_available_port()
        self.connected_users = ConnectedUsers[tuple[str : int]]()

        self.udp_soc = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        self.udp_soc.bind(('', self.port))
        self.udp_soc.settimeout(7.0)

        self.symmetric_key = os.urandom(32)

    def get_port(self):
        return self.port

    def get_symmetric_key(self):
        return self.symmetric_key

    def start_listening(self):
        running = True
        while running:
            encrypted, addr = self.udp_soc.recvfrom(672)
            for cur, id in self.connected_users:
                if addr == id:
                    continue
                try:
                    self.udp_soc.sendto(encrypted, cur)
                except:
                    self.connected_users.delete(cur)
                    for s, _ in self.connected_users:
                        message = self.encrypt_with_symmetric_key(bytes(DISCONNECTION) + id.encode() + b'\x00' * (640 - 1 - len(id))) #manual padding
                        self.udp_soc.sendto(message, s)

    def server_handler(self):
        pass
    #this is to check for connectrion and disconnection mainly so the server will know to remove and insert users to the object.

    #the functions to encrypt and decrypt the messages:
    #iv to keep the messages without a pattern and padding.
    def encrypt_with_symmetric_key(self, data: bytes) -> bytes:
        iv = os.urandom(16)
        padder = padding.PKCS7(128).padder()
        padded_data = padder.update(data) + padder.finalize()

        cipher = Cipher(algorithms.AES(self.symmetric_key), modes.CBC(iv), backend=default_backend())
        encryptor = cipher.encryptor()
        encrypted = encryptor.update(padded_data) + encryptor.finalize()
        return iv + encrypted

    def decrypt_with_symmetric_key(self, encrypted_data: bytes) -> bytes:
        iv = encrypted_data[:16]
        ciphertext = encrypted_data[16:]

        cipher = Cipher(algorithms.AES(self.symmetric_key), modes.CBC(iv), backend=default_backend())
        decryptor = cipher.decryptor()
        padded_plaintext = decryptor.update(ciphertext) + decryptor.finalize()

        unpadder = padding.PKCS7(128).unpadder()
        return unpadder.update(padded_plaintext) + unpadder.finalize()