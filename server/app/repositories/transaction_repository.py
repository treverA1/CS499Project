#All mongoDB access for tansactions

from pymongo import DESCENDING

class TransactionRepository:
    def __init__(self, db):
        self.transaction = db["transactions"]

    def insert(self, record, session = None):
        # Raises DuplicateError if client_change_id was already used.
        return self.transaction.insert_one(record, session = session).insert_id

    def find_by_change_id(self, change_id):
        return self.transaction.find_one({"client_change_id": change_id})

    def history(self, part_id, limit = 50):
        return list(self.transactions.find({"part_id": part_id}).sort("created_at", DESCENDING).limit(limit))
    