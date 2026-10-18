import socket
import os
from logs import logger
from database import calls
from utils.DataSaver import DataSaver, DataSaverIterator
import struct

from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend
from cryptography.hazmat.primitives import padding

import time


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

OPENER_SIZE = 24
DATA_SIZE = 640
PLAIN_SIZE = OPENER_SIZE + DATA_SIZE         # 664
IV_SIZE = 12                                 # GCM optimal IV
TAG_SIZE = 16                                # 128-bit authentication tag
PACKET_SIZE = PLAIN_SIZE + TAG_SIZE + IV_SIZE  # 692


class CallServer:
    def __init__(self, address : str, port : int, call_id : str):
        self.port: int = port
        self.call_id : str = call_id
        self.connected_users = DataSaver[tuple[str, int], str]()

        self.udp_soc = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        self.udp_soc.bind((address, self.port))
        self.udp_soc.settimeout(7.0)

        self.symmetric_key = os.urandom(32)
        self.last_activity_time = time.time()

    def get_port(self):
        return self.port

    def get_symmetric_key(self):
        return self.symmetric_key

    def start_listening(self):
        self.udp_soc.settimeout(1.0)
        self.last_activity_time = time.time()
        running = True

        while running:
            if time.time() - self.last_activity_time > 5.0:
                print(f"Call {self.call_id} timed out due to 5 seconds of inactivity.")
                running = False
                break

            try:
                encrypted, addr = self.udp_soc.recvfrom(PACKET_SIZE)
            except socket.timeout:
                continue
            except Exception:
                continue
            self.last_activity_time = time.time()
            
            try:
                decrypted_data = self.decrypt_with_symmetric_key(encrypted)
                should_broadcast = self.server_handler(decrypted_data, addr)
                if not should_broadcast:
                    continue
            except Exception:
                continue 

            disconnected_targets = []

            for cur, identifier in self.connected_users:
                if addr == cur:
                    continue
                try:
                    self.udp_soc.sendto(encrypted, cur)
                except Exception:
                    disconnected_targets.append((cur, identifier))
                    
            for cur, identifier in disconnected_targets:
                self.connected_users.delete(cur)
                calls.remove_call_participant(self.call_id, identifier)
                
                id_bytes = identifier.encode('ascii')[:15]
                padded_id = id_bytes.ljust(15, b'\x00')
                
                header = struct.pack('>B 15s q', DISCONNECTION, padded_id, 0)
                empty_data = b'\x00' * DATA_SIZE

                try:
                    message = self.encrypt_with_symmetric_key(header + empty_data)
                    for s, _ in self.connected_users:
                        try:
                            self.udp_soc.sendto(message, s)
                        except Exception:
                            pass
                except Exception:
                    pass
                
        self.udp_soc.close()
        calls.end_call(self.call_id)

    def server_handler(self, decrypted_data: bytes, addr: tuple[str, int]) -> bool:
        if len(decrypted_data) < OPENER_SIZE:
            return False

        opcode = decrypted_data[0]
        raw_id = decrypted_data[1:16]
        identifier = raw_id.replace(b'\x00', b'').decode('ascii', errors='ignore')

        self.last_activity_time = time.time()

        match opcode:
            case 0x01:  # CONNECTION
                # Check if this user ID is already connected from another UDP address
                if identifier in self.connected_users.get_all():
                    existing_addr = self.connected_users.find(identifier)
                    if existing_addr != addr:
                        id_bytes = identifier.encode('ascii')[:15].ljust(15, b'\x00')
                        header = struct.pack('>B 15s q', ALREADYCONNECTED, id_bytes, 0)
                        msg = self.encrypt_with_symmetric_key(header + (b'\x00' * DATA_SIZE))
                        self.udp_soc.sendto(msg, addr)
                        return False

                self.connected_users.add(addr, identifier)
                calls.add_call_participant(self.call_id, identifier)
                return True
                
            case 0x02:  # DISCONNECTION
                self.connected_users.delete(addr)
                calls.remove_call_participant(self.call_id, identifier)
                return True
                
            case 0x03 | 0x04 | 0x07:  # AUDIO, VIDEO, STOPPEDCAMERA
                return True
                
            case 0x05:  # IMAGESTART
                amount_of_sendings = struct.unpack('>I', decrypted_data[24:28])[0]
                return True
                
            case 0x06 | 0x08:  # ALREADYCONNECTED, KEEPALIVE
                return False
                
            case _:
                print(f"Unknown opcode received: {hex(opcode)}")
                return False

    def encrypt_with_symmetric_key(self, data: bytes) -> bytes:
        iv = os.urandom(IV_SIZE)
        
        cipher = Cipher(algorithms.AES(self.symmetric_key), modes.GCM(iv), backend=default_backend())
        encryptor = cipher.encryptor()
        ciphertext = encryptor.update(data) + encryptor.finalize()
        
        return ciphertext + encryptor.tag + iv

    def decrypt_with_symmetric_key(self, encrypted_data: bytes) -> bytes:
        if len(encrypted_data) != PACKET_SIZE:
            raise ValueError(f"Expected packet size {PACKET_SIZE}, got {len(encrypted_data)}")

        iv = encrypted_data[-IV_SIZE:]
        tag = encrypted_data[-IV_SIZE - TAG_SIZE : -IV_SIZE]
        ciphertext = encrypted_data[: -IV_SIZE - TAG_SIZE]

        cipher = Cipher(algorithms.AES(self.symmetric_key), modes.GCM(iv, tag), backend=default_backend())
        decryptor = cipher.decryptor()

        return decryptor.update(ciphertext) + decryptor.finalize()