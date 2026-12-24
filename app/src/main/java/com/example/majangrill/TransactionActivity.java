package com.example.majangrill;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The transaction screen a customer uses. Calculate works out the money,
 * INSERT stores the order, Reset empties the form, Report View opens the list of
 * saved orders and Close leaves the application.
 */
public class TransactionActivity extends AppCompatActivity {

    private Spinner spnItem;
    private EditText edtQuantity;
    private TextView txtUnitPrice;
    private TextView txtBreakdown;
    private TextView txtConverted;
    private TextView txtWelcome;

    /** Reads the daily rate. The order data never leaves the device. */
    private final ExchangeRateService rates = new ExchangeRateService();

    private DatabaseHelper db;
    private long customerId;
    private String customerName;

    /** Holds the result of the last Calculate so INSERT saves the same numbers. */
    private boolean calculated = false;
    private double subtotal;
    private double vatAmount;
    private double total;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction);

        db = new DatabaseHelper(this);
        customerId = getIntent().getLongExtra(Keys.USER_ID, -1);
        customerName = getIntent().getStringExtra(Keys.USER_NAME);

        spnItem = findViewById(R.id.spnItem);
        edtQuantity = findViewById(R.id.edtQuantity);
        txtUnitPrice = findViewById(R.id.txtUnitPrice);
        txtBreakdown = findViewById(R.id.txtBreakdown);
        txtConverted = findViewById(R.id.txtConverted);
        txtWelcome = findViewById(R.id.txtWelcome);

        Button btnCalculate = findViewById(R.id.btnCalculate);
        Button btnInsert = findViewById(R.id.btnInsert);
        Button btnReset = findViewById(R.id.btnReset);
        Button btnReport = findViewById(R.id.btnReportView);
        Button btnClose = findViewById(R.id.btnClose);

        txtWelcome.setText(getString(R.string.welcome_customer, customerName));

        loadMenuIntoSpinner();

        // A new dish or a new quantity makes the old total wrong, so the result
        // is cleared and INSERT is blocked until Calculate runs again.
        spnItem.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view,
                                       int position, long id) {
                showUnitPrice();
                invalidateCalculation();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                // Nothing to do: the spinner always keeps one dish selected.
            }
        });

        // Watching the text, not the focus. A focus listener only fires when the
        // field is entered, and tapping a button does not move focus away from
        // it, so editing the quantity after pressing Calculate used to leave the
        // old amount marked as still valid.
        edtQuantity.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                invalidateCalculation();
            }
        });

        btnCalculate.setOnClickListener(v -> calculate());
        btnInsert.setOnClickListener(v -> insertOrder());
        btnReset.setOnClickListener(v -> resetForm());
        btnReport.setOnClickListener(v -> openReport());
        btnClose.setOnClickListener(v -> confirmClose());
    }

    private void loadMenuIntoSpinner() {
        List<MenuEntry> menu = db.loadMenu();
        ArrayAdapter<MenuEntry> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, menu);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnItem.setAdapter(adapter);
        showUnitPrice();
    }

    private MenuEntry selectedItem() {
        return (MenuEntry) spnItem.getSelectedItem();
    }

    private void showUnitPrice() {
        MenuEntry item = selectedItem();
        if (item == null) {
            txtUnitPrice.setText(R.string.price_placeholder);
            return;
        }
        txtUnitPrice.setText(String.format(Locale.US, "Unit price: %.3f OMR", item.getUnitPrice()));
    }

    /** Calculate: subtotal, then 5% VAT on it, then the amount the customer pays. */
    private void calculate() {
        MenuEntry item = selectedItem();
        if (item == null) {
            Toast.makeText(this, "The menu is empty, so nothing can be ordered",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String typed = edtQuantity.getText().toString().trim();
        String problem = OrderCalculator.quantityProblem(typed);
        if (problem != null) {
            edtQuantity.setError(problem);
            edtQuantity.requestFocus();
            return;
        }

        int quantity = Integer.parseInt(typed);
        subtotal = OrderCalculator.subtotal(quantity, item.getUnitPrice());
        vatAmount = OrderCalculator.vat(subtotal);
        total = OrderCalculator.total(quantity, item.getUnitPrice());
        calculated = true;

        txtBreakdown.setText(String.format(Locale.US,
                "%d x %.3f = %.3f OMR%nVAT 5%% = %.3f OMR%nAmount to pay = %.3f OMR",
                quantity, item.getUnitPrice(), subtotal, vatAmount, total));

        showAmountInDollars(total);
    }

    /** Asks the web service for the rate, then shows the total in Dollars as well. */
    private void showAmountInDollars(final double amountInRials) {
        txtConverted.setVisibility(View.GONE);
        rates.fetchUsdRate(new ExchangeRateService.Callback() {
            @Override
            public void onRate(double rialsToDollars) {
                if (!calculated) {
                    return;   // the quantity changed while the reply was coming
                }
                double dollars = ExchangeRateService.toDollars(
                        amountInRials, rialsToDollars);
                txtConverted.setText(String.format(Locale.US,
                        "About %.2f USD at today's rate of %.3f", dollars, rialsToDollars));
                txtConverted.setVisibility(View.VISIBLE);
            }

            @Override
            public void onUnavailable(String reason) {
                txtConverted.setVisibility(View.GONE);
            }
        });
    }

    /** INSERT: the calculated order becomes a row in the Orders table. */
    private void insertOrder() {
        if (!calculated) {
            Toast.makeText(this, "Press Calculate first so the amount is known",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        MenuEntry item = selectedItem();
        if (item == null) {
            Toast.makeText(this, "The menu is empty, so nothing can be ordered",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // The quantity is read and checked again here rather than trusted from
        // the last Calculate. The amount shown on screen and the amount written
        // to the table have to come from the same number.
        String typed = edtQuantity.getText().toString().trim();
        String problem = OrderCalculator.quantityProblem(typed);
        if (problem != null) {
            edtQuantity.setError(problem);
            edtQuantity.requestFocus();
            return;
        }

        int quantity = Integer.parseInt(typed);
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());

        long orderId = db.insertOrder(customerId, item.getId(), quantity, now,
                subtotal, vatAmount, total);

        if (orderId == -1) {
            Toast.makeText(this, "The order was not saved", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Order number " + orderId + " saved", Toast.LENGTH_LONG).show();
        resetForm();
    }

    /** Reset: clears the quantity and the result, and returns to the first dish. */
    private void resetForm() {
        edtQuantity.setText("");
        edtQuantity.setError(null);
        if (spnItem.getAdapter() != null && spnItem.getAdapter().getCount() > 0) {
            spnItem.setSelection(0);
        }
        invalidateCalculation();
        showUnitPrice();
        edtQuantity.requestFocus();
    }

    private void invalidateCalculation() {
        calculated = false;
        txtConverted.setVisibility(View.GONE);
        subtotal = 0;
        vatAmount = 0;
        total = 0;
        txtBreakdown.setText(R.string.breakdown_placeholder);
    }

    /** Report View: the customer sees her own orders, joined with the dish names. */
    private void openReport() {
        Intent intent = new Intent(this, ReportActivity.class);
        intent.putExtra(Keys.USER_ID, customerId);
        intent.putExtra(Keys.USER_NAME, customerName);
        intent.putExtra(Keys.USER_ROLE, "customer");
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        // One connection pool is opened per screen, and Android warns in the
        // log when one is left behind, so each screen closes its own.
        db.close();
        rates.shutdown();
        super.onDestroy();
    }

    /** Close: asks first, because a wrong tap would throw away a typed order. */
    private void confirmClose() {
        new AlertDialog.Builder(this)
                .setTitle("Close the application")
                .setMessage("Do you want to leave Majan Grill now?")
                .setPositiveButton("Close", (dialog, which) -> finishAffinity())
                .setNegativeButton("Stay", null)
                .show();
    }
}
