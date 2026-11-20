#Check incoming part JSON, and turn database documents into API JSON.
from marshmallow import Schema, ValidationError, fields, pre_load, validate

PART_NUMBER = validate.Regexp(r"^[A-Z0-9-]{3,20}$",
                              error = "3-20 capital letters, numbers or dashes.")
REASONS = ["ISSUE", "RECEIVE", "ADJUST", "SCRAP"]


def _not_zero(value):
    if value == 0:
        raise ValidationError("Change can't be zero.")


class CreatePartSchema(Schema):
    part_number = fields.String(required = True, validate = PART_NUMBER)
    name = fields.String(required = True, validate = validate.Length(min = 1, max = 80))
    # strict=True: "5" (a string) and 5.5 are rejected, not quietly converted.
    quantity = fields.Integer(required = True, strict = True, validate = validate.Range(min = 0, max = 100000))
    location = fields.String(required = True, validate = validate.Length(min=1, max=20))
    reorder_level = fields.Integer(load_default = 0, strict = True, validate = validate.Range(min = 0, max = 100000))

    @pre_load
    def clean(self, data, **kwargs):
        if not isinstance(data, dict):
            return data  # marshmallow reports "Invalid input type"
        data = dict(data)
        for key in ("part_number", "location"):
            if isinstance(data.get(key), str):
                data[key] = data[key].strip().upper()
        if isinstance(data.get("name"), str):
            data["name"] = data["name"].strip()
        return data


class AdjustSchema(Schema):
    delta = fields.Integer(required = True, strict = True,
                           validate = [validate.Range(min = -10000, max = 10000), _not_zero])
    reason = fields.String(required = True, validate = validate.OneOf(REASONS))
    note = fields.String(load_default = None, validate = validate.Length(max = 200))
    client_change_id = fields.String(required = True, validate = validate.Length(min = 8, max = 64))


def part_to_json(part):
    return {
        "part_number": part["part_number"],
        "name": part["name"],
        "quantity": part["quantity"],
        "location": part["location"],
        "reorder_level": part["reorder_level"],
        "active": part["active"],
        "updated_at": part["updated_at"].isoformat(),
    }


def transaction_to_json(record):
    return {
        "part_number": record["part_number"],
        "delta": record["delta"],
        "reason": record["reason"],
        "note": record.get("note"),
        "quantity_after": record["quantity_after"],
        "username": record["username"],
        "client_change_id": record["client_change_id"],
        "created_at": record["created_at"].isoformat(),
    }