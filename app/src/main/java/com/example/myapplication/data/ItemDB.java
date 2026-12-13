package com.example.myapplication.data;
import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.Index;
import androidx.room.ColumnInfo;

//partNumber is what the barcode encodes and must be unique
@Entity(tableName = "Items", indices = {@Index(value = "partNumber", unique = true)})
public class ItemDB {

    //Unique ID for each item
    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    @ColumnInfo(defaultValue  = "")
    public String partNumber = "";
    public String itemName;
    public int itemQuant;
    public String itemLoc;

    //Quantity at or below which a low stock alert is sent
    @ColumnInfo(defaultValue = "0")
    public int reorderLevel;

    //items no longer used in the system but kept for history purposes
    @ColumnInfo(defaultValue = "1")
    public boolean active = true;

    public ItemDB(@NonNull String partNumber, String itemName, int itemQuant, String itemLoc){
        this.partNumber = partNumber;
        this.itemName = itemName;
        this.itemQuant = itemQuant;
        this.itemLoc = itemLoc;
    }
}