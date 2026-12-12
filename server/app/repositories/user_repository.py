#All MongoDB access for the users collection

from pymongo import ReturnDocument


class UserRepository:
    def __init__(self, db):
        self.users = db["users"]

    def find_by_username(self, username):
        return self.users.find_one({"username": username})

    def count(self):
        return self.users.count_documents({})

    def insert(self, user):
        """Raises pymongo.errors.DuplicateKeyError if the username is taken."""
        return self.users.insert_one(user).inserted_id

    def record_failed_login(self, user_id, max_attempts, lock_until):
        """Add one failed attempt. On reaching the limit, lock the account and reset the count."""
        user = self.users.find_one_and_update(
            {"_id": user_id},
            {"$inc": {"failed_attempts": 1}},
            return_document=ReturnDocument.AFTER,
        )
        if user and user["failed_attempts"] >= max_attempts:
            self.users.update_one(
                {"_id": user_id},
                {"$set": {"failed_attempts": 0, "locked_until": lock_until}},
            )

    def clear_failed_logins(self, user_id):
        self.users.update_one(
            {"_id": user_id},
            {"$set": {"failed_attempts": 0, "locked_until": None}},
        )