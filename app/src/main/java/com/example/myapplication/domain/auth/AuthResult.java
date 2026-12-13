package com.example.myapplication.domain.auth;


//Outcome of a login or registration attempt
public class AuthResult {
    public final boolean success;
    public final String message;

    private AuthResult (boolean success, String message){
        this.success = success;
        this.message = message;
    }

    public static AuthResult ok(String message){
        return new AuthResult(true, message);
    }

    public static AuthResult fail(String message){
        return new AuthResult(false, message);
    }
}
