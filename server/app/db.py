from flask import current_app
from pymongo import MongoClient

def init_db(app):
    client = MongoClient(
        app.config["MONGO_URI"],
        serverSelectionTimeoutMS = 5000,
        tz_aware = True, # dates come back as UTC-aware datetimes
    )
    app.extensions["mongo_client"] = client
    app.extensions["mongo_db"] = client[app.config["MONGO_DB"]]


def get_client():
    return current_app.extensions["mongo_client"]

def get_db():
    return current_app.extensions["mongo_db"]

