#settings for API
import os
from datetime import timedelta
from dotenv import load_dotenv

load_dotenv()

class Config:
    MONGO_URI = os.environ.get("MONGO_URI", "mongodb://localhost:27017/?replicaSet=rs0")
    MONGO_DB = os.environ.get("MONGO_DB", "inventory")

    BCRYPT_ROUNDS = 12

    JWT_SECRET_KEY = os.environ.get("JWT_SECRET_KEY")
    JWT_ACCESS_TOKEN_EXPIRES = timedelta(minutes=int(os.environ.get("JWT_EXPIRES_MINUTES", "60")))

    RATELIMIT_STORAGE_URI = "memory://"
    RATELIMIT_HEADERS_ENABLED = True

    # Reject request bodies over 16 KB; nothing this API accepts is that large.
    MAX_CONTENT_LENGTH = 16 * 1024


class TestConfig(Config):
    TESTING = True
    MONGO_DB = os.environ.get("MONGO_TEST_DB", "inventory_test")
    RATELIMIT_ENABLED = False
    BCRYPT_ROUNDS = 4
