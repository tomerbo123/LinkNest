import os
from cryptography.hazmat.primitives.asymmetric import rsa, padding
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
import utils.custom_errors as ce

class CryptoHandler:
    def __init__(self):
        keys = self.generate_keys()
        self.private_key: rsa.RSAPrivateKey = keys[0]
        self.public_key: rsa.RSAPublicKey = keys[1]
        self.symmetric_key = None

    def generate_keys(self) -> tuple:
        private_key = rsa.generate_private_key(
            public_exponent=65537,
            key_size=2048,
        )
        return private_key, private_key.public_key()
    
    def set_symmetric_key(self, symmetric_key: bytes):
        # AESGCM expects 128, 192, or 256-bit keys (16, 24, or 32 bytes)
        self.symmetric_key = symmetric_key

    # Changed: You must encrypt with the RECIPIENT'S public key, not your own.
    def encrypt(self, message: bytes, recipient_public_key: rsa.RSAPublicKey) -> bytes:
        return recipient_public_key.encrypt(
            message,
            padding.OAEP(
                mgf=padding.MGF1(algorithm=hashes.SHA256()),
                algorithm=hashes.SHA256(),
                label=None,
            )
        )

    # You decrypt with YOUR private key
    def decrypt(self, encrypted_message: bytes) -> bytes:
        return self.private_key.decrypt(
            encrypted_message,
            padding.OAEP(
                mgf=padding.MGF1(algorithm=hashes.SHA256()),
                algorithm=hashes.SHA256(),
                label=None,
            )
        )

    def get_public_key_bytes(self) -> bytes:
        return self.public_key.public_bytes(
            encoding=serialization.Encoding.PEM,
            format=serialization.PublicFormat.SubjectPublicKeyInfo,
        )

    # Changed: Using AES-GCM for Authenticated Encryption (No manual padding needed)
    def encrypt_with_symmetric_key(self, data: bytes) -> bytes:
        if not self.symmetric_key:
            raise ValueError("Symmetric key not set.")
            
        try:
            aesgcm = AESGCM(self.symmetric_key)
            nonce = os.urandom(12)  # GCM standard nonce size is 12 bytes
            
            # encrypt() automatically adds a 16-byte authentication tag to the output
            ciphertext = aesgcm.encrypt(nonce, data, associated_data=None)
            
            # Prepend the nonce so the receiver can extract it
            return nonce + ciphertext
        except Exception as e:
            raise ce.UnableToEncryptData(f"Encryption failed: {e}")

    # Changed: Decrypting with AES-GCM (Automatically verifies the authentication tag)
    def decrypt_with_symmetric_key(self, encrypted_data: bytes) -> bytes:
        if not self.symmetric_key:
            raise ValueError("Symmetric key not set.")
            
        try:
            nonce = encrypted_data[:12]
            ciphertext = encrypted_data[12:]
            
            aesgcm = AESGCM(self.symmetric_key)
            
            # decrypt() will raise an exception if the data was tampered with
            decrypted_data = aesgcm.decrypt(nonce, ciphertext, associated_data=None)
            return decrypted_data
        except Exception as e:
            raise ce.UnableToDecryptData(f"Decryption failed or data tampered with: {e}")