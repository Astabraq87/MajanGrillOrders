package com.example.majangrill;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The manager screen. Record fields open disabled and are edited through a dialog. */
public class AdminActivity extends AppCompatActivity {

    private DatabaseHelper db;

    private ListView lstOrders;
    private TextView txtSalesTotal;
    private EditText edtRecordId;
    private EditText edtRecordDetails;
    private EditText edtRecordQuantity;

    private static final String SELECTED_ORDER = "selected_order";

    private final List<Long> orderIds = new ArrayList<>();
    private OrderRow selectedOrder;

    /** The dialog on screen, so it can be let go of when the screen is rebuilt. */
    private AlertDialog openDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        db = new DatabaseHelper(this);

        String managerName = getIntent().getStringExtra(Keys.USER_NAME);
        TextView txtManager = findViewById(R.id.txtManagerName);
        txtManager.setText(getString(R.string.welcome_manager, managerName));

        txtSalesTotal = findViewById(R.id.txtSalesTotal);
        lstOrders = findViewById(R.id.lstOrders);

        edtRecordId = findViewById(R.id.edtRecordId);
        edtRecordDetails = findViewById(R.id.edtRecordDetails);
        edtRecordQuantity = findViewById(R.id.edtRecordQuantity);
        lockRecordFields();

        Button btnUpdate = findViewById(R.id.btnUpdate);
        Button btnDelete = findViewById(R.id.btnDelete);
        Button btnAddItem = findViewById(R.id.btnAddItem);
        Button btnRemoveItem = findViewById(R.id.btnRemoveItem);
        Button btnReport = findViewById(R.id.btnAdminReport);
        Button btnClose = findViewById(R.id.btnAdminClose);

        btnUpdate.setOnClickListener(v -> askForNewQuantity());
        btnDelete.setOnClickListener(v -> confirmDeleteOrder());
        btnAddItem.setOnClickListener(v -> showAddItemDialog());
        btnRemoveItem.setOnClickListener(v -> showRemoveItemDialog());
        btnReport.setOnClickListener(v -> openReport());
        btnClose.setOnClickListener(v -> confirmClose());

        if (savedInstanceState != null && savedInstanceState.containsKey(SELECTED_ORDER)) {
            showRecord(savedInstanceState.getLong(SELECTED_ORDER));
        }

        lstOrders.setOnItemClickListener((parent, view, position, id) -> {
            // When there are no orders the list still shows one row saying so.
            // That row has no id behind it, so the position must be checked
            // before it is used to look one up.
            if (position < orderIds.size()) {
                showRecord(orderIds.get(position));
            }
        });

        // refreshOrderList is not called here: onResume runs straight after
        // onCreate and would repeat the join and the SUM.
    }

    /**
     * The brief asks for the fields to be closed when the screen opens. They stay
     * closed for the whole session: the Update dialog is the only way in.
     */
    private void lockRecordFields() {
        edtRecordId.setEnabled(false);
        edtRecordDetails.setEnabled(false);
        edtRecordQuantity.setEnabled(false);
    }

    private void refreshOrderList() {
        orderIds.clear();
        List<String> lines = new ArrayList<>();

        try (Cursor cursor = db.selectAllOrders()) {
            while (cursor.moveToNext()) {
                long orderId = cursor.getLong(0);
                orderIds.add(orderId);
                lines.add(String.format(Locale.US, "#%d  %s%n%s  x%d  =  %.3f OMR",
                        orderId, cursor.getString(1), cursor.getString(2),
                        cursor.getInt(3), cursor.getDouble(4)));
            }
        }

        if (lines.isEmpty()) {
            lines.add("No orders have been placed yet");
        }

        lstOrders.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, lines));

        txtSalesTotal.setText(String.format(Locale.US,
                "Orders: %d        Sales: %.3f OMR", orderIds.size(), db.sumOfAllOrders()));
    }

    private void showRecord(long orderId) {
        selectedOrder = db.findOrder(orderId);
        if (selectedOrder == null) {
            Toast.makeText(this, "That order is no longer in the database",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        edtRecordId.setText(String.valueOf(selectedOrder.getId()));
        edtRecordDetails.setText(String.format("%s  |  %s",
                selectedOrder.getCustomerName(), selectedOrder.getItemName()));
        edtRecordQuantity.setText(String.valueOf(selectedOrder.getQuantity()));
    }

    /** UPDATE: an input box supplies the new quantity, then the row is rewritten. */
    private void askForNewQuantity() {
        if (selectedOrder == null) {
            Toast.makeText(this, "Choose an order from the list first",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        View box = LayoutInflater.from(this).inflate(R.layout.dialog_update_quantity, null);
        EditText edtNew = box.findViewById(R.id.edtNewQuantity);
        edtNew.setText(String.valueOf(selectedOrder.getQuantity()));

        openDialog = new AlertDialog.Builder(this)
                .setTitle("Update order #" + selectedOrder.getId())
                .setView(box)
                .setPositiveButton("Save", (dialog, which) ->
                        applyNewQuantity(edtNew.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void applyNewQuantity(String typed) {
        if (TextUtils.isEmpty(typed)) {
            Toast.makeText(this, "Nothing was typed, so the order is unchanged",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // The dialog is checked against the same rules as the order screen, so a
        // quantity the kitchen would refuse cannot arrive through the back door.
        String problem = OrderCalculator.quantityProblem(typed);
        if (problem != null) {
            Toast.makeText(this, problem, Toast.LENGTH_SHORT).show();
            return;
        }

        int quantity = Integer.parseInt(typed);
        int changed = db.updateOrderQuantity(selectedOrder.getId(), quantity,
                selectedOrder.getUnitPrice());

        if (changed == 0) {
            Toast.makeText(this, "No row was updated", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Order #" + selectedOrder.getId() + " updated",
                Toast.LENGTH_SHORT).show();
        showRecord(selectedOrder.getId());
        refreshOrderList();
    }

    /** DELETE: the row leaves the Orders table after the manager confirms. */
    private void confirmDeleteOrder() {
        if (selectedOrder == null) {
            Toast.makeText(this, "Choose an order from the list first",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        openDialog = new AlertDialog.Builder(this)
                .setTitle("Delete order #" + selectedOrder.getId())
                .setMessage("This removes the order from the database permanently.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    int removed = db.deleteOrder(selectedOrder.getId());
                    if (removed > 0) {
                        Toast.makeText(this, "Order deleted", Toast.LENGTH_SHORT).show();
                        clearRecordFields();
                        refreshOrderList();
                    } else {
                        Toast.makeText(this, "Nothing was deleted", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Keep", null)
                .show();
    }

    private void clearRecordFields() {
        selectedOrder = null;
        edtRecordId.setText("");
        edtRecordDetails.setText("");
        edtRecordQuantity.setText("");
    }

    /** A second INSERT path: the manager adds a dish to the MenuItems table. */
    private void showAddItemDialog() {
        View box = LayoutInflater.from(this).inflate(R.layout.dialog_add_item, null);
        EditText edtName = box.findViewById(R.id.edtItemName);
        EditText edtCategory = box.findViewById(R.id.edtItemCategory);
        EditText edtPrice = box.findViewById(R.id.edtItemPrice);

        openDialog = new AlertDialog.Builder(this)
                .setTitle("Add a dish to the menu")
                .setView(box)
                .setPositiveButton("Insert", (dialog, which) -> saveNewItem(
                        edtName.getText().toString().trim(),
                        edtCategory.getText().toString().trim(),
                        edtPrice.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveNewItem(String name, String category, String priceText) {
        if (name.length() < 3 || TextUtils.isEmpty(category)) {
            Toast.makeText(this, "The dish needs a name and a category",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "The price has to be a number such as 2.500",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (price <= 0) {
            Toast.makeText(this, "The price has to be more than zero",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        long newId = db.insertMenuItem(name, category, price);
        if (newId == -1) {
            Toast.makeText(this, "The dish was not added", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, name + " added to the menu", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Removing a dish shows the foreign key doing its work: once an order points
     * at the dish, SQLite refuses the delete and the exception is turned into a
     * message the manager can act on.
     */
    private void showRemoveItemDialog() {
        List<MenuEntry> menu = db.loadMenu();
        if (menu.isEmpty()) {
            Toast.makeText(this, "The menu is already empty", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[menu.size()];
        for (int i = 0; i < menu.size(); i++) {
            names[i] = menu.get(i).toString();
        }

        openDialog = new AlertDialog.Builder(this)
                .setTitle("Remove a dish")
                .setItems(names, (dialog, which) -> deleteItem(menu.get(which)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteItem(MenuEntry item) {
        try {
            int removed = db.deleteMenuItem(item.getId());
            if (removed > 0) {
                Toast.makeText(this, item.getName() + " removed", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Nothing was removed", Toast.LENGTH_SHORT).show();
            }
        } catch (SQLiteConstraintException e) {
            openDialog = new AlertDialog.Builder(this)
                    .setTitle("The dish is in use")
                    .setMessage(item.getName() + " appears in saved orders, so the database "
                            + "will not allow it to be deleted. Delete those orders first.")
                    .setPositiveButton("Understood", null)
                    .show();
        }
    }

    /** REPORT VIEW: every order in the restaurant, for the manager. */
    private void openReport() {
        Intent intent = new Intent(this, ReportActivity.class);
        intent.putExtra(Keys.USER_ID, getIntent().getLongExtra(Keys.USER_ID, -1));
        intent.putExtra(Keys.USER_NAME, getIntent().getStringExtra(Keys.USER_NAME));
        intent.putExtra(Keys.USER_ROLE, getIntent().getStringExtra(Keys.USER_ROLE));
        startActivity(intent);
    }

    private void confirmClose() {
        openDialog = new AlertDialog.Builder(this)
                .setTitle("Close the application")
                .setMessage("Do you want to leave the manager dashboard and exit?")
                .setPositiveButton("Close", (dialog, which) -> finishAffinity())
                .setNegativeButton("Stay", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Coming back from the report screen should show any change made there.
        refreshOrderList();
    }

    /** The three record fields stay read only until a row is picked. */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedOrder != null) {
            outState.putLong(SELECTED_ORDER, selectedOrder.getId());
        }
    }

    @Override
    protected void onDestroy() {
        if (openDialog != null && openDialog.isShowing()) {
            openDialog.dismiss();
        }
        openDialog = null;
        db.close();
        super.onDestroy();
    }
}
