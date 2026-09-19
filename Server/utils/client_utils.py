import socket
from threading import Thread, Lock
from database import users, groups, calls, chats
import custom_errors
from my_cryptography.cryptography import CryptoHandler
import json
import base64
from datetime import datetime

class ClientHandlers:
    def __init__(self, connected_users, cryptos, mutex):
        self.connected_users = connected_users
        self.cryptos = cryptos
        self.mutex = mutex

        #set the handlers
        self.handlers = {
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
            "880": self.handle_remove_member,
        }

    def get(self, code : str):
        return self.handlers.get(code)

    def handle_connection_request(self, splitted : list):
        pass

    def handle_disconnection(self, splitted : list):
        pass

    def handle_new_user(self, splitted : list):
        pass

    def handle_adding_friend_request(self, splitted : list):
        pass

    def handle_accepting_friend(self, splitted : list):
        pass

    def handle_not_accepting_friend(self, splitted : list):
        pass

    def handle_removing_friend(self, splitted : list):
        pass

    def handle_adding_message(self, splitted : list):
        pass

    def handle_entering_chat(self, splitted : list):
        pass

    def handle_starting_call(self, splitted : list):
        pass

    def handle_entering_group(self, splitted : list):
        pass

    def handle_joining_group(self, splitted : list):
        pass

    def handle_creating_group(self, splitted : list):
        pass

    def handle_joining_group_call(self, splitted : list):
        pass

    def handle_leaving_group_call(self, splitted : list):
        pass

    def handle_sending_group_message(self, splitted : list):
        pass

    def handle_fetch_chats(self, splitted : list):
        pass

    def handle_fetch_members(self, splitted : list):
        pass

    def handle_remove_member(self, splitted : list):
        pass

    def handle_exit_group(self, splitted : list):
        pass

    def handle_remove_member(self, splitted : list):
        pass