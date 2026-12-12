package com.example.myapplication;

public class OriginalSearchFunction {
    itemName.addTextChangedListener(new TextWatcher(){

        @Override
        public void afterTextChanged(Editable s) {
            String name = s.toString();
            currItem = itemDataBase.itemDao().getItemByName(name);

            if (currItem != null){
                itemData.setText("Item: " + currItem.itemName + "\nQty: " + currItem.itemQuant + "\n Location: " + currItem.itemLoc);

            }
            else{
                itemData.setText("Item Not Found");
            }
        }
}
