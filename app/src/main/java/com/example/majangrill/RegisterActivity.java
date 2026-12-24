package com.example.majangrill;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Creates a customer account. Every field is checked before the INSERT runs, and
 * the email is checked against the table as well, because the Users table has a
 * UNIQUE constraint on it.
 */
public class RegisterActivity extends AppCompatActivity {

    private EditText edtName;
    private EditText edtEmail;
    private EditText edtPhone;
    private EditText edtPassword;
    private EditText edtConfirm;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);

        edtName = findViewById(R.id.edtRegName);
        edtEmail = findViewById(R.id.edtRegEmail);
        edtPhone = findViewById(R.id.edtRegPhone);
        edtPassword = findViewById(R.id.edtRegPassword);
        edtConfirm = findViewById(R.id.edtRegConfirm);

        Button btnRegister = findViewById(R.id.btnRegister);
        Button btnClear = findViewById(R.id.btnRegClear);
        Button btnBack = findViewById(R.id.btnRegBack);

        btnRegister.setOnClickListener(v -> saveAccount());
        btnClear.setOnClickListener(v -> clearForm());
        btnBack.setOnClickListener(v -> finish());
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }

    private void saveAccount() {
        String name = edtName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String password = edtPassword.getText().toString();
        String confirm = edtConfirm.getText().toString();

        if (!isFormValid(name, email, phone, password, confirm)) {
            return;
        }

        if (db.isEmailTaken(email)) {
            edtEmail.setError("This email already has an account");
            edtEmail.requestFocus();
            return;
        }

        long newId = db.registerCustomer(name, email, phone, password);
        if (newId == -1) {
            Toast.makeText(this, "The account could not be saved", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Account created. Your customer number is " + newId,
                Toast.LENGTH_LONG).show();
        clearForm();
        finish();
    }

    /** All five checks, kept apart from the INSERT so each rule is easy to read. */
    private boolean isFormValid(String name, String email, String phone,
                                String password, String confirm) {
        if (name.length() < 3) {
            edtName.setError("Write your full name");
            edtName.requestFocus();
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Example: fatima@gmail.com");
            edtEmail.requestFocus();
            return false;
        }
        // Omani mobile numbers are eight digits and begin with 7 or 9.
        if (!phone.matches("[79][0-9]{7}")) {
            edtPhone.setError("Eight digits starting with 7 or 9");
            edtPhone.requestFocus();
            return false;
        }
        if (password.length() < 6) {
            edtPassword.setError("At least six characters");
            edtPassword.requestFocus();
            return false;
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")) {
            edtPassword.setError("Mix letters and numbers");
            edtPassword.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(confirm) || !password.equals(confirm)) {
            edtConfirm.setError("The two passwords are different");
            edtConfirm.requestFocus();
            return false;
        }
        return true;
    }

    private void clearForm() {
        edtName.setText("");
        edtEmail.setText("");
        edtPhone.setText("");
        edtPassword.setText("");
        edtConfirm.setText("");
        edtName.requestFocus();
    }
}
