package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.data.AppDB;
import com.example.myapplication.data.ItemDB;

public class InvManAct extends AppCompatActivity {
    EditText itemName;
    EditText partNumberText;
    TextView itemData;
    Button incBtn;
    Button decBtn;
    Button delBtn;

    Button returnBtn;

    Button SMSBtn;

    Button addBtn;

    AppDB itemDataBase;
    ItemDB currItem;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.edit_cell);

        itemDataBase = AppDB.getDatabase(this);

        itemName = findViewById(R.id.itemView);
        itemData = findViewById(R.id.itemData);
        incBtn = findViewById(R.id.incBtn);
        decBtn = findViewById(R.id.decBtn);
        delBtn = findViewById(R.id.Delete);
        addBtn = findViewById(R.id.Add);
        returnBtn = findViewById(R.id.returnBtn);
        SMSBtn = findViewById(R.id.messageBtn);

        itemName.addTextChangedListener(new TextWatcher(){

            @Override
            //This will change the text in the textView for the specific item you looked up
            public void afterTextChanged(Editable s) {
                String name = s.toString();
                currItem = itemDataBase.itemDao().getItemByName(name);

                if (currItem != null){
                    showItem(currItem);

                }
                else{
                    itemData.setText("Item Not Found");
                }
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

        });

        //increase amount of item
        incBtn.setOnClickListener(v -> {
            if (currItem != null){
                itemDataBase.itemDao().increaseQty(currItem.id);
                refreshItem();
            }
        });

        //decrease
        decBtn.setOnClickListener(v -> {
            if (currItem != null){
                itemDataBase.itemDao().decreaseQty(currItem.id);
                refreshItem();
            }
        });

        //delete
        delBtn.setOnClickListener(v -> {
            if (currItem != null) {
                return;
            }
            //Removal confirmation
            new AlertDialog.Builder(this).setTitle("Remove part?").setMessage("Remove " + currItem.itemName + " (" + currItem.partNumber + ") from inventory?")
                    .setPositiveButton("Remove", (dialog, which) -> {

                        itemDataBase.itemDao().deactivate(currItem.id);
                        itemData.setText("Item removed");
                        itemName.setText("");
                        currItem = null;

                    }).setNegativeButton("Cancel", null).show();
        });

        addBtn.setOnClickListener(v -> {

            String newItemName = itemName.getText().toString().trim();
            String partNumber = partNumberText.getText().toString().trim().toUpperCase();

            if (newItemName.isEmpty() || partNumber.isEmpty()){
                itemData.setText("Enter item name and part number");
                return;
            }

            if (itemDataBase.itemDao().getItemByPartNumber(partNumber) != null) {
                itemData.setText("Part number " + partNumber + " is already in use");
                return;
            }

            ItemDB newItem = new ItemDB (partNumber, newItemName, 1, "Unknown");
            newItem.id = (int)itemDataBase.itemDao().insertItem(newItem);
            currItem = newItem;
            showItem(newItem);

        });

        //allows return to same inventory status without creating a new instance
        returnBtn.setOnClickListener(v -> {
            finish();
        });

        SMSBtn.setOnClickListener(v -> {
            Intent btnIntent = new Intent(InvManAct.this, SMSAct.class);
            startActivity(btnIntent);
        });

    }

    //method to show item to user
    private void showItem(ItemDB item){
        itemData.setText("Item: " + item.partNumber + "\nItem: " + item.itemName + "\nQty: " + item.itemQuant + "\nLocation: " + item.itemLoc);
    }

    //function for refreshing the app whenever a change is made
    private void refreshItem() {
        currItem = itemDataBase.itemDao().getItemByName(currItem.itemName);
        showItem(currItem);
    }
}
