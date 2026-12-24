package com.example.majangrill;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Report View. The same INNER JOIN feeds both readers: the manager gets every
 * order, while a customer gets the same query narrowed by her own user_id.
 */
public class ReportActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        DatabaseHelper db = new DatabaseHelper(this);

        long userId = getIntent().getLongExtra(Keys.USER_ID, -1);
        String role = getIntent().getStringExtra(Keys.USER_ROLE);
        boolean managerView = "manager".equals(role);

        TextView txtTitle = findViewById(R.id.txtReportTitle);
        TextView txtSummary = findViewById(R.id.txtReportSummary);
        ListView lstReport = findViewById(R.id.lstReport);
        Button btnBack = findViewById(R.id.btnReportBack);

        txtTitle.setText(managerView
                ? R.string.report_title_manager
                : R.string.report_title_customer);

        Cursor cursor = managerView ? db.selectAllOrders() : db.selectOrdersOfCustomer(userId);

        List<String> lines = new ArrayList<>();
        int records = 0;
        double sum = 0;
        try (cursor) {
            while (cursor.moveToNext()) {
                records++;
                lines.add(String.format(Locale.US,
                        "Order #%d  -  %s%n%s%nQuantity: %d%nTotal: %.3f OMR%n%s",
                        cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getInt(3), cursor.getDouble(4), cursor.getString(5)));
                sum += cursor.getDouble(4);
            }
        }

        if (lines.isEmpty()) {
            lines.add("There are no records to display");
        }

        lstReport.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lines));

        txtSummary.setText(String.format(Locale.US, "Records: %d        Value: %.3f OMR",
                records, sum));

        btnBack.setOnClickListener(v -> finish());

        // The screen reads once and never again, so the connection does
        // not need to stay open for the life of the activity.
        db.close();
    }
}
