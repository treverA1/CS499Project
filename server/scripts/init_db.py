import os
import sys

from dotenv import load_dotenv
from pymongo import ASCENDING, DESCENDING, MongoClient

load_dotenv()

ROLES = ["SUPERVISOR", "TECHNICIAN"]
REASONS = ["ISSUE", "RECIEVE", "ADJUST", "REMOVE"]

SCHEMAS = {
    "users": {
        "bsonType": "object",
        "required": ["username", "password_hash", "role",
                     "failed_attempts", "locked_until", "created_at"],
        "additionalProperties": False,
        "properties": {
            "_id": {"bsonType": "objectId"},
            "username": {"bsonType": "string", "pattern": "^[a-z0-9_.-]{3,30}$"},
            # Only a bcrypt hash can be stored here, never a plain password.
            "password_hash": {"bsonType": "string", "pattern": "^\\$2[aby]\\$"},
            "role": {"enum": ROLES},
            "failed_attempts": {"bsonType": "int", "minimum": 0},
            "locked_until": {"bsonType": ["date", "null"]},
            "created_at": {"bsonType": "date"},
        },
    },
    "locations": {
        "bsonType": "object",
        "required": ["code"],
        "additionalProperties": False,
        "properties": {
            "_id": {"bsonType": "objectId"},
            "code": {"bsonType": "string", "minLength": 1, "maxLength": 20},
            "description": {"bsonType": "string", "maxLength": 100},
        },
    },
    "parts": {
        "bsonType": "object",
        "required": ["part_number", "name", "quantity", "location",
                     "reorder_level", "active", "created_at", "updated_at"],
        "additionalProperties": False,
        "properties": {
            "_id": {"bsonType": "objectId"},
            "part_number": {"bsonType": "string", "pattern": "^[A-Z0-9-]{3,20}$"},
            "name": {"bsonType": "string", "minLength": 1, "maxLength": 80},
            "quantity": {"bsonType": "int", "minimum": 0},
            "location": {"bsonType": "string", "maxLength": 20},
            "reorder_level": {"bsonType": "int", "minimum": 0},
            "active": {"bsonType": "bool"},
            "created_at": {"bsonType": "date"},
            "updated_at": {"bsonType": "date"},
        },
    },
    "transactions": {
        "bsonType": "object",
        "required": ["part_id", "part_number", "delta", "reason",
                     "quantity_after", "username", "client_change_id",
                     "created_at"],
        "additionalProperties": False,
        "properties": {
            "_id": {"bsonType": "objectId"},
            "part_id": {"bsonType": "objectId"},
            "part_number": {"bsonType": "string"},
            "delta": {"bsonType": "int", "not": {"enum": [0]}},
            "reason": {"enum": REASONS},
            "note": {"bsonType": "string", "maxLength": 200},
            "quantity_after": {"bsonType": "int", "minimum": 0},
            "username": {"bsonType": "string"},
            "client_change_id": {"bsonType": "string", "minLength": 8, "maxLength": 64},
            "created_at": {"bsonType": "date"},
        },
    },
}

INDEXES = {
    "users": [
        ([("username", ASCENDING)], {"unique": True, "name": "ux_username"}),
    ],
    "locations": [
        ([("code", ASCENDING)], {"unique": True, "name": "ux_code"}),
    ],
    "parts": [
        ([("part_number", ASCENDING)], {"unique": True, "name": "ux_part_number"}),
        ([("active", ASCENDING), ("name", ASCENDING)], {"name": "ix_active_name"}),
    ],
    "transactions": [
        ([("part_id", ASCENDING), ("created_at", DESCENDING)],
         {"name": "ix_part_history"}),
        ([("client_change_id", ASCENDING)],
         {"unique": True, "name": "ux_client_change_id"}),
        ([("created_at", DESCENDING)], {"name": "ix_created_at"}),
    ],
}

INDEXES = {
    "users": [
        ([("username", ASCENDING)], {"unique": True, "name": "ux_username"}),
    ],
    "locations": [
        ([("code", ASCENDING)], {"unique": True, "name": "ux_code"}),
    ],
    "parts": [
        ([("part_number", ASCENDING)], {"unique": True, "name": "ux_part_number"}),
        ([("active", ASCENDING), ("name", ASCENDING)], {"name": "ix_active_name"}),
    ],
    "transactions": [
        ([("part_id", ASCENDING), ("created_at", DESCENDING)],
         {"name": "ix_part_history"}),
        ([("client_change_id", ASCENDING)],
         {"unique": True, "name": "ux_client_change_id"}),
        ([("created_at", DESCENDING)], {"name": "ix_created_at"}),
    ],
}


def apply(db):
    existing = set(db.list_collection_names())
    for name, schema in SCHEMAS.items():
        options = {
            "validator": {"$jsonSchema": schema},
            "validationLevel": "strict",
            "validationAction": "error",
        }
        if name in existing:
            db.command("collMod", name, **options)
            action = "updated"
        else:
            db.create_collection(name, **options)
            action = "created"
        for keys, index_options in INDEXES.get(name, []):
            db[name].create_index(keys, **index_options)
        print(f"{name}: {action}, indexes: {sorted(db[name].index_information())}")


def main():
    db_name = sys.argv[1] if len(sys.argv) > 1 else os.environ.get("MONGO_DB", "inventory")
    client = MongoClient(os.environ["MONGO_URI"], serverSelectionTimeoutMS=5000)
    hello = client.admin.command("hello")
    if not hello.get("setName"):
        sys.exit("MongoDB is not running as a replica set; transactions will fail. See step C3-2.")
    apply(client[db_name])
    print(f"Done: database '{db_name}' on replica set '{hello['setName']}'.")


if __name__ == "__main__":
    main()