package com.example.myapplication.domain.auth;

import com.example.myapplication.data.UserDB;
import com.example.myapplication.data.UserRepository;

public class LocalAuthService implements AuthService {
    private static final String INVALID = "Invalid username or password";

    private final UserRepository userRepo;
    private final SessionManager session;

    public LocalAuthService(UserRepository userRepo, SessionManager session) {
        this.userRepo = userRepo;
        this.session = session;
    }

    @Override
    public AuthResult login(String username, String password){
        String name = username == null ? "" : username.trim();

        if (name.isEmpty() || password == null || password.isEmpty()) {
            return AuthResult.fail("Enter a username and password");
        }
        UserDB user = userRepo.findByUsername(name);

        //same message whether the user is unknown or the password is wrong
        if (user == null|| !password.equals(user.userPassword)) {
            return AuthResult.fail(INVALID);
        }
        session.start(user);
        return AuthResult.ok("Welcome, " + user.userName);
    }

    @Override
    public AuthResult register(String username, String password) {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty() || password == null || password.isEmpty()) {
            return AuthResult.fail("Enter a username and password");
        }
        if (userRepo.findByUsername(name) != null) {
            return AuthResult.fail("That username is taken");
        }
        userRepo.insert(new UserDB(name, password));
        return AuthResult.ok("Account created. You can now log in.");
    }

    @Override
    public void logout() {
        session.end();
    }
}
