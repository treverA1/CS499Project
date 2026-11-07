package com.example.myapplication.ui.inventory;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.viewmodel.CreationExtras;

import com.example.myapplication.InventoryApp;
import com.example.myapplication.data.ItemDB;
import com.example.myapplication.data.PartRepository;
import com.example.myapplication.ui.login.LoginViewModel;

import java.util.List;

public class InventoryViewModel extends ViewModel {

    private final LiveData<List<ItemDB>> parts;

    private InventoryViewModel(PartRepository partRepository){
     parts = partRepository.observeAll();
    }

    public final LiveData<List<ItemDB>> getParts(){
        return parts;
    }

    public static final ViewModelProvider.Factory FACTORY = new ViewModelProvider.Factory() {
        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass, @NonNull CreationExtras extras) {
            InventoryApp app = (InventoryApp) extras.get(ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY);
            return (T) new InventoryViewModel(app.partRepository);
        }
    };
}
