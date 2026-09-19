import socket
from threading import Thread, Lock
import traceback
from dotenv import load_dotenv

load_dotenv()

import logs.logger as logger
from utils import client_utils, custom_errors
from utils.server_utils import Constants, ServerUtils
from my_cryptography.cryptography import CryptoHandler

handlers = {
            "310": client_utils.handle_disconnection,
            "500": client_utils.handle_starting_call,
            "600": client_utils.handle_adding_friend_request,
            "601": client_utils.handle_accepting_friend,
            "602": client_utils.handle_not_accepting_friend,
            "603": client_utils.handle_removing_friend,
            "700": client_utils.handle_adding_message,
            "710": client_utils.handle_entering_chat,
            "800": client_utils.handle_creating_group,
            "802": client_utils.handle_joining_group,
            "804": client_utils.handle_entering_group,
            "806": client_utils.handle_joining_group_call,
            "808": client_utils.handle_sending_group_message,
            "810": client_utils.handle_leaving_group_call,
            "850": client_utils.handle_fetch_chats,
            "860": client_utils.handle_fetch_members,
            "870": client_utils.handle_exit_group,
            "880": client_utils.handle_remove_member,
        }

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

        # {identifier : (client, addr)} so a string to a tuple.
        self.connected_users : dict[str, tuple[socket.socket, tuple]]

        # [client sockets]
        self.clients : list[socket.socket]

        # {client socket : CryptoHandler} so it will be easy to access a clients crypto file (which has the symmetric key).
        self.cryptos : dict[socket.socket, CryptoHandler]
        
        self.mutex = Lock()

        logger.log(logger_source, "Finished setting up server - Server is listening")

        #set up the database handlers, preferably with AWS
    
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
            self.cryptos[client] = crypto
            logger.log(logger_source, f"Finished cryptography exchange with client: {addr}.")

            Thread(target = self.handle_client, args = (client, addr))
            logger.log(logger_source, f"Client {addr} was accepted.")
        except Exception as e:
            logger.critical(logger_source, error_message(e))


    def handle_client(self, client : socket.socket, addr : tuple):
        logger.log(logger_source, f"Established Communication with CLIENT {addr}")
        with self.mutex:
            self.clients.append(client)
        crashed = False
        connected = False
        connection_attempt = 0

        while not crashed:
            try:
                received = client.recv(1024)
                if not received:
                    raise custom_errors.BuggedPythonReceiving
                
                decrypted = self.cryptos[client].decrypt_with_symmetric_key(received).decode()
                logger.log(logger_source, f"Received message from CLIENT {addr}:  {decrypted}")
                splitted = decrypted.decode().split("\n")

                if splitted[0] != Constants.BASE_PROTOCOL:
                    raise custom_errors.InvalidProtocolError

                if not connected:
                    if splitted[1] != "200" and splitted[1] != "210":
                        message = Constants.ACTION_NOT_ALLOWED
                        connection_attempt += 1
                    else:
                        handler = handlers.get(splitted[1])
                        message = handler(splitted)
                else:
                    handler = handlers.get(splitted[1])
                    if not handler:
                        message = Constants.ACTION_NOT_ALLOWED
                    else:
                        message = handler(splitted)

                logger.log(logger_source, f"Sending back to client {addr}: {message}")
                encrypted = message.encode()
                client.send(self.cryptos[client].decrypt(encrypted))

            except Exception as e:
                crashed = True
                logger.critical(logger_source, f"Client {addr} disconnected during communication: {e}, Trace: {traceback.format_exc()}")
            
if __name__ == "__main__":
    server = Server()
    server.start_server()