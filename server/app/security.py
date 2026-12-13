#Role check for routes
from functools import wraps

from flask_jwt_extended import get_jwt, jwt_required

from .errors import ApiError


def role_required(*roles):
    def decorator(fn):
        @wraps(fn)
        @jwt_required()
        def wrapper(*args, **kwargs):
            if get_jwt().get("role") not in roles:
                raise ApiError(403, "FORBIDDEN", "You do not have permission to do that.")
            return fn(*args, **kwargs)
        return wrapper
    return decorator