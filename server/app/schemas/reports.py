#Check the ?days= query parameter. Query values arrive as text, so "30" is allowed here.
from marshmallow import Schema, fields, validate


class PeriodSchema(Schema):
    days = fields.Integer(load_default = 30, validate=validate.Range(min = 1, max = 365))