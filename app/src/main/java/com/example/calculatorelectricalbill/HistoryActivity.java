package com.example.calculatorelectricalbill;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    // ── View references ───────────────────────────────────────────────
    private ListView listViewHistory;
    private TextView tvHistoryEmpty;

    // ── Adapter & data ────────────────────────────────────────────────
    private BillAdapter  adapter;
    private List<BillRecord> billList;

    // ── Database helper ───────────────────────────────────────────────
    private DatabaseHelper dbHelper;

    // ----------------------------------------------------------------
    // LIFECYCLE
    // ----------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Show a back arrow in the ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.title_history));
        }

        dbHelper = new DatabaseHelper(this);

        // Find views by ID (traditional approach – no ViewBinding)
        listViewHistory = findViewById(R.id.listViewHistory);
        tvHistoryEmpty  = findViewById(R.id.tvHistoryEmpty);

        // Attach the item click listener ONCE in onCreate
        listViewHistory.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view,
                                    int position, long id) {
                // Retrieve the BillRecord at the clicked position
                BillRecord selectedRecord = adapter.getItem(position);

                if (selectedRecord != null) {
                    // Open DetailsActivity, passing the full BillRecord.
                    // BillRecord implements Serializable so it can travel
                    // through an Intent extra.
                    Intent intent = new Intent(
                            HistoryActivity.this, DetailsActivity.class);
                    intent.putExtra("record", selectedRecord);
                    startActivity(intent);
                }
            }
        });
    }

    /**
     * onResume() is called every time this Activity becomes visible –
     * including when the user navigates BACK from DetailsActivity.
     * By loading the list here (not just in onCreate), we ensure the
     * list is always up-to-date after an edit or delete.
     */
    @Override
    protected void onResume() {
        super.onResume();
        loadBillsFromDatabase();
    }

    // ----------------------------------------------------------------
    // loadBillsFromDatabase()
    // ----------------------------------------------------------------

    /**
     * Fetches all records from SQLite and populates the ListView.
     * Toggles the empty-state TextView when there are no records.
     */
    private void loadBillsFromDatabase() {
        // Fetch all rows from the "bills" table
        billList = dbHelper.getAllBills();

        if (billList.isEmpty()) {
            // Show the "no records" message; hide the list
            tvHistoryEmpty.setVisibility(View.VISIBLE);
            listViewHistory.setVisibility(View.GONE);
        } else {
            // Hide the message; show the populated list
            tvHistoryEmpty.setVisibility(View.GONE);
            listViewHistory.setVisibility(View.VISIBLE);

            if (adapter == null) {
                // First load: create the adapter and attach it to the ListView
                adapter = new BillAdapter(this, billList);
                listViewHistory.setAdapter(adapter);
            } else {
                // Subsequent loads (after returning from DetailsActivity):
                // update the adapter's data set and redraw the list
                adapter.clear();
                adapter.addAll(billList);
                adapter.notifyDataSetChanged();
            }
        }
    }

    // ----------------------------------------------------------------
    // Handle ActionBar back button
    // ----------------------------------------------------------------

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Pressing the back arrow in the ActionBar = finish()
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
