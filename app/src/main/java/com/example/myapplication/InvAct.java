package com.example.myapplication;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;


import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.data.AppDB;
import com.example.myapplication.data.ItemDB;

import java.util.List;

public class  InvAct extends AppCompatActivity {

    RecyclerView recyclerView;
    Button manageBtn;

    List<ItemDB> itemList;

    InvCellAdapt cellAdapt;
    AppDB invDB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.inventory_layout);

        recyclerView = findViewById(R.id.gridRecyclerView);
        manageBtn = findViewById(R.id.manageBtn);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        invDB = AppDB.getDatabase(this);

        loadItems();

        manageBtn.setOnClickListener(v -> {
            Intent btnIntent = new Intent(InvAct.this, InvManAct.class);
            startActivity(btnIntent);
        });
    }

    //load items from database
    protected void loadItems() {
        itemList = invDB.itemDao().getAllItems();
        cellAdapt = new InvCellAdapt(itemList);
        recyclerView.setAdapter(cellAdapt);
    }

    @Override
    //run on first launch and every time you come back
    protected void onResume(){
        super.onResume();
        loadItems();
    }
}