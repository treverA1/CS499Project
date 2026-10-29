package com.example.myapplication.ui.login;


//Everything the login screen needs to know to draw itself
public final class LoginUiState {

    public enum Status { IDLE, WORKING, LOGGED_IN, MESSAGE }

    public final Status status;
    public final String message;

    private LoginUiState(Status status, String message){
        this.status = status;
        this.message = message;
    }

    static LoginUiState idle() {
        return new LoginUiState(Status.IDLE, null);
    }

    static LoginUiState working() {
        return new LoginUiState(Status.WORKING, null);
    }

    static LoginUiState loggedIn() {
        return new LoginUiState(Status.LOGGED_IN, null);
    }

    static LoginUiState message(String text) {
        return new LoginUiState(Status.MESSAGE, text);
    }
}
