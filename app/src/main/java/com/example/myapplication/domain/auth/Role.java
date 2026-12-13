package com.example.myapplication.domain.auth;

//User rules
public enum Role {
    SUPERVISOR, //add and remove parts, recieve alerts & inherits technician
    TECHNICIAN //look up and adjust quantities
}
