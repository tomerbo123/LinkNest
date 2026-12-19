import socket
from threading import Thread
import struct
import traceback
from dotenv import load_dotenv

load_dotenv()

import logs.logger as logger
import json

from utils import custom_errors
from utils.client_utils import ClientHandlers
from utils.server_utils import Constants, ServerUtils
from utils.DataSaver import DataSaver
from my_cryptography.cryptography import CryptoHandler

logger_source = "SERVER"

error_message = lambda e : f"An error occured while handling client: {e}"
UNAUTHENTICATED_TYPES = {"LOGIN_REQUEST", "REGISTER_REQUEST"}
UNAUTHORIZED = "UNAUTHORIZED"
MAX_PAYLOAD_SIZE = 10 * 1024 * 1024

class Server:
    def __init__(self):
        logger.set_up()

        #set up the sever on localhost with port 5555
        self.server = socket.socket()
        self.address = ('', 5555)
        self.server.bind(self.address)
        self.server.listen()

        # {client : identifier}
        self.connected_users = DataSaver[socket.socket, str]()

        # {client socket : CryptoHandler} so it will be easy to access a clients crypto file (which has the symmetric key).
        self.cryptos = DataSaver[socket.socket, CryptoHandler]()

        #set the client handlers object
        self.ch = ClientHandlers(self.connected_users, self.cryptos)

        logger.log(logger_source, "Finished setting up server - Server is listening")

    def start_server(self):
        while True:
            try:
                client, addr = self.server.accept()
                logger.log(logger_source, f"Connection Request from client {addr}: Validating...")
                Thread(target=self.handle_connection, args=(client, addr)).start()
            except Exception as e:
                logger.critical(logger_source, error_message(e))

    def handle_connection(self, client : socket.socket, addr : tuple):
        #this function only accepts a CLIENT, not a user, we don't know the user yet
        crypto = CryptoHandler()
        public_key = crypto.get_public_key_bytes()
        try:
            #handle the cryptography exchange.
            client.send(public_key)
            encrypted_key = client.recv(1024)
            crypto.set_symmetric_key(crypto.decrypt(encrypted_key))
            self.cryptos.add(client, crypto)
            logger.log(logger_source, f"Finished cryptography exchange with client: {addr}.")

            Thread(target = self.handle_client, args = (client, addr)).start()
            logger.log(logger_source, f"Client {addr} was accepted.")
        except Exception as e:
            logger.critical(logger_source, error_message(e))

    def recv_exact(self, client: socket.socket, n: int):
        buf = bytearray()
        while len(buf) < n:
            chunk = client.recv(n - len(buf))
            if not chunk:
                raise ConnectionError("Client disconnected unexpectedly")
            buf.extend(chunk)
        return bytes(buf)

    def recv_envelope(self, client: socket.socket) -> dict:
        length_bytes = self.recv_exact(client, 4)
        payload_len = struct.unpack(">I", length_bytes)[0]
        if payload_len == 0 or payload_len > MAX_PAYLOAD_SIZE:
            raise custom_errors.InvalidProtocolError(f"Invalid payload length: {payload_len}")
        
        encrypted = self.recv_exact(client, payload_len)
        decrypted = self.cryptos.get(client).decrypt_with_symmetric_key(encrypted)
        return json.loads(decrypted.decode())

    def send_envelope(self, client: socket.socket, envelope: dict):
        message = json.dumps(envelope).encode()
        encrypted = self.cryptos.get(client).encrypt_with_symmetric_key(message)
        header = struct.pack(">I", len(encrypted))
        client.sendall(header + encrypted)


    def handle_client(self, client : socket.socket, addr : tuple):
            logger.log(logger_source, f"Established Communication with CLIENT {addr}")
    
            crashed = False
            connected = False
    
            while not crashed:
                try:
                    envelope = self.recv_envelope(client)
                    msg_type = envelope.get("type")
                    req_id = envelope.get("req_id")
                    logger.log(logger_source, f"Received message from CLIENT {addr}:  {envelope}")

                    
                    if not msg_type:
                        raise custom_errors.InvalidProtocolError("Missing msg_type")
                    if not req_id:
                        raise custom_errors.InvalidProtocolError("Missing req_id")

                    if not connected and msg_type not in UNAUTHENTICATED_TYPES:
                        response =  ServerUtils.construct_message(
                            msg_type = f"{msg_type}_RESPONSE",
                            status = UNAUTHORIZED,
                            req_id = req_id,
                            data = {"reason" : "Authentication required"}
                        )
                    else:
                        handler = self.ch.get(msg_type)
                        if not handler:
                            response =  ServerUtils.construct_message(
                                msg_type = f"{msg_type}_RESPONSE",
                                status = UNAUTHORIZED,
                                req_id = req_id,
                                data = {"reason" : f"Unknown message type: {msg_type}"}
                            )
                        else:
                            response = handler(envelope, client)
                            if not connected and response.get("status") == "OK":
                                user_id = response["data"]["user_id"]
                                self.connected_users.add(client, user_id)
                                connected = True
    
                    logger.log(logger_source, f"Sending back to client {addr}: {response}")
                    self.send_envelope(client, response)
    
                except Exception as e:
                    crashed = True
                    logger.critical(logger_source, f"Client {addr} disconnected during communication: {e}, Trace: {traceback.format_exc()}")

            self.ch.handle_disconnection()
            self.connected_users.delete(client)
            self.cryptos.delete(client)
            client.close()
    
            logger.warning(logger_source, f"Cleaned up connected client: {addr}")

if __name__ == "__main__":
    server = Server()
    server.start_server()