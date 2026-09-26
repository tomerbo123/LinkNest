import json
from threading import Lock
import socket
from utils.Cryptos import Cryptos
from utils.ConnectedUsers import ConnectedUsers
from database import users

class Constants:
    BASE_PROTOCOL = "LNP"

    #server sends:

    C_ALLOWED = "400"
    C_NOT_ALLOWED = "401"

    C_P_RECEIVED_FRIEND_REQUEST = "402"
    C_P_GOT_REMOVED_AS_FRIEND = "403"

    C_P_RECIEVED_MESSAGE = "500"


    #client sends(server receives):
    C_CONNECTION = "101"
    C_NEW_USER = "102"
    C_WATCHDOG = "900"


    ACTION_ALLOWED = BASE_PROTOCOL + "\n" + C_ALLOWED + "\n"
    ACTION_NOT_ALLOWED = BASE_PROTOCOL + "\n" + C_NOT_ALLOWED + "\n"

class ServerUtils:
    def send_passive_message_to_all(self, client : socket.socket, cryptos : Cryptos, connected_users : ConnectedUsers, message : str, to_who):
        lst : list= json.loads(to_who)
        for constructed in lst:
            identifier = constructed.split()[0]
            if identifier in connected_users.get_all():
                soc = connected_users.find(identifier)
                crypto = cryptos.get(soc)
                soc.send(crypto.encrypt(message.encode()))

