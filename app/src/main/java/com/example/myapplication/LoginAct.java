package com.example.myapplication;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginAct extends AppCompatActivity {

    EditText nameText;
    EditText passText;
    Button loginBtn;
    Button createBtn;
    AppDB loginDB;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login_layout);

        nameText = findViewById(R.id.nameText);
        passText = findViewById(R.id.passwordText);
        loginBtn = findViewById(R.id.buttonLogin);
        createBtn = findViewById(R.id.createLogin);

        loginDB = AppDB.getDatabase(this);

        loginBtn.setOnClickListener(v -> {
            String userName = nameText.getText().toString().trim();
            //fixed password be trimmed, oops
            String userPass = passText.getText().toString();

            if (userName.isEmpty() || userPass.isEmpty()) {
                //Popup bubble text to let user know of misinputs
                Toast.makeText(LoginAct.this, "Missing Username or Password", Toast.LENGTH_SHORT).show();
                return;
            }

            //login now requires user $ pass
            UserDB user = loginDB.userDao().login(userName, userPass);
            if (user == null) {
                //same message for unknown user or wrong password, so attackers can't tell which
                Toast.makeText(LoginAct.this, "Invalid Username or Password", Toast.LENGTH_SHORT).show();
                return;
            }

            startActivity(new Intent(this, InvAct.class));
            finish();
        });

        createBtn.setOnClickListener(v -> {
            String userName = nameText.getText().toString().trim();
            String userPass = passText.getText().toString();

            if (userName.isEmpty() || userPass.isEmpty()) {
                //Popup bubble text to let user know of misinputs
                Toast.makeText(LoginAct.this, "Missing Username or Password", Toast.LENGTH_SHORT).show();
                return;
            }

            if (loginDB.userDao().getUserByUserName(userName) != null) {
                Toast.makeText(LoginAct.this, "That username is taken", Toast.LENGTH_SHORT).show();
                return;
            }

            loginDB.userDao().insertUser(new UserDB(userName, userPass));
            Toast.makeText(LoginAct.this, "Account creation successful, please log in", Toast.LENGTH_SHORT).show();
        });
    }
}
