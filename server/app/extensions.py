from flask import jsonify
from flask_jwt_extended import JWTManager
from flask_limiter import Limiter
from flask_limiter.util import get_remote_address

jwt = JWTManager()
limiter = Limiter(key_func=get_remote_address, default_limits=["200 per minute"])


# Token problems come back in the same JSON error shape as everything else.
@jwt.unauthorized_loader
def _missing_token(reason):
    return jsonify(error={"code": "AUTH_REQUIRED", "message": "Log in first."}), 401


@jwt.invalid_token_loader
def _invalid_token(reason):
    return jsonify(error={"code": "INVALID_TOKEN", "message": "Log in again."}), 401


@jwt.expired_token_loader
def _expired_token(jwt_header, jwt_payload):
    return jsonify(error={"code": "TOKEN_EXPIRED", "message": "Your session expired. Log in again."}), 401