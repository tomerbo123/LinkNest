import socket
from threading import Thread, Lock
import traceback
from dotenv import load_dotenv

load_dotenv()

import logs.logger as logger
import json

from utils import custom_errors
from utils.client_utils import ClientHandlers
from utils.server_utils import Constants, ServerUtils
from utils.Clients import Clients
from utils.ConnectedUsers import ConnectedUsers
from utils.Cryptos import Cryptos
from my_cryptography.cryptography import CryptoHandler

logger_source = "SERVER"

error_message = lambda e : f"An error occured while handling client: {e}"

class Server:
    def __init__(self):
        logger.set_up()

        #set up the sever on localhost with port 5555
        self.server = socket.socket()
        self.address = ('', 5555)
        self.server.bind(self.address)
        self.server.listen()

        # {client : identifier}
        self.connected_users = ConnectedUsers()

        # [client sockets]
        self.clients = Clients()

        # {client socket : CryptoHandler} so it will be easy to access a clients crypto file (which has the symmetric key).
        self.cryptos = Cryptos()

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


    def handle_client(self, client : socket.socket, addr : tuple):
        logger.log(logger_source, f"Established Communication with CLIENT {addr}")

        self.clients.add(client)

        crashed = False
        connected = False

        while not crashed:
            try:
                received = client.recv(1024)
                if not received:
                    raise custom_errors.BuggedPythonReceiving
                
                decrypted = self.cryptos.get(client).decrypt_with_symmetric_key(received).decode()
                logger.log(logger_source, f"Received message from CLIENT {addr}:  {decrypted}")

                splitted = decrypted.split("\n")

                if splitted[0] != Constants.BASE_PROTOCOL or len(splitted) != 3:
                    raise custom_errors.InvalidProtocolError

                if splitted[1] == Constants.C_WATCHDOG:
                    logger.log(logger_source, f"Received passive message from client: {addr}")
                    continue

                if not connected:
                    if splitted[1] != Constants.C_CONNECTION and splitted[1] != Constants.C_NEW_USER:
                        message = Constants.ACTION_NOT_ALLOWED + json.dumps([])
                    else:
                        handler = self.ch.get(splitted[1])
                        message = handler(splitted, client)
                        if message.startswith(Constants.ACTION_ALLOWED):
                            self.connected_users.add(client, json.loads(message.split("\n")[2])[0])     #this complex json.loads is the identifier part of the message.
                            connected = True
                else:
                    handler = self.ch.get(splitted[1])
                    if not handler:
                        message = Constants.ACTION_NOT_ALLOWED + json.dumps([])
                    else:
                        message = handler(splitted, client)

                logger.log(logger_source, f"Sending back to client {addr}: {message}")
                encrypted = message.encode()
                client.send(self.cryptos.get(client).encrypt_with_symmetric_key(encrypted))

            except Exception as e:
                crashed = True
                logger.critical(logger_source, f"Client {addr} disconnected during communication: {e}, Trace: {traceback.format_exc()}")

        self.ch.handle_disconnection()
        self.clients.delete(client)
        self.connected_users.delete(client)
        self.cryptos.delete(client)
        client.close()

        logger.warning(logger_source, f"Cleaned up connected client: {addr}")
            
if __name__ == "__main__":
    server = Server()
    server.start_server()