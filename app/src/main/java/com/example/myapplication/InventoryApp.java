package com.example.myapplication;

import android.app.Application;
import com.example.myapplication.data.AppDB;
import com.example.myapplication.data.PartRepository;
import com.example.myapplication.data.UserRepository;
import com.example.myapplication.domain.auth.AuthService;
import com.example.myapplication.domain.auth.LocalAuthService;
import com.example.myapplication.domain.auth.PasswordHasher;
import com.example.myapplication.domain.auth.SessionManager;
import com.example.myapplication.domain.validation.InputValidator;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

//Creates app's shared objects once, when the app starts.
//ViewModels get their dependencies from here instead of building their own
public class InventoryApp extends Application{

    public ExecutorService ioExecutor; //Background threads for database work
    public AppDB database;
    public UserRepository userRepository;
    public SessionManager sessionManager;
    public AuthService authService;
    public PartRepository partRepository;
    public InputValidator inputValidator;

    @Override
    public void onCreate(){
        super.onCreate();
        ioExecutor = Executors.newFixedThreadPool(4); //setting up extrea threads for future removal mainthreadqueries
        database = AppDB.getDatabase(this);
        userRepository = new UserRepository(database.userDao());
        sessionManager = new SessionManager();
        authService = new LocalAuthService(userRepository, sessionManager, new PasswordHasher(), System::currentTimeMillis);
        partRepository = new PartRepository(database.itemDao());
        inputValidator = new InputValidator();
    }

}
