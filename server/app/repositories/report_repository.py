#Reports built with MongoDB aggregation pipelines.

LOW_STOCK = {"$and": [{"$gt": ["$reorder_level", 0]},
                      {"$lte": ["$quantity", "$reorder_level"]}]}


class ReportRepository:
    def __init__(self, db):
        self.parts = db["parts"]
        self.transactions = db["transactions"]

    def low_stock(self):
        #Active parts at or below their reorder level, biggest shortfall first.
        pipeline = [
            {"$match": {"active": True, "$expr": LOW_STOCK}},
            {"$project": {
                "_id": 0, "part_number": 1, "name": 1, "location": 1,
                "quantity": 1, "reorder_level": 1,
                "shortfall": {"$subtract": ["$reorder_level", "$quantity"]},
            }},
            {"$sort": {"shortfall": -1, "name": 1}},
        ]
        return list(self.parts.aggregate(pipeline))

    def usage(self, since, days, limit=20):
        used = {"$multiply": ["$delta", -1]}  # issues and scraps are stored as negatives
        pipeline = [
            # Uses the created_at index, so only the period's records are read.
            {"$match": {"created_at": {"$gte": since}, "reason": {"$in": ["ISSUE", "SCRAP"]}}},
            {"$group": {
                "_id": "$part_number",
                "issued": {"$sum": {"$cond": [{"$eq": ["$reason", "ISSUE"]}, used, 0]}},
                "scrapped": {"$sum": {"$cond": [{"$eq": ["$reason", "SCRAP"]}, used, 0]}},
                "transactions": {"$sum": 1},
                "last_used": {"$max": "$created_at"},
            }},
            {"$addFields": {"total_used": {"$add": ["$issued", "$scrapped"]}}},
            {"$sort": {"total_used": -1, "_id": 1}},
            {"$limit": limit},
            # Join to parts (uses the unique part_number index).
            {"$lookup": {"from": "parts", "localField": "_id",
                         "foreignField": "part_number", "as": "part"}},
            {"$addFields": {"quantity_on_hand": {"$arrayElemAt": ["$part.quantity", 0]}}},
            {"$project": {
                "_id": 0,
                "part_number": "$_id",
                "name": {"$arrayElemAt": ["$part.name", 0]},
                "issued": 1, "scrapped": 1, "total_used": 1,
                "transactions": 1, "last_used": 1, "quantity_on_hand": 1,
                # stock / (used per day), rounded to one decimal
                "days_of_stock_left": {"$round": [
                    {"$divide": [{"$multiply": ["$quantity_on_hand", days]}, "$total_used"]}, 1]},
            }},
        ]
        return list(self.transactions.aggregate(pipeline))

    def activity(self, since):
        #How many changes each user recorded since a date, by reason.
        pipeline = [
            {"$match": {"created_at": {"$gte": since}}},
            {"$group": {"_id": {"username": "$username", "reason": "$reason"},
                        "count": {"$sum": 1}}},
            {"$group": {
                "_id": "$_id.username",
                "total": {"$sum": "$count"},
                "pairs": {"$push": {"k": "$_id.reason", "v": "$count"}},
            }},
            {"$sort": {"total": -1, "_id": 1}},
            {"$project": {"_id": 0, "username": "$_id", "total": 1,
                          "by_reason": {"$arrayToObject": "$pairs"}}},
        ]
        return list(self.transactions.aggregate(pipeline))

    def by_location(self):
        #Stock totals per shelf location.
        pipeline = [
            {"$match": {"active": True}},
            {"$group": {
                "_id": "$location",
                "parts": {"$sum": 1},
                "units": {"$sum": "$quantity"},
                "low_stock": {"$sum": {"$cond": [LOW_STOCK, 1, 0]}},
            }},
            {"$sort": {"_id": 1}},
            {"$project": {"_id": 0, "location": "$_id", "parts": 1, "units": 1, "low_stock": 1}},
        ]
        return list(self.parts.aggregate(pipeline))