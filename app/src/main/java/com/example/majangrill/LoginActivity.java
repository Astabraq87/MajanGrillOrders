package com.example.majangrill;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Checks an email and password against the Users table. A manager is sent to the
 * admin screen and a customer to the order screen, so the same login form serves
 * both roles.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText edtEmail;
    private EditText edtPassword;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = new DatabaseHelper(this);

        edtEmail = findViewById(R.id.edtLoginEmail);
        edtPassword = findViewById(R.id.edtLoginPassword);
        Button btnLogin = findViewById(R.id.btnLogin);
        TextView txtGoRegister = findViewById(R.id.txtGoRegister);

        btnLogin.setOnClickListener(v -> attemptLogin());

        txtGoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }

    private void attemptLogin() {
        String email = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString();

        if (TextUtils.isEmpty(email)) {
            edtEmail.setError("Enter the email you registered with");
            edtEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("This is not a valid email address");
            edtEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            edtPassword.setError("Enter your password");
            edtPassword.requestFocus();
            return;
        }

        User account = db.findAccount(email, password);
        if (account == null) {
            // One message for both mistakes, so the form does not reveal which
            // emails exist in the database.
            Toast.makeText(this, "Email or password is not correct", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Welcome " + account.getFullName(), Toast.LENGTH_SHORT).show();

        Class<?> destination = account.isManager() ? AdminActivity.class : TransactionActivity.class;
        Intent intent = new Intent(this, destination);
        intent.putExtra(Keys.USER_ID, account.getId());
        intent.putExtra(Keys.USER_NAME, account.getFullName());
        intent.putExtra(Keys.USER_ROLE, account.getRole());
        startActivity(intent);

        // Both fields are emptied, not just the password. Back returns to this
        // screen, and leaving the address behind hands the next person at the
        // counter the previous user's identity.
        edtEmail.setText("");
        edtPassword.setText("");
    }
}
