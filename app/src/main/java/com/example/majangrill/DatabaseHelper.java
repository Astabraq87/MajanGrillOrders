package com.example.majangrill;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Every SQLite operation in the application passes through this class. */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "MajanGrillDB";
    private static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /**
     * SQLite on Android ignores foreign keys unless they are switched on for
     * each connection, so without this method the Orders table would accept a
     * customer id that does not exist.
     */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE Users (" +
                "user_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "full_name TEXT NOT NULL, " +
                "email TEXT NOT NULL UNIQUE, " +
                "phone TEXT NOT NULL, " +
                "password_hash TEXT NOT NULL, " +
                "role TEXT NOT NULL DEFAULT 'customer')");

        db.execSQL("CREATE TABLE MenuItems (" +
                "item_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "item_name TEXT NOT NULL, " +
                "category TEXT NOT NULL, " +
                "unit_price REAL NOT NULL)");

        db.execSQL("CREATE TABLE Orders (" +
                "order_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "item_id INTEGER NOT NULL, " +
                "quantity INTEGER NOT NULL, " +
                "order_date TEXT NOT NULL, " +
                "subtotal REAL NOT NULL, " +
                "vat_amount REAL NOT NULL, " +
                "total REAL NOT NULL, " +
                "FOREIGN KEY(user_id) REFERENCES Users(user_id), " +
                "FOREIGN KEY(item_id) REFERENCES MenuItems(item_id))");

        insertStartingMenu(db);
        insertManagerAccount(db);
    }

    /** Orders are dropped before MenuItems and Users because they hold the foreign keys. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS Orders");
        db.execSQL("DROP TABLE IF EXISTS MenuItems");
        db.execSQL("DROP TABLE IF EXISTS Users");
        onCreate(db);
    }

    /** The twelve dishes the restaurant starts with. */
    private void insertStartingMenu(SQLiteDatabase db) {
        addStartingItem(db, "Shuwa Plate", "Rice dishes", 3.500);
        addStartingItem(db, "Majboos Laham", "Rice dishes", 2.800);
        addStartingItem(db, "Mandi Dajaj Half", "Rice dishes", 2.200);
        addStartingItem(db, "Mishkak Skewers", "Grills", 1.500);
        addStartingItem(db, "Samak Mashwi Kingfish", "Grills", 4.200);
        addStartingItem(db, "Harees", "Starters", 1.200);
        addStartingItem(db, "Thareed Lahm", "Starters", 1.800);
        addStartingItem(db, "Luqaimat with Date Syrup", "Desserts", 0.800);
        addStartingItem(db, "Omani Halwa Portion", "Desserts", 1.000);
        addStartingItem(db, "Qahwa Omani with Dates", "Drinks", 0.500);
        addStartingItem(db, "Karak Tea", "Drinks", 0.300);
        addStartingItem(db, "Fresh Lime and Mint", "Drinks", 0.700);
    }

    private void addStartingItem(SQLiteDatabase db, String name, String category, double price) {
        ContentValues row = new ContentValues();
        row.put("item_name", name);
        row.put("category", category);
        row.put("unit_price", price);
        db.insert("MenuItems", null, row);
    }

    /** Creates the manager account on first run, since Register only makes customers. */
    private void insertManagerAccount(SQLiteDatabase db) {
        ContentValues row = new ContentValues();
        row.put("full_name", "Astabraq Al Maawali");
        row.put("email", "astabraq@majangrill.om");
        row.put("phone", "97451382");
        row.put("password_hash", PasswordUtil.hash("Majan@2026"));
        row.put("role", "manager");
        db.insert("Users", null, row);
    }

    // ------------------------------------------------------------------
    // Users: register and login
    // ------------------------------------------------------------------

    public boolean isEmailTaken(String email) {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT user_id FROM Users WHERE email = ?", new String[]{email})) {
            return cursor.moveToFirst();
        }
    }

    /** Returns the new user_id, or -1 when the email is already registered. */
    public long registerCustomer(String fullName, String email, String phone, String password) {
        ContentValues row = new ContentValues();
        row.put("full_name", fullName);
        row.put("email", email);
        row.put("phone", phone);
        row.put("password_hash", PasswordUtil.hash(password));
        row.put("role", "customer");
        return getWritableDatabase().insert("Users", null, row);
    }

    /** Returns the matching account, or null when the email and password do not match a row. */
    public User findAccount(String email, String password) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT user_id, full_name, role FROM Users " +
                        "WHERE email = ? AND password_hash = ?",
                new String[]{email, PasswordUtil.hash(password)});

        try (cursor) {
            if (cursor.moveToFirst()) {
                return new User(cursor.getLong(0), cursor.getString(1),
                        cursor.getString(2));
            }
            return null;
        }
    }

    // ------------------------------------------------------------------
    // MenuItems
    // ------------------------------------------------------------------

    public List<MenuEntry> loadMenu() {
        List<MenuEntry> menu = new ArrayList<>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT item_id, item_name, category, unit_price FROM MenuItems " +
                        "ORDER BY category, item_name", null);
        try (cursor) {
            while (cursor.moveToNext()) {
                menu.add(new MenuEntry(cursor.getLong(0), cursor.getString(1),
                        cursor.getString(2), cursor.getDouble(3)));
            }
        }
        return menu;
    }

    public long insertMenuItem(String name, String category, double price) {
        ContentValues row = new ContentValues();
        row.put("item_name", name);
        row.put("category", category);
        row.put("unit_price", price);
        return getWritableDatabase().insert("MenuItems", null, row);
    }

    /**
     * Throws SQLiteConstraintException when customers have already ordered the
     * item, because the foreign key in Orders still points at it. The Admin
     * screen catches that and explains the refusal instead of crashing.
     */
    public int deleteMenuItem(long itemId) {
        return getWritableDatabase().delete("MenuItems", "item_id = ?",
                new String[]{String.valueOf(itemId)});
    }

    // ------------------------------------------------------------------
    // Orders
    // ------------------------------------------------------------------

    public long insertOrder(long userId, long itemId, int quantity, String orderDate,
                            double subtotal, double vatAmount, double total) {
        ContentValues row = new ContentValues();
        row.put("user_id", userId);
        row.put("item_id", itemId);
        row.put("quantity", quantity);
        row.put("order_date", orderDate);
        row.put("subtotal", subtotal);
        row.put("vat_amount", vatAmount);
        row.put("total", total);
        return getWritableDatabase().insert("Orders", null, row);
    }

    /**
     * The report query that joins all three tables. INNER JOIN is correct here
     * because an order always has both a customer and a menu item, so no row is
     * lost by requiring both matches.
     */
    public Cursor selectAllOrders() {
        return getReadableDatabase().rawQuery(
                "SELECT Orders.order_id, Users.full_name, MenuItems.item_name, " +
                        "Orders.quantity, Orders.total, Orders.order_date " +
                        "FROM Orders " +
                        "INNER JOIN Users ON Orders.user_id = Users.user_id " +
                        "INNER JOIN MenuItems ON Orders.item_id = MenuItems.item_id " +
                        "ORDER BY Orders.order_id DESC", null);
    }

    public Cursor selectOrdersOfCustomer(long userId) {
        return getReadableDatabase().rawQuery(
                "SELECT Orders.order_id, Users.full_name, MenuItems.item_name, " +
                        "Orders.quantity, Orders.total, Orders.order_date " +
                        "FROM Orders " +
                        "INNER JOIN Users ON Orders.user_id = Users.user_id " +
                        "INNER JOIN MenuItems ON Orders.item_id = MenuItems.item_id " +
                        "WHERE Orders.user_id = ? " +
                        "ORDER BY Orders.order_id DESC",
                new String[]{String.valueOf(userId)});
    }

    /** Reads one order together with the unit price needed to recalculate it. */
    public OrderRow findOrder(long orderId) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT Orders.order_id, Users.full_name, MenuItems.item_name, " +
                        "MenuItems.unit_price, Orders.quantity, Orders.total " +
                        "FROM Orders " +
                        "INNER JOIN Users ON Orders.user_id = Users.user_id " +
                        "INNER JOIN MenuItems ON Orders.item_id = MenuItems.item_id " +
                        "WHERE Orders.order_id = ?",
                new String[]{String.valueOf(orderId)});

        try (cursor) {
            if (cursor.moveToFirst()) {
                return new OrderRow(cursor.getLong(0), cursor.getString(1),
                        cursor.getString(2), cursor.getDouble(3), cursor.getInt(4),
                        cursor.getDouble(5));
            }
            return null;
        }
    }

    /**
     * Changing the quantity changes the money as well, so the three amounts are
     * worked out again from the stored unit price rather than left stale.
     */
    public int updateOrderQuantity(long orderId, int newQuantity, double unitPrice) {
        double subtotal = OrderCalculator.subtotal(newQuantity, unitPrice);
        double vatAmount = OrderCalculator.vat(subtotal);
        double total = OrderCalculator.total(newQuantity, unitPrice);

        ContentValues row = new ContentValues();
        row.put("quantity", newQuantity);
        row.put("subtotal", subtotal);
        row.put("vat_amount", vatAmount);
        row.put("total", total);

        return getWritableDatabase().update("Orders", row, "order_id = ?",
                new String[]{String.valueOf(orderId)});
    }

    public int deleteOrder(long orderId) {
        return getWritableDatabase().delete("Orders", "order_id = ?",
                new String[]{String.valueOf(orderId)});
    }

    public double sumOfAllOrders() {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(total), 0) FROM Orders", null);
        try (cursor) {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        }
    }
}
