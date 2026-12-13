package com.example.myapplication.domain.auth;

//Login and account creation. AN INTERFACE SO THE
public interface AuthService {
    AuthResult login(String username, String password);
    AuthResult register(String username, String password);
    void logout();
}
