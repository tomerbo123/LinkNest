import socket
from threading import Thread, Lock
import traceback
from dotenv import load_dotenv

load_dotenv()

import logs.logger as logger
from utils import client_utils, custom_errors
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

        # {user : (client, addr)} so a string to a tuple.
        self.connected_users = {}

        # [client sockets]
        self.clients = []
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

    def handle_connection(self, client, addr):
        #this function only accepts a CLIENT, not a user, we don't know the user yet
        try:
            """
            to do: VALIDATION!

            received = client.recv(1024)
            message = "LNP\n100"
            client.send(message.encode())
            """

            Thread(target = self.handle_client, args = (client, addr))
        except Exception as e:
            logger.critical(logger_source, error_message(e))

    def handle_client(self, client, addr):
        logger.log(logger_source, f"Established Communication with CLIENT {addr}")
        with self.mutex:
            self.clients.append(client)
            crashed = False

            #firstly we need to determine the user.

            while not crashed:
                try:
                    received = client.recv(1024)
                    if not received:
                        raise custom_errors.BuggedPythonReceiving
                    """
                    some code to decrypt, for now we just decode :)  :
                    """
                    splitted = received.decode().split("\n")
                    if splitted[0] != "LNP":
                        raise custom_errors.InvalidProtocolError

                except Exception as e:
                    crashed = True
                    logger.critical(logger_source, f"Client {addr} disconnected during communication: {e}, Trace: {traceback.format_exc()}")

            
if __name__ == "__main__":
    server = Server()
    server.start_server()