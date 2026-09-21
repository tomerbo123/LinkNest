import socket
from threading import Thread, Lock
from database import users, groups, calls, chats
from my_cryptography.cryptography import CryptoHandler
import json
import base64
from datetime import datetime
from utils.server_utils import Constants
from utils.ConnectedUsers import ConnectedUsers
from utils.Cryptos import Cryptos

class ClientHandlers:
    def __init__(self, connected_users, cryptos):
        self.connected_users : ConnectedUsers = connected_users
        self.cryptos : Cryptos = cryptos

        #set the handlers
        self.handlers = {
            "101": self.handle_connection_request,
            "102": self.handle_new_user,
            "103": self.handle_get_user_data,
            "104": self.handle_change_password,
            "200": self.handle_fetch_friends,
            "310": self.handle_disconnection,
            "500": self.handle_starting_call,
            "600": self.handle_adding_friend_request,
            "601": self.handle_accepting_friend,
            "602": self.handle_not_accepting_friend,
            "603": self.handle_removing_friend,
            "700": self.handle_adding_message,
            "710": self.handle_entering_chat,
            "800": self.handle_creating_group,
            "802": self.handle_joining_group,
            "804": self.handle_entering_group,
            "806": self.handle_joining_group_call,
            "808": self.handle_sending_group_message,
            "810": self.handle_leaving_group_call,
            "850": self.handle_fetch_chats,
            "860": self.handle_fetch_members,
            "870": self.handle_exit_group,
        }

    def get(self, code : str):
        return self.handlers.get(code)

    #answer[1] is the id given from the server.
    def handle_connection_request(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        email = message[0]

        password = message[1]
        answer = users.login_user(email, password)
        print(answer)
        if not answer[0]:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([email, answer[2], answer[1]])

    def handle_new_user(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        email = message[0]
        user = message[1]
        password = message[2]

        answer = users.add_new_user(email, user, password)
        if not answer[0]:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([email, user, answer[1]])

    def handle_get_user_data(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

        answer = users.get_user_data(self.connected_users.get(client))
        return Constants.ACTION_ALLOWED + answer

    def handle_change_password(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        cur = message[0]
        new_pass = message[1]

        answer = users.change_password(self.connected_users.get(client), cur, new_pass)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])

    def handle_fetch_friends(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

        answer = users.get_friends_list(self.connected_users.get(client))
        if answer == None:
            return Constants.ACTION_NOT_ALLOWED
        return Constants.ACTION_ALLOWED + answer

    def handle_adding_friend_request(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        f_id = message[0]
        answer = users.add_friend_request(user_id = self.connected_users.get(client), friend_id = f_id)

        if not answer:
            return Constants.ACTION_NOT_ALLOWED
        return Constants.ACTION_ALLOWED

    def handle_accepting_friend(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        f_id = message[0]

        answer = users.add_friend(user_id = self.connected_users.get(client), friend_id = f_id)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED
        return Constants.ACTION_ALLOWED + json.dumps([f_id, self.connected_users.get(client)])

    def handle_removing_friend_request(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        f_id = message[0]
        answer = users.remove_friend_request(user_id = self.connected_users.get(client), friend_id = f_id)

        if not answer:
            return Constants.ACTION_NOT_ALLOWED
        return Constants.ACTION_ALLOWED
    
    def handle_removing_friend(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        f_id = message[0]

        answer = users.remove_friend(user_id = self.connected_users.get(client), friend_id = f_id)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED
        return Constants.ACTION_ALLOWED + json.dumps([f_id])

    def handle_adding_message(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_entering_chat(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_starting_call(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_entering_group(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_joining_group(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_creating_group(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_joining_group_call(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_leaving_group_call(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_sending_group_message(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        chat_id = message[0]

    def handle_fetch_chats(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        chat_id = message[0]

    def handle_fetch_members(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_remove_member(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_exit_group(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])

    def handle_disconnection(self):
        pass