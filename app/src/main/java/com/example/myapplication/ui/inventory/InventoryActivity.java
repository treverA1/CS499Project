package com.example.myapplication.ui.inventory;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;


import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.ui.RequireLoginActivity;
import com.example.myapplication.ui.manage.ManagePartActivity;
import com.example.myapplication.R;
import com.example.myapplication.data.AppDB;
import com.example.myapplication.data.ItemDB;

import java.util.List;


//Inventory list, shows live list of parts; tapping one opens it
public class InventoryActivity extends RequireLoginActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setContentView(R.layout.inventory_layout);

        RecyclerView partList = findViewById(R.id.gridRecyclerView);
        partList.setLayoutManager(new LinearLayoutManager(this));
        partList.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        PartListAdapter adapter = new PartListAdapter(this::openPart);
        partList.setAdapter(adapter);

        InventoryViewModel viewModel = new ViewModelProvider(this, InventoryViewModel.FACTORY).get(InventoryViewModel.class);
        viewModel.getParts().observe(this, adapter::submitList);

        Button manageBtn = findViewById(R.id.manageBtn);
        manageBtn.setOnClickListener(v -> startActivity(new Intent(this, ManagePartActivity.class)));
    }

    private void openPart(ItemDB part) {
        Intent intent = new Intent(this, ManagePartActivity.class);
        intent.putExtra(ManagePartActivity.EXTRA_PART_ID, part.id);
        startActivity(intent);
    }
}