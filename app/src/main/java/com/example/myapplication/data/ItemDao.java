package com.example.myapplication.data;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ItemDao {

    @Query("SELECT * FROM Items WHERE id = :id")
    ItemDB getItemByID(int id);

    @Query("SELECT * FROM Items WHERE partNumber = :partNumber LIMIT 1")
    ItemDB getItemByPartNumber(String partNumber);

    @Query("SELECT * FROM Items WHERE itemName = :name LIMIT 1")
    ItemDB getItemByName(String name);

    @Query("UPDATE Items SET itemQuant = itemQuant + 1 WHERE id = :id")
    int increaseQty(int id);

    //only succeeds if there is stock
    @Query("UPDATE Items SET itemQuant = itemQuant - 1 WHERE id = :id")
    int decreaseQty(int id);

    //part "deactivated" but remains for recordkeeping
    @Query("UPDATE Items SET active = 0 WHERE id = :id")
    int deactivate(int id);

    //Throws an exception if the part number already exists
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insertItem(ItemDB item);

    //Observed queries: Room runs these in the background and re-sends the result automatically when the table changes
    @Query("SELECT * FROM Items WHERE active = 1 ORDER BY itemName")
    LiveData<List<ItemDB>> observeAllItems();

    @Query("SELECT * FROM Items WHERE id = :id")
    LiveData<ItemDB> observeItemById(int id);

}