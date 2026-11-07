package com.example.myapplication.data;

import androidx.lifecycle.LiveData;

import java.util.List;

/*
The single access point for part data.
 */
public class PartRepository {
    private final ItemDao itemDao;

    public PartRepository(ItemDao itemDao){
        this.itemDao = itemDao;
    }

    public LiveData<List<ItemDB>> observeAll() {
        return itemDao.observeAllItems();
    }
    public LiveData<ItemDB> observeById(int id) {
        return itemDao.observeItemById(id);
    }

    public ItemDB findByName(String name) {
        return itemDao.getItemByName(name);
    }

    public ItemDB findByPartNumber(String pn) {
        return itemDao.getItemByPartNumber(pn);
    }

    public long insert(ItemDB part) {
        return itemDao.insertItem(part);
    }

    public void deactivate(int id) {
        itemDao.deactivate(id);
    }

    // return false if the quantity was already 0
    public boolean decrease(int id) {
        return itemDao.decreaseQty(id) == 1;
    }

    public void increase(int id) {
        itemDao.increaseQty(id);
    }
}
