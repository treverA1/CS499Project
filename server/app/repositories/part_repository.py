#All MongoDB access for the parts collection.
from pymongo import ASCENDING, ReturnDocument


class PartRepository:
    def __init__(self, db):
        self.parts = db["parts"]

    def list_active(self):
        # Uses the (active, name) index, so no in-memory sort is needed.
        return list(self.parts.find({"active": True}).sort("name", ASCENDING))

    def find_by_number(self, part_number, session = None):
        return self.parts.find_one({"part_number": part_number}, session=session)

    def insert(self, part, session=None):
        #Raises DuplicateKeyError if the part number already exists.
        return self.parts.insert_one(part, session=session).inserted_id

    def apply_delta(self, part_id, delta, now, session = None):
        # Change the quantity in one  step.For a decrease, the filter only matches if there is enough stock, so two people issuing the last part at the same time can't both succeed.
        # Returns the updated part, or None if the filter didn't match.
        query = {"_id": part_id, "active": True}
        if delta < 0:
            query["quantity"] = {"$gte": -delta}
        return self.parts.find_one_and_update(
            query,
            {"$inc": {"quantity": delta}, "$set": {"updated_at": now}},
            return_document=ReturnDocument.AFTER,
            session=session,
        )

    def deactivate_if_empty(self, part_id, now):
        #Soft delete, only if no stock is left. Returns True if it changed.
        result = self.parts.update_one(
            {"_id": part_id, "active": True, "quantity": 0},
            {"$set": {"active": False, "updated_at": now}},
        )
        return result.modified_count == 1