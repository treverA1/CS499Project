package com.example.myapplication.domain.validation;

import java.util.regex.Pattern;

public class InputValidator {

    public static final int MAX_QUANTITY = 100_000;
    public static final int MAX_NAME_LENGTH = 60;
    public static final int MAX_LOCATION_LENGTH = 20;
    private static final Pattern PART_NUMBER = Pattern.compile("[A-Z0-9-]{3,20}");

    //Trims and force uppercases, to not have conflicting part nomenclatures
    public String normalizePartNumber(String raw){
        return raw == null ? "" : raw.trim().toUpperCase();
    }

    public boolean isValidName(String name){
        return name != null && !name.trim().isEmpty() && name.trim().length() <=MAX_NAME_LENGTH;
    }

    public boolean isValidLocation(String location) {
        return location != null && !location.trim().isEmpty() && location.trim().length() <= MAX_LOCATION_LENGTH;
    }

    public boolean isValidPartNumber(String partNumber) {
        return partNumber != null && PART_NUMBER.matcher(partNumber).matches();
    }

    //return the quantity, or null if it isn't a whole number
    public Integer parseQuantity(String text){
        try {
            int quantity = Integer.parseInt(text.trim());
            return (quantity >= 0 && quantity <= MAX_QUANTITY) ? quantity : null;
        }
        catch (NumberFormatException | NullPointerException e){
            return null;
        }
    }
}
