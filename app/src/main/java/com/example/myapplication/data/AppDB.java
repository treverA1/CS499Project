package com.example.myapplication.data;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import android.content.Context;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

//Create database table with using room
@Database(entities = {UserDB.class, ItemDB.class}, version = 3)
public abstract class AppDB extends RoomDatabase{

    //to insert users into the database
    public abstract UserDao userDao();

    public abstract ItemDao itemDao();

    private static AppDB INSTANCE;


    //Version 2->3 : adds part #s, reoirder levels, and "deactivation"
    //Existing items get placeholder part #s based on their ID, so every row is unique before the unique index is created
    static final Migration MIGRATION_2_3 = new Migration(2,3){
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db){
            db.execSQL("ALTER TABLE Items ADD COLUMN partNumber TEXT NOT NULL DEFAULT ''");
            db.execSQL("UPDATE Items SET partNumber = 'PN-' || printf('%05d', id)");
            db.execSQL("ALTER TABLE Items ADD COLUMN reorderLevel INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE Items ADD COLUMN active INTEGER NOT NULL DEFAULT 1");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_Items_partNumber ON Items (partNumber)");
        }
    };

    //Database creation
    public static AppDB getDatabase(Context context){
        if (INSTANCE == null){
            synchronized (AppDB.class){
                if (INSTANCE == null){
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(), AppDB.class,"user_db").addMigrations(MIGRATION_2_3).allowMainThreadQueries().build();
                }
            }
        }
        return INSTANCE;
    }
}
