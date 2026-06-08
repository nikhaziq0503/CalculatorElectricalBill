package com.example.calculatorelectricalbill;

// ====================================================================
// DetailsActivity.java  –  Detail / Edit Screen
// ====================================================================
// Launched from HistoryActivity when the user taps a list row.
//
// The selected BillRecord is received as a Serializable Intent extra
// and its values are pre-populated into the editable fields.
//
// The user can:
//   • Edit Month, Units, and Rebate fields and tap "Update" to
//     recalculate and persist changes to the SQLite database.
//   • Tap "Delete" to remove the record after confirming via an
//     AlertDialog.
//
// After any update or delete, the Activity calls finish() so the user
// is returned to HistoryActivity, whose onResume() will reload the list.
// ====================================================================

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class DetailsActivity extends AppCompatActivity {

    // ── View references ───────────────────────────────────────────────
    private Spinner    spinnerDetailMonth;
    private EditText   etDetailUnits;
    private RadioGroup radioGroupDetailRebate;
    private TextView   tvDetailTotalCharge;
    private TextView   tvDetailFinalCost;
    private Button     btnUpdate;
    private Button     btnDelete;

    // ── State ─────────────────────────────────────────────────────────
    /** The record passed from HistoryActivity – we must not lose its ID. */
    private BillRecord currentRecord;

    /** Database helper for update and delete operations. */
    private DatabaseHelper dbHelper;

    // Tariff rate constants (duplicated from MainActivity for self-contained logic)
    private static final double RATE_TIER_1 = 0.218;
    private static final double RATE_TIER_2 = 0.334;
    private static final double RATE_TIER_3 = 0.516;
    private static final double RATE_TIER_4 = 0.546;

    // ----------------------------------------------------------------
    // LIFECYCLE
    // ----------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.title_details));
        }

        dbHelper = new DatabaseHelper(this);

        // ── Retrieve the BillRecord passed via Intent ────────────────
        // getSerializableExtra() retrieves the object we serialised in
        // HistoryActivity using intent.putExtra("record", selectedRecord)
        currentRecord = (BillRecord) getIntent().getSerializableExtra("record");

        if (currentRecord == null) {
            // Safety guard: should never happen, but finish gracefully
            Toast.makeText(this, "Error: No record data received.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialise views
        initViews();

        // Pre-populate fields with the received record's data
        populateFields();

        // Attach button listeners
        setListeners();
    }

    // ----------------------------------------------------------------
    // initViews()
    // ----------------------------------------------------------------

    private void initViews() {
        spinnerDetailMonth      = findViewById(R.id.spinnerDetailMonth);
        etDetailUnits           = findViewById(R.id.etDetailUnits);
        radioGroupDetailRebate  = findViewById(R.id.radioGroupDetailRebate);
        tvDetailTotalCharge     = findViewById(R.id.tvDetailTotalCharge);
        tvDetailFinalCost       = findViewById(R.id.tvDetailFinalCost);
        btnUpdate               = findViewById(R.id.btnUpdate);
        btnDelete               = findViewById(R.id.btnDelete);
    }

    // ----------------------------------------------------------------
    // populateFields()  –  pre-fill UI from currentRecord
    // ----------------------------------------------------------------

    /**
     * Fills every editable field with the values from currentRecord
     * so the user can see current data and modify only what they want.
     */
    private void populateFields() {

        // ── Month Spinner ─────────────────────────────────────────────
        // The months array in strings.xml is 0-indexed (Jan=0, Feb=1 …)
        // We need to find the position of the saved month string
        String[] months = getResources().getStringArray(R.array.months_array);
        for (int i = 0; i < months.length; i++) {
            if (months[i].equalsIgnoreCase(currentRecord.getMonth())) {
                spinnerDetailMonth.setSelection(i);
                break;
            }
        }

        // ── Units EditText ────────────────────────────────────────────
        etDetailUnits.setText(String.valueOf(currentRecord.getUnits()));

        // ── Rebate RadioGroup ─────────────────────────────────────────
        // Convert stored double (e.g. 3.0) to int (3) for radio selection
        int rebateInt = (int) currentRecord.getRebate();
        switch (rebateInt) {
            case 1: radioGroupDetailRebate.check(R.id.rbDetail1); break;
            case 2: radioGroupDetailRebate.check(R.id.rbDetail2); break;
            case 3: radioGroupDetailRebate.check(R.id.rbDetail3); break;
            case 4: radioGroupDetailRebate.check(R.id.rbDetail4); break;
            case 5: radioGroupDetailRebate.check(R.id.rbDetail5); break;
            default:radioGroupDetailRebate.check(R.id.rbDetail0); break;
        }

        // ── Result TextViews (read-only display of saved values) ──────
        tvDetailTotalCharge.setText(
                String.format(Locale.US, "RM %.2f", currentRecord.getTotalCharge()));
        tvDetailFinalCost.setText(
                String.format(Locale.US, "RM %.2f", currentRecord.getFinalCost()));
    }

    // ----------------------------------------------------------------
    // setListeners()
    // ----------------------------------------------------------------

    private void setListeners() {

        // ── Update button ─────────────────────────────────────────────
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onUpdateClicked();
            }
        });

        // ── Delete button ─────────────────────────────────────────────
        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDeleteConfirmationDialog();
            }
        });
    }

    // ----------------------------------------------------------------
    // onUpdateClicked()  –  validate, recalculate, persist
    // ----------------------------------------------------------------

    /**
     * Validates the edited inputs, recalculates the bill, updates the
     * BillRecord object, and calls DatabaseHelper.updateBill().
     */
    private void onUpdateClicked() {

        // ── Validate units ────────────────────────────────────────────
        String unitsText = etDetailUnits.getText().toString().trim();
        if (unitsText.isEmpty()) {
            etDetailUnits.setError(getString(R.string.error_units_empty));
            etDetailUnits.requestFocus();
            return;
        }

        double units = Double.parseDouble(unitsText);
        if (units < 1 || units > 1000) {
            etDetailUnits.setError(getString(R.string.error_units_range));
            etDetailUnits.requestFocus();
            return;
        }

        // ── Read updated values ───────────────────────────────────────
        String selectedMonth  = spinnerDetailMonth.getSelectedItem().toString();
        double rebatePercent  = getSelectedRebatePercent();

        // Recalculate with the new values
        double newTotalCharge = calculateTieredBill(units);
        double rebateAmount   = newTotalCharge * (rebatePercent / 100.0);
        double newFinalCost   = newTotalCharge - rebateAmount;

        // ── Update the currentRecord object ──────────────────────────
        // The id stays the same – we are updating an EXISTING row
        currentRecord.setMonth(selectedMonth);
        currentRecord.setUnits(units);
        currentRecord.setRebate(rebatePercent);
        currentRecord.setTotalCharge(newTotalCharge);
        currentRecord.setFinalCost(newFinalCost);

        // ── Persist to database ───────────────────────────────────────
        int rowsAffected = dbHelper.updateBill(currentRecord);

        if (rowsAffected > 0) {
            Toast.makeText(this,
                    getString(R.string.msg_update_ok),
                    Toast.LENGTH_SHORT).show();

            // Refresh the result display
            tvDetailTotalCharge.setText(
                    String.format(Locale.US, "RM %.2f", newTotalCharge));
            tvDetailFinalCost.setText(
                    String.format(Locale.US, "RM %.2f", newFinalCost));

            // Return to History so the list refreshes via onResume()
            finish();

        } else {
            Toast.makeText(this,
                    getString(R.string.msg_update_failed),
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ----------------------------------------------------------------
    // showDeleteConfirmationDialog()  –  AlertDialog before deleting
    // ----------------------------------------------------------------

    /**
     * Displays an AlertDialog asking the user to confirm the deletion.
     * This prevents accidental data loss from a misclick.
     */
    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_delete_title))
                .setMessage(getString(R.string.dialog_delete_msg))
                .setPositiveButton(getString(R.string.dialog_yes),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                // User confirmed – proceed with deletion
                                performDelete();
                            }
                        })
                .setNegativeButton(getString(R.string.dialog_no),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                // User cancelled – dismiss dialog, do nothing
                                dialog.dismiss();
                            }
                        })
                .setCancelable(true)
                .show();
    }

    // ----------------------------------------------------------------
    // performDelete()  –  delete the record from the database
    // ----------------------------------------------------------------

    private void performDelete() {
        int rowsDeleted = dbHelper.deleteBill(currentRecord.getId());

        if (rowsDeleted > 0) {
            Toast.makeText(this,
                    getString(R.string.msg_delete_ok),
                    Toast.LENGTH_SHORT).show();
            // Return to History; onResume() will reload without this record
            finish();
        } else {
            Toast.makeText(this,
                    getString(R.string.msg_delete_failed),
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ----------------------------------------------------------------
    // calculateTieredBill()  –  same logic as in MainActivity
    // ----------------------------------------------------------------

    private double calculateTieredBill(double units) {
        double total = 0.0;

        if (units <= 200) {
            total = units * RATE_TIER_1;
        } else if (units <= 300) {
            total  = 200 * RATE_TIER_1;
            total += (units - 200) * RATE_TIER_2;
        } else if (units <= 600) {
            total  = 200 * RATE_TIER_1;
            total += 100 * RATE_TIER_2;
            total += (units - 300) * RATE_TIER_3;
        } else {
            total  = 200 * RATE_TIER_1;
            total += 100 * RATE_TIER_2;
            total += 300 * RATE_TIER_3;
            total += (units - 600) * RATE_TIER_4;
        }

        return total;
    }

    // ----------------------------------------------------------------
    // getSelectedRebatePercent()  –  read RadioGroup in detail screen
    // ----------------------------------------------------------------

    private double getSelectedRebatePercent() {
        int checkedId = radioGroupDetailRebate.getCheckedRadioButtonId();
        if (checkedId == R.id.rbDetail1) return 1.0;
        if (checkedId == R.id.rbDetail2) return 2.0;
        if (checkedId == R.id.rbDetail3) return 3.0;
        if (checkedId == R.id.rbDetail4) return 4.0;
        if (checkedId == R.id.rbDetail5) return 5.0;
        return 0.0;
    }

    // ----------------------------------------------------------------
    // ActionBar back arrow
    // ----------------------------------------------------------------

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
