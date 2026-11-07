package com.example.myapplication.domain.auth;

import android.database.sqlite.SQLiteConstraintException;

import com.example.myapplication.data.UserDB;
import com.example.myapplication.data.UserRepository;

import java.util.function.LongSupplier;
public class LocalAuthService implements AuthService {
    private static final String INVALID = "Invalid username or password";

    private final UserRepository userRepo;
    private final SessionManager session;
    static final int MAX_FAILED_ATTEMPTS = 5;
    static final long LOCKOUT_MILLIS = 15 * 60 * 1000L; //15 Minutes
    static final int MIN_PASSWORD_LENGTH = 8;
    private final PasswordHasher hasher;
    private final LongSupplier clock; //current time

    private final byte[] dummySalt; //used to hash unknown usernames

    public LocalAuthService(UserRepository userRepo, SessionManager session, PasswordHasher hasher, LongSupplier clock) {
        this.userRepo = userRepo;
        this.session = session;
        this.hasher = hasher;
        this.clock = clock;
        this.dummySalt = hasher.newSalt();
    }

    @Override
    public AuthResult login(String username, String password) {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty() || password == null || password.isEmpty()) {
            return AuthResult.fail("Enter a username and password");
        }

        UserDB user = userRepo.findByUsername(name);
        if (user == null) {
            // Hash anyway so an unknown username takes as long as a wrong password;
            // otherwise response time would reveal which usernames exist.
            hasher.hash(password, dummySalt);
            return AuthResult.fail(INVALID);
        }

        long now = clock.getAsLong();
        if (user.lockedUntil > now) {
            return AuthResult.fail("Too many failed attempts. Try again later.");
        }

        if (!hasher.matches(password, user.salt, user.passwordHash)) {
            user.failedAttempts++;
            if (user.failedAttempts >= MAX_FAILED_ATTEMPTS) {
                user.lockedUntil = now + LOCKOUT_MILLIS;
                user.failedAttempts = 0;
            }
            userRepo.update(user);
            return AuthResult.fail(INVALID);
        }

        user.failedAttempts = 0;
        user.lockedUntil = 0;
        userRepo.update(user);
        session.start(user);
        return AuthResult.ok("Welcome, " + user.userName);
    }

    @Override
    public AuthResult register(String username, String password) {
        String name = username == null ? "" : username.trim();
        if (!name.matches("[A-Za-z0-9_.-]{3,30}")) {
            return AuthResult.fail("Username must be 3-30 letters, numbers, . _ or -");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            return AuthResult.fail("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (userRepo.findByUsername(name) != null) {
            return AuthResult.fail("That username is taken");
        }

        // The first account becomes the supervisor; everyone after is a technician.
        Role role = userRepo.count() == 0 ? Role.SUPERVISOR : Role.TECHNICIAN;

        byte[] salt = hasher.newSalt();
        byte[] hash = hasher.hash(password, salt);
        try {
            userRepo.insert(new UserDB(name, hash, salt, role.name()));
        } catch (SQLiteConstraintException e) {
            return AuthResult.fail("That username is taken");   // taken between the check and the insert
        }
        return AuthResult.ok("Account created as " + role.name().toLowerCase() + ". You can now log in.");
    }

    @Override
    public void logout() {
        session.end();
    }
}
