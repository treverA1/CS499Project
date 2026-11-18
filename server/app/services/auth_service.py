#Account rules, who can create accounts, password hashing and login lockout

from datetime import dtaetime, timedelta, timezone

import bcrypt

from pymongo.errors import DuplicateKeyError

from ..errors import ApiError

MAX_FAILED_ATTEMPTS = 5
LOCKOUT = timedelta(minutes = 15)
INVALID = "Invalid username or password"

#Checked against when the username doesn't exist, so that case costs the same time.
_DUMMY_HASH = bcrypt.hashpw(b"not-a-real-password", bcrypt.gensalt())

def _utc_now():
    return datetime.now(timezone.utc)

class AuthService:
    def __init__(self,users, rounds = 12, clock = _utc_now):
        self.users = users
        self.rounds = rounds
        self.clock = clock

    def register (self, username, password, role = None, acting_role=None) :
        username = username.lower()

        if self.users.count() == 0:
            role = "SUPERVISOR"  # first account sets up the shop
        elif acting_role != "SUPERVISOR":
            raise ApiError(403, "FORBIDDEN", "Only a supervisor can create accounts.")
        else:
            role = role or "TECHNICIAN"

        password_hash = bcrypt.hashpw(password.encode("utf-8"), bcrypt.gensalt(self.rounds))
        user = {
            "username": username,
            "password_hash": password_hash.decode("ascii"),
            "role": role,
            "failed_attempts": 0,
            "locked_until": None,
            "created_at": self.clock(),
        }
        try:
            self.users.insert(user)
        except DuplicateKeyError:
            raise ApiError(409, "USERNAME_TAKEN", "That username is already taken.")
        return {"username": username, "role": role}

    def login(self, username, password):
        username = username.lower()
        password = password.encode("utf-8")
        user = self.users.find_by_username(username)

        if user is None:
            bcrypt.checkpw(password, _DUMMY_HASH)
            raise ApiError(401, "INVALID_CREDENTIALS", INVALID)

        now = self.clock()
        locked = user["locked_until"] is not None and user["locked_until"] > now
        matches = bcrypt.checkpw(password, user["password_hash"].encode("ascii"))

        if locked:
            # Same answer as a wrong password, even if this one was right.
            raise ApiError(401, "INVALID_CREDENTIALS", INVALID)
        if not matches:
            self.users.record_failed_login(user["_id"], MAX_FAILED_ATTEMPTS, now + LOCKOUT)
            raise ApiError(401, "INVALID_CREDENTIALS", INVALID)

        self.users.clear_failed_logins(user["_id"])
        return {"username": user["username"], "role": user["role"]}
