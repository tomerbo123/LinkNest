import socket
from database import users, groups, calls, chats
from my_cryptography.cryptography import CryptoHandler
import json
import base64
from utils.server_utils import Constants, ServerUtils
from utils.DataSaver import DataSaver
from utils.CallServer import CallServer
import threading

class ClientHandlers:
    def __init__(self, connected_users, cryptos):
        self.connected_users :  DataSaver[socket.socket, str] = connected_users
        self.cryptos : DataSaver[socket.socket, CryptoHandler] = cryptos
        self.call_servers = DataSaver[str, CallServer]()

        #set the handlers
        self.handlers = {
            Constants.C_CONNECTION: self.handle_connection_request,
            Constants.C_NEW_USER: self.handle_new_user,
            "103": self.handle_get_user_data,
            "104": self.handle_change_password,
            "200": self.handle_fetch_friends,
            "201": self.handle_fetch_friend_requests,
            "202": self.handle_adding_friend_request,
            "203": self.handle_accepting_friend,
            "204": self.handle_removing_friend_request,
            "205": self.handle_removing_friend,
            "299": self.handle_get_conversation_id,
            "300": self.handle_fetch_chats,
            "301": self.handle_sending_message,
            "302": self.handle_set_muted,
            "500": self.handle_fetch_groups,
            "501": self.handle_creating_group,
            "502": self.handle_joining_group,
            "510": self.handle_group_data_request,
            "551": self.handle_create_channel,
            "552": self.handle_kick_member,
            "650": self.handle_fetch_udp_port,
            "651": self.handle_fetch_call_participants
        }

    def get(self, code : str):
        return self.handlers.get(code)

    """
    -------------- handling the connection of the user and user settings --------------
    """

    #answer[1] is the id given from the server.
    def handle_connection_request(self, splitted : list, client : socket.socket):
        message = json.loads(splitted[2])
        email = message[0]

        password = message[1]
        answer = users.login_user(email, password)
        if not answer[0]:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([email, answer[1], answer[2]])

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
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])

        answer = users.get_user_data(my_id)
        return Constants.ACTION_ALLOWED + answer

    def handle_change_password(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        cur = message[0]
        new_pass = message[1]

        answer = users.change_password(my_id, cur, new_pass)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])


    """
    -------------- handling friends and friend requests --------------
        NOTE: .._constructed is the way we save the friends and the requests.
    """


    def handle_fetch_friends(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])

        answer = users.get_friends_list(my_id)
        if answer == None:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + answer

    def handle_fetch_friend_requests(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])

        answer = users.get_friend_requests(my_id)
        if answer == None:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + answer

    def handle_adding_friend_request(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])

        f_id = message[0]
        answer = users.add_friend_request(my_id, f_id)

        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])

    def handle_accepting_friend(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])

        f_id = message[0]
        answer = users.accept_friend_request(my_id, f_id)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([f_id, my_id])

    def handle_removing_friend_request(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        f_id = message[0]
        answer = users.decline_friend_request(my_id, f_id)

        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])
    
    def handle_removing_friend(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        f_id = message[0]

        answer = users.remove_friend(my_id, f_id)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([f_id])


    """
    -------------- handling the chats --------------
    """

    def handle_get_conversation_id(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        f_id = message[0]

        conv_id = chats.get_or_create_dm(my_id, f_id)
        
        return Constants.ACTION_ALLOWED + json.dumps([conv_id])

    def handle_fetch_chats(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        chat_identifier = message[0]
        before_id = message[1]    #for loading older chats and newer ones.

        messages = chats.get_messages(my_id, chat_identifier, before_id)
        return Constants.ACTION_ALLOWED + json.dumps(messages)

    def handle_sending_message(self, splitted: list, client: socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        chat_identifier, text = message[0], message[1].strip()
    
        if not text or len(text) > 2000:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
    
        saved = chats.save_message(my_id, chat_identifier, text)
    
        for user_id, muted in chats.get_chat_recipients(chat_identifier):
            if user_id == str(my_id) or muted:
                continue
            push = ServerUtils.construct_passive_message(Constants.C_P_TEXT, saved)
            ServerUtils.send_passive_message(self.cryptos, self.connected_users, push, user_id)

        return Constants.ACTION_ALLOWED + json.dumps([saved])

    """
    -------------- handling the groups part of the project --------------
    """

    def handle_fetch_groups(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])

        answer = groups.get_user_groups(my_id)
        if answer == None:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + answer

    def handle_joining_group(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        g_id = message[0]

        answer = groups.add_member_to_group(g_id, my_id)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])

    def handle_creating_group(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        name = message[0]

        answer = groups.create_group(my_id, name)
        if answer == None:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])

    def handle_group_data_request(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        group_id = message[0]

        answer = groups.get_group_details(group_id)
        if answer == None:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + answer

    def handle_create_channel(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        group_id, c_name, c_type = message[0], message[1], message[2]
        if not groups.is_owner(group_id, my_id):
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])

        answer = groups.add_channel(group_id, c_name, c_type)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])

    def handle_kick_member(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])
        group_id, u_name = message[0], message[1]

        answer = groups.remove_member(group_id, u_name)
        if not answer:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])

    def handle_exit_group(self, splitted : list, client : socket.socket):
        my_id = self.connected_users.get(client)
        message = json.loads(splitted[2])

    def handle_set_muted(self, splitted: list, client: socket.socket):
        my_id = self.connected_users.get(client)
        chat_identifier, muted = json.loads(splitted[2])
 
        if not isinstance(muted, bool):
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        if not chats.set_muted(chat_identifier, my_id, muted):
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])
        return Constants.ACTION_ALLOWED + json.dumps([])

    """
        -------------------- calls - audio ------------------------
    """

    def handle_fetch_udp_port(self, splitted: list, client: socket.socket):
        my_id = self.connected_users.get(client)
        chat_identifier = json.loads(splitted[2])[0]

        call_info = calls.get_call_port(chat_identifier)
        
        if call_info:
            address, port, call_id = call_info
            call_server = self.call_servers.get(call_id)
            calls.add_call_participant(call_id, my_id)
            key_b64 = base64.b64encode(call_server.get_symmetric_key()).decode('ascii')
            return Constants.ACTION_ALLOWED + json.dumps([address, port, call_id, key_b64])

        created_call_id = calls.start_call(my_id, chat_identifier)
        if not created_call_id:
            return Constants.ACTION_NOT_ALLOWED + json.dumps([])

        call_info = calls.get_call_port(chat_identifier)
        if call_info:
            address, port, call_id = call_info
            call_server = CallServer(address, port, call_id)
            self.call_servers.add(call_id, call_server)
            threading.Thread(target=call_server.start_listening, daemon=True).start()
            
            key_b64 = base64.b64encode(call_server.get_symmetric_key()).decode('ascii')
            return Constants.ACTION_ALLOWED + json.dumps([address, port, call_id, key_b64])
            
        return Constants.ACTION_NOT_ALLOWED + json.dumps([])

    def handle_fetch_call_participants(self, splitted: list, client: socket.socket):
        my_id = self.connected_users.get(client)
        chat_identifier = json.loads(splitted[2])[0]

        answer = calls.get_call_participants(chat_identifier)

        formatted_participants = [
            {"id": uid, "name": users.get_username_by_id(uid), "cameraOn": False} 
            for uid in answer
        ]
        return Constants.ACTION_ALLOWED + json.dumps(formatted_participants)

    def handle_disconnection(self):
        pass



"""
TODO list:

* live removing from group.

* adding the option to get out of call page while staying in call.

* adding share screen
"""