package com.example.myapplication.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;


import com.example.myapplication.ui.RequireLoginActivity;
import com.example.myapplication.ui.inventory.InventoryActivity;
import com.example.myapplication.R;

public class LoginActivity extends RequireLoginActivity {

    private LoginViewModel viewModel;
    private EditText nameText;
    private EditText passText;
    private Button loginBtn;
    private Button createBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login_layout);

        nameText = findViewById(R.id.nameText);
        passText = findViewById(R.id.passwordText);
        loginBtn = findViewById(R.id.buttonLogin);
        createBtn = findViewById(R.id.createLogin);

        viewModel = new ViewModelProvider(this, LoginViewModel.FACTORY).get(LoginViewModel.class);

        loginBtn.setOnClickListener(v -> {
            String userName = nameText.getText().toString().trim();
            //fixed password be trimmed, oops
            String userPass = passText.getText().toString();
            viewModel.login(userName, userPass);
        });

        createBtn.setOnClickListener(v -> {
            String userName = nameText.getText().toString().trim();
            String userPass = passText.getText().toString();
            viewModel.register(userName, userPass);
        });

        viewModel.getState().observe(this, this::render);
    }

    private void render(LoginUiState state){
        boolean working = state.status == LoginUiState.Status.WORKING;
        loginBtn.setEnabled(!working);
        createBtn.setEnabled(!working);

        switch (state.status) {
            case LOGGED_IN:
                startActivity(new Intent(this, InventoryActivity.class));
                finish();
                break;

            case MESSAGE:
                Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show();
                viewModel.messageShown();
                break;

            default:
                break;
        }
    }
}
