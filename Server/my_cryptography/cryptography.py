from cryptography.hazmat.primitives.asymmetric import rsa, padding
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend
from cryptography.hazmat.primitives.padding import PKCS7
import os
import utils.custom_errors as ce


#the object created for each member that handles the cryptography
class cryptography:
    def __init__(self):
        keys = self.generate_keys()
        self.private_key : rsa.RSAPrivateKey= keys[0]
        self.public_key : rsa.RSAPublicKey= keys[1]

    #a function to generate the RSA private and public key
    def generate_keys(self) -> tuple:
        private_key = rsa.generate_private_key(
            public_exponent=65537,
            key_size=2048,
        )
        public_key = private_key.public_key()
        return private_key, public_key
    
    def set_symmetric_key(self, symmetric_key):
        self.symmetric_key = symmetric_key

    #a function for encryption using the public key
    #considering the padded part of the data
    def encrypt(self, message: bytes) -> bytes:
        encrypted = self.public_key.encrypt(
            message,
            padding.OAEP(
                mgf=padding.MGF1(algorithm=hashes.SHA256()),
                algorithm=hashes.SHA256(),
                label=None,
            ),
        )
        return encrypted
    #a function for decryption using the private key
    #considering padding of the data
    def decrypt(self, encrypted_message: bytes) -> bytes:
        decrypted = self.private_key.decrypt(
            encrypted_message,
            padding.OAEP(
                mgf=padding.MGF1(algorithm=hashes.SHA256()),
                algorithm=hashes.SHA256(),
                label=None,
            ),
        )
        return decrypted

    #a function to get the public key in it's bytes so it will be possible to send it over sockets
    def get_public_key_bytes(self) -> bytes:
        return self.public_key.public_bytes(
            encoding=serialization.Encoding.PEM,
            format=serialization.PublicFormat.SubjectPublicKeyInfo,
        )

    #encryption with the symmetric key while adding the iv and using the CBC mode (which is a modern and better mode)
    def encrypt_with_symmetric_key(self, data: bytes) -> bytes:
        try:
            iv = os.urandom(16)
            padder = PKCS7(algorithms.AES.block_size).padder()
            padded_data = padder.update(data) + padder.finalize()

            cipher = Cipher(
                algorithms.AES(self.symmetric_key),
                modes.CBC(iv),
                backend=default_backend()
            )
            encryptor = cipher.encryptor()
            encrypted_data = encryptor.update(padded_data) + encryptor.finalize()
            return iv + encrypted_data
        except:
            raise ce.UnableToEncryptData

    #decryption with the symmetric key while considering the first 16 bytes (the iv) and the padding
    def decrypt_with_symmetric_key(self, encrypted_data: bytes) -> bytes:
        try:
            iv = encrypted_data[:16]
            ciphertext = encrypted_data[16:]

            cipher = Cipher(
                algorithms.AES(self.symmetric_key),
                modes.CBC(iv),
                backend=default_backend()
            )
            decryptor = cipher.decryptor()
            decrypted_padded_data = decryptor.update(ciphertext) + decryptor.finalize()

            unpadder = PKCS7(algorithms.AES.block_size).unpadder()
            decrypted_data = unpadder.update(decrypted_padded_data) + unpadder.finalize()

            return decrypted_data
        except:
            raise ce.UnableToDecryptData