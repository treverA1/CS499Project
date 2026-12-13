package com.example.myapplication.data;


/*
The single access point for user data.
 */
public class UserRepository {
    private final UserDao userDao;

    public UserRepository(UserDao userDao){
        this.userDao = userDao;
    }

    public UserDB findByUsername(String username) {
        return userDao.getUserByUserName(username);
    }

    public void insert(UserDB user){
        userDao.insertUser(user);
    }

    public int count(){
        return userDao.countUsers();
    }

    public void update(UserDB user){
        userDao.updateUser(user);
    }
}
