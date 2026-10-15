import json
from threading import Lock
import socket
from database import users
from utils.DataSaver import DataSaver
from my_cryptography.cryptography import CryptoHandler

class Constants:
    BASE_PROTOCOL = "LNP"

    #server sends:

    C_ALLOWED = "400"
    C_NOT_ALLOWED = "401"
    C_PASSIVE = "402"
    C_P_TEXT = "410"

    #client sends(server receives):
    C_CONNECTION = "101"
    C_NEW_USER = "102"
    C_WATCHDOG = "900"


    ACTION_ALLOWED = BASE_PROTOCOL + "\n" + C_ALLOWED + "\n"
    ACTION_NOT_ALLOWED = BASE_PROTOCOL + "\n" + C_NOT_ALLOWED + "\n"

    PASSIVE_MESSAGE = BASE_PROTOCOL + "\n" + C_PASSIVE + "\n"

class ServerUtils:

    @staticmethod
    def send_passive_message_to_all(client : socket.socket, cryptos : DataSaver[socket.socket, CryptoHandler], connected_users : DataSaver[socket.socket, str], message : str, to_who : list) -> None:
        for constructed in to_who:
            identifier = constructed.split()[0]
            if identifier in connected_users.get_all():
                soc = connected_users.find(identifier)
                crypto = cryptos.get(soc)
                soc.send(crypto.encrypt(message.encode()))

    @staticmethod
    def construct_passive_message(code : int, data):
        message = Constants.PASSIVE_MESSAGE + code + "\n" + json.dumps([data])

