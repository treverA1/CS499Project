#Check incoming auth JSON before any service or query sees it

from marshmallow import Schema, ValidationError, fields, validate

USERNAME = validate.Regexp(r"^[A-Za-z0-9_.-]{3,30}$", error = "3-30 letters, numbers, dots, dashes or underscores.")

def _password_fits_bcrypt(value):
    if len(value.encode("utf-8")) > 72:
        raise ValidationError("Password is too long")

class LoginSchema(Schema):
    username = fields.String(required = True, validate=validate.Length(min = 1, max= 30))
    password = fields.String(required = True, validate=[validate.Length(min = 1), _password_fits_bcrypt])

class RegisterSchema(Schema):
    username = fields.String(required = True, validate = USERNAME)
    password = fields.String(required = True, validate=[validate.Length(min = 8), _password_fits_bcrypt])
    role = fields.String(validate=validate.OneOf(["SUPERVISOR", "TECHNICIAN"]))