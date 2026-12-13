package com.example.myapplication.domain.auth;

import com.example.myapplication.data.UserDB;
//Remembers who is logged in for as long asd the app is running
public class SessionManager {

    private UserDB currentUser;

    public synchronized void start(UserDB user){
        currentUser = user;
    }

    public synchronized boolean isLoggedIn(){
        return currentUser != null;
    }

    public synchronized UserDB currentUser(){
        return currentUser;
    }

    public synchronized void end(){
        currentUser = null;
    }

    public synchronized Role role(){
        return currentUser == null ? null : Role.valueOf(currentUser.role);
    }

    public synchronized boolean isSupervisor(){
        return role() == Role.SUPERVISOR;
    }
}
