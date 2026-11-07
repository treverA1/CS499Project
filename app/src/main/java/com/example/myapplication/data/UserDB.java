package com.example.myapplication.data;
import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;


@Entity(tableName = "Users", indices = {@Index(value = "userName", unique = true)})
public class UserDB {
    //Unique ID for each user
    @PrimaryKey(autoGenerate = true)
    public int id;
    @NonNull public String userName;
    @NonNull public byte[] passwordHash;
    @NonNull public byte[] salt;

    //Roles such as supervisor or technician
    @NonNull public String role;

    //Lockout tracking, 0 = not locked out
    public int failedAttempts;
    public long lockedUntil;

    //Phone number linked to user account for low-stock alerts
    public String phone;

    //creates new user account
    public UserDB(@NonNull String userName, @NonNull byte[] passwordHash, @NonNull byte[] salt, @NonNull String role){
        this.userName = userName;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.role = role;
    }
}