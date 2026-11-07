package com.example.myapplication.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.InventoryApp;
import com.example.myapplication.domain.auth.SessionManager;
import com.example.myapplication.ui.login.LoginActivity;

public class RequireLoginActivity extends AppCompatActivity {
    //Base class for every sreen after login. ie. If no one is logged in you are sent back to login
    protected SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        session = ((InventoryApp) getApplication()).sessionManager;
        if (!session.isLoggedIn()) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }
}