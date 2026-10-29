package com.example.myapplication.ui.login;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.viewmodel.CreationExtras;

import com.example.myapplication.InventoryApp;
import com.example.myapplication.domain.auth.AuthResult;
import com.example.myapplication.domain.auth.AuthService;

import java.util.concurrent.Executor;

public class LoginViewModel extends ViewModel {
    private final AuthService authService;
    private final Executor executor;
    private final MutableLiveData<LoginUiState> state = new MutableLiveData<>(LoginUiState.idle());

    public LoginViewModel(AuthService authService, Executor executor){
        this.authService = authService;
        this.executor = executor;
    }

    public LiveData<LoginUiState> getState() {
        return state;
    }
    public void login(String username, String password){
        state.setValue(LoginUiState.working());
        executor.execute(() -> {
            AuthResult result = authService.login(username, password);
            state.postValue(result.success ? LoginUiState.loggedIn() :  LoginUiState.message(result.message));
        });
    }

    public void register(String username, String password){
        state.setValue(LoginUiState.working());
        executor.execute(() -> {
            AuthResult result = authService.register(username, password);
            state.postValue(LoginUiState.message(result.message));
        });
    }

    //Called after message is show, so it doesn't reappear when the screen rotates
    public void messageShown() {

        state.setValue(LoginUiState.idle());
    }

    //tells android how to build this viewmodel
    public static final ViewModelProvider.Factory FACTORY = new ViewModelProvider.Factory() {
        @NonNull
        @Override
        public <T extends androidx.lifecycle.ViewModel> T create(@NonNull Class<T> modelClass, @NonNull CreationExtras extras) {
            InventoryApp app = (InventoryApp) extras.get(ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY);
            return (T) new LoginViewModel(app.authService, app.ioExecutor);
        }
    };


}
