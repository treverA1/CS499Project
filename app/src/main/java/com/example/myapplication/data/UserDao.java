package com.example.myapplication.data;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface UserDao {

    @Query("SELECT * FROM Users WHERE userName= :userName")
    UserDB getUserByUserName(String userName);

    @Query("SELECT COUNT(*) FROM Users")
    int countUsers();

    //Throws if the userName already exists (unique index)
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertUser(UserDB user);

    @Update
    void updateUser(UserDB user);

}
