import socket
from database import users, groups, calls, chats
from my_cryptography.cryptography import CryptoHandler
import json
import base64
from utils.server_utils import *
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
            "LOGIN_REQUEST": self.handle_connection_request,
            "REGISTER_REQUEST": self.handle_new_user,
            "USER_DATA_REQUEST": self.handle_get_user_data,
            "CHANGE_PASSWORD_REQUEST": self.handle_change_password,
            "FETCH_FRIENDS_REQUEST": self.handle_fetch_friends,
            "FETCH_FRIEND_REQUESTS_REQUEST": self.handle_fetch_friend_requests,
            "SENDING_FRIEND_REQUEST_REQUEST": self.handle_sending_friend_request,
            "ACCEPTING_FRIEND_REQUEST": self.handle_accepting_friend,
            "DECLINING_FRIEND_REQUEST": self.handle_removing_friend_request,
            "REMOVING_FRIEND_REQUEST": self.handle_removing_friend,
            "GET_CONVERSATION_ID": self.handle_get_conversation_id,
            "FETCH_CHATS_REQUEST": self.handle_fetch_chats,
            "SENDING_MESSAGE_REQUEST": self.handle_sending_message,
            "SET_MUTED_REQUEST": self.handle_set_muted,
            "FETCH_GROUPS_REQUEST": self.handle_fetch_groups,
            "CREATING_GROUP_REQUEST": self.handle_creating_group,
            "JOINING_GROUP_REQUEST": self.handle_joining_group,
            "GROUP_DATA_REQUEST": self.handle_group_data_request,
            "CREATE_CHANNEL_REQUEST": self.handle_create_channel,
            "KICK_MEMBER_REQUEST": self.handle_kick_member,
            "FETCH_UDP_PORT_REQUEST": self.handle_fetch_udp_port,
            "FETCH_CALL_PARTICIPANTS_REQUEST": self.handle_fetch_call_participants
        }

    def get(self, code : str):
        return self.handlers.get(code)

    def __build_response(self, msg_type : str, status : str, req_id : str, data : dict) -> dict:
        return ServerUtils.construct_message(msg_type, req_id, status, data)

    """
    -------------- handling the connection of the user and user settings --------------
    """

    #answer[1] is the id given from the server.
    def handle_connection_request(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data")
        email = data.get("email")
        password = data.get("password")
        req_id = envelope.get("req_id")

        answer = users.login_user(email, password)
        if not answer[0]:
            return self.__build_response("LOGIN_RESPONSE", FORBIDDEN, req_id, {})
        return self.__build_response("LOGIN_RESPONSE", OK, req_id, {"email" : email, "user_id" : answer[1], "username" : answer[2]})

    def handle_new_user(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        email = data.get("email")
        username = data.get("username")
        password = data.get("password")

        if not email or not username or not password:
            return self.__build_response("REGISTER_RESPONSE", BAD_REQUEST, req_id, {})

        answer = users.add_new_user(email, username, password)
        if not answer[0]:
            return self.__build_response("REGISTER_RESPONSE", CONFLICT, req_id, {})
        return self.__build_response("REGISTER_RESPONSE", OK, req_id, {"email": email, "username": username, "user_id": answer[1]})

    def handle_get_user_data(self, envelope : dict, client : socket.socket):
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)

        answer = users.get_user_data(my_id)
        if answer is None:
            return self.__build_response("USER_DATA_RESPONSE", NOT_FOUND, req_id, {})
        email, username = json.loads(answer)
        return self.__build_response("USER_DATA_RESPONSE", OK, req_id, {"email": email, "username": username})

    def handle_change_password(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        cur = data.get("current_password")
        new_pass = data.get("new_password")

        if not cur or not new_pass:
            return self.__build_response("CHANGE_PASSWORD_RESPONSE", BAD_REQUEST, req_id, {})

        answer = users.change_password(my_id, cur, new_pass)
        if not answer:
            return self.__build_response("CHANGE_PASSWORD_RESPONSE", FORBIDDEN, req_id, {})
        return self.__build_response("CHANGE_PASSWORD_RESPONSE", OK, req_id, {})


    """
    -------------- handling friends and friend requests --------------
        NOTE: .._constructed is the way we save the friends and the requests.
    """


    def handle_fetch_friends(self, envelope : dict, client : socket.socket):
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)

        answer = users.get_friends_list(my_id)
        if answer is None:
            return self.__build_response("FETCH_FRIENDS_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("FETCH_FRIENDS_RESPONSE", OK, req_id, {"friends": json.loads(answer)})

    def handle_fetch_friend_requests(self, envelope : dict, client : socket.socket):
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)

        answer = users.get_friend_requests(my_id)
        if answer is None:
            return self.__build_response("FETCH_FRIEND_REQUESTS_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("FETCH_FRIEND_REQUESTS_RESPONSE", OK, req_id, {"requests": json.loads(answer)})

    def handle_sending_friend_request(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        f_id = data.get("friend_id")

        if not f_id:
            return self.__build_response("SENDING_FRIEND_REQUEST_RESPONSE", BAD_REQUEST, req_id, {})

        answer = users.add_friend_request(my_id, f_id)
        if not answer:
            return self.__build_response("SENDING_FRIEND_REQUEST_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("SENDING_FRIEND_REQUEST_RESPONSE", OK, req_id, {})

    def handle_accepting_friend(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        f_id = data.get("friend_id")

        if not f_id:
            return self.__build_response("ACCEPTING_FRIEND_RESPONSE", BAD_REQUEST, req_id, {})

        answer = users.accept_friend_request(my_id, f_id)
        if not answer:
            return self.__build_response("ACCEPTING_FRIEND_RESPONSE", ERROR, req_id, {})
        return self.__build_response("ACCEPTING_FRIEND_RESPONSE", OK, req_id, {"friend_id": f_id, "user_id": my_id})

    def handle_removing_friend_request(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        f_id = data.get("friend_id")

        if not f_id:
            return self.__build_response("DECLINING_FRIEND_RESPONSE", BAD_REQUEST, req_id, {})

        answer = users.decline_friend_request(my_id, f_id)
        if not answer:
            return self.__build_response("DECLINING_FRIEND_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("DECLINING_FRIEND_RESPONSE", OK, req_id, {})
    
    def handle_removing_friend(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        f_id = data.get("friend_id")

        if not f_id:
            return self.__build_response("REMOVING_FRIEND_RESPONSE", BAD_REQUEST, req_id, {})

        answer = users.remove_friend(my_id, f_id)
        if not answer:
            return self.__build_response("REMOVING_FRIEND_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("REMOVING_FRIEND_RESPONSE", OK, req_id, {"friend_id": f_id})


    """
    -------------- handling the chats --------------
    """

    def handle_get_conversation_id(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        f_id = data.get("friend_id")

        if not f_id:
            return self.__build_response("GET_CONVERSATION_ID_RESPONSE", BAD_REQUEST, req_id, {})

        conv_id = chats.get_or_create_dm(my_id, f_id)
        return self.__build_response("GET_CONVERSATION_ID_RESPONSE", OK, req_id, {"conversation_id": conv_id})

    def handle_fetch_chats(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        chat_identifier = data.get("chat_id")
        before_id = data.get("before_id", -1)    #for loading older chats and newer ones.

        if not chat_identifier:
            return self.__build_response("FETCH_CHATS_RESPONSE", BAD_REQUEST, req_id, {})

        messages = chats.get_messages(my_id, chat_identifier, before_id)
        return self.__build_response("FETCH_CHATS_RESPONSE", OK, req_id, {"messages": messages})

    def handle_sending_message(self, envelope : dict, client: socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        chat_identifier = data.get("chat_id")
        raw_text = data.get("text")
        text = raw_text.strip() if isinstance(raw_text, str) else ""
    
        if not chat_identifier or not text or len(text) > 2000:
            return self.__build_response("SENDING_MESSAGE_RESPONSE", BAD_REQUEST, req_id, {})
    
        saved = chats.save_message(my_id, chat_identifier, text)
    
        group_member_ids = groups.get_channel_member_ids(chat_identifier)
        if group_member_ids:
            recipients = [(uid, chats.is_muted(chat_identifier, uid)) for uid in group_member_ids]
        else:
            recipients = chats.get_chat_recipients(chat_identifier)

        for user_id, muted in recipients:
            if user_id == str(my_id):
                continue
            push = ServerUtils.construct_passive_message("PUSH_TEXT_MESSAGE", {"message": saved, "muted": muted})
            ServerUtils.send_passive_message(self.cryptos, self.connected_users, push, user_id)

        return self.__build_response("SENDING_MESSAGE_RESPONSE", OK, req_id, {"message": saved})

    """
    -------------- handling the groups part of the project --------------
    """

    def handle_fetch_groups(self, envelope : dict, client : socket.socket):
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)

        answer = groups.get_user_groups(my_id)
        if answer is None:
            return self.__build_response("FETCH_GROUPS_RESPONSE", ERROR, req_id, {})
        return self.__build_response("FETCH_GROUPS_RESPONSE", OK, req_id, {"groups": json.loads(answer)})

    def handle_joining_group(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        g_id = data.get("group_id")

        if g_id is None:
            return self.__build_response("JOINING_GROUP_RESPONSE", BAD_REQUEST, req_id, {})

        answer = groups.add_member_to_group(g_id, my_id)
        if not answer:
            return self.__build_response("JOINING_GROUP_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("JOINING_GROUP_RESPONSE", OK, req_id, {})

    def handle_creating_group(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        name = data.get("name")

        if not name:
            return self.__build_response("CREATING_GROUP_RESPONSE", BAD_REQUEST, req_id, {})

        answer = groups.create_group(my_id, name)
        if answer is None:
            return self.__build_response("CREATING_GROUP_RESPONSE", ERROR, req_id, {})
        return self.__build_response("CREATING_GROUP_RESPONSE", OK, req_id, {"group": json.loads(answer)[0]})

    def handle_group_data_request(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        group_id = data.get("group_id")

        if group_id is None:
            return self.__build_response("GROUP_DATA_RESPONSE", BAD_REQUEST, req_id, {})

        answer = groups.get_group_details(group_id)
        if answer is None:
            return self.__build_response("GROUP_DATA_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("GROUP_DATA_RESPONSE", OK, req_id, {"group": json.loads(answer)[0]})

    def handle_create_channel(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        group_id = data.get("group_id")
        c_name = data.get("name")
        c_type = data.get("channel_type")

        if group_id is None or not c_name or not c_type:
            return self.__build_response("CREATE_CHANNEL_RESPONSE", BAD_REQUEST, req_id, {})
        if not groups.is_owner(group_id, my_id):
            return self.__build_response("CREATE_CHANNEL_RESPONSE", FORBIDDEN, req_id, {})

        answer = groups.add_channel(group_id, c_name, c_type)
        if not answer:
            return self.__build_response("CREATE_CHANNEL_RESPONSE", ERROR, req_id, {})
        return self.__build_response("CREATE_CHANNEL_RESPONSE", OK, req_id, {"channel": answer})

    def handle_kick_member(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        group_id = data.get("group_id")
        u_id = data.get("user_id")

        if group_id is None or not u_id:
            return self.__build_response("KICK_MEMBER_RESPONSE", BAD_REQUEST, req_id, {})

        answer = groups.remove_member(group_id, u_id)
        if not answer:
            return self.__build_response("KICK_MEMBER_RESPONSE", FORBIDDEN, req_id, {})
        return self.__build_response("KICK_MEMBER_RESPONSE", OK, req_id, {})

    def handle_exit_group(self, envelope : dict, client : socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        group_id = data.get("group_id")

        if group_id is None:
            return self.__build_response("EXIT_GROUP_RESPONSE", BAD_REQUEST, req_id, {})

        answer = groups.remove_member(group_id, my_id)
        if not answer:
            return self.__build_response("EXIT_GROUP_RESPONSE", FORBIDDEN, req_id, {})
        return self.__build_response("EXIT_GROUP_RESPONSE", OK, req_id, {})

    def handle_set_muted(self, envelope : dict, client: socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        chat_identifier = data.get("chat_id")
        muted = data.get("muted")
 
        if not chat_identifier or not isinstance(muted, bool):
            return self.__build_response("SET_MUTED_RESPONSE", BAD_REQUEST, req_id, {})
        if not chats.set_muted(chat_identifier, my_id, muted):
            return self.__build_response("SET_MUTED_RESPONSE", NOT_FOUND, req_id, {})
        return self.__build_response("SET_MUTED_RESPONSE", OK, req_id, {})

    """
        -------------------- calls - audio ------------------------
    """

    def handle_fetch_udp_port(self, envelope : dict, client: socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        my_id = self.connected_users.get(client)
        chat_identifier = data.get("chat_id")

        if not chat_identifier:
            return self.__build_response("FETCH_UDP_PORT_RESPONSE", BAD_REQUEST, req_id, {})

        call_info = calls.get_call_port(chat_identifier)
        
        if call_info:
            address, port, call_id = call_info
            call_server = self.call_servers.get(call_id)
            calls.add_call_participant(call_id, my_id)
            key_b64 = base64.b64encode(call_server.get_symmetric_key()).decode('ascii')
            return self.__build_response("FETCH_UDP_PORT_RESPONSE", OK, req_id, {
                "address": address,
                "port": port,
                "call_id": call_id,
                "symmetric_key": key_b64
            })

        created_call_id = calls.start_call(my_id, chat_identifier)
        if not created_call_id:
            return self.__build_response("FETCH_UDP_PORT_RESPONSE", ERROR, req_id, {})

        call_info = calls.get_call_port(chat_identifier)
        if call_info:
            address, port, call_id = call_info
            call_server = CallServer(address, port, call_id)
            self.call_servers.add(call_id, call_server)
            threading.Thread(target=call_server.start_listening, daemon=True).start()
            
            key_b64 = base64.b64encode(call_server.get_symmetric_key()).decode('ascii')
            return self.__build_response("FETCH_UDP_PORT_RESPONSE", OK, req_id, {
                "address": address,
                "port": port,
                "call_id": call_id,
                "symmetric_key": key_b64
            })
            
        return self.__build_response("FETCH_UDP_PORT_RESPONSE", ERROR, req_id, {})

    def handle_fetch_call_participants(self, envelope : dict, client: socket.socket):
        data : dict = envelope.get("data") or {}
        req_id = envelope.get("req_id")
        chat_identifier = data.get("chat_id")

        if not chat_identifier:
            return self.__build_response("FETCH_CALL_PARTICIPANTS_RESPONSE", BAD_REQUEST, req_id, {})

        answer = calls.get_call_participants(chat_identifier)

        formatted_participants = [
            {"id": uid, "name": users.get_username_by_id(uid), "cameraOn": False} 
            for uid in answer
        ]
        return self.__build_response("FETCH_CALL_PARTICIPANTS_RESPONSE", OK, req_id, {"participants": formatted_participants})

    def handle_disconnection(self):
        pass



"""
TODO list:

* live removing from group.

* adding the option to get out of call page while staying in call.

* adding share screen
"""