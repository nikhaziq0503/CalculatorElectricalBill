package com.example.calculatorelectricalbill;


import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // ----------------------------------------------------------------
    // VIEW REFERENCES  (populated via findViewById in onCreate)
    // ----------------------------------------------------------------
    private Spinner      spinnerMonth;
    private EditText     editTextUnits;
    private RadioGroup   radioGroupRebate;
    private TextView     tvTotalCharge;
    private TextView     tvFinalCost;
    private Button       btnCalculate;
    private Button       btnSave;
    private Button       btnHistory;
    private Button       btnAbout;

    // ----------------------------------------------------------------
    // STATE VARIABLES
    // ----------------------------------------------------------------

    /**
     * Holds the most recently calculated result so that "Save" knows
     * what to store.  It is null when no calculation has been done yet
     * (or when the user clears/changes input after a calculation).
     */
    private BillRecord latestCalculation = null;

    /** DatabaseHelper instance used for the insert operation. */
    private DatabaseHelper dbHelper;

    // ----------------------------------------------------------------
    // TARIFF CONSTANTS  (sen per kWh, converted to RM as decimals)
    // ----------------------------------------------------------------
    private static final double RATE_TIER_1 = 0.218; // 21.8 sen – first 200 kWh
    private static final double RATE_TIER_2 = 0.334; // 33.4 sen – next  100 kWh (201‒300)
    private static final double RATE_TIER_3 = 0.516; // 51.6 sen – next  300 kWh (301‒600)
    private static final double RATE_TIER_4 = 0.546; // 54.6 sen – above 600 kWh

    // ----------------------------------------------------------------
    // LIFECYCLE
    // ----------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // inflate activity_main.xml

        // Set the ActionBar title (also defined in AndroidManifest,
        // but setting here makes it explicit)
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.app_name));
        }

        // Initialise the database helper
        dbHelper = new DatabaseHelper(this);

        // Wire up all views using the traditional findViewById() approach
        initViews();

        // Attach click listeners to buttons
        setListeners();
    }

    private void initViews() {
        spinnerMonth     = findViewById(R.id.spinnerMonth);
        editTextUnits    = findViewById(R.id.editTextUnits);
        radioGroupRebate = findViewById(R.id.radioGroupRebate);
        tvTotalCharge    = findViewById(R.id.tvTotalCharge);
        tvFinalCost      = findViewById(R.id.tvFinalCost);
        btnCalculate     = findViewById(R.id.btnCalculate);
        btnSave          = findViewById(R.id.btnSave);
        btnHistory       = findViewById(R.id.btnHistory);
        btnAbout         = findViewById(R.id.btnAbout);
    }

    // ----------------------------------------------------------------
    // setListeners()  –  attach all click / change listeners
    // ----------------------------------------------------------------

    private void setListeners() {

        // ── Calculate button ─────────────────────────────────────────
        btnCalculate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onCalculateClicked();
            }
        });

        // ── Save button ───────────────────────────────────────────────
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSaveClicked();
            }
        });

        // ── History navigation ────────────────────────────────────────
        btnHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start HistoryActivity using an explicit Intent
                Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
                startActivity(intent);
            }
        });

        // ── About navigation ─────────────────────────────────────────
        btnAbout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, AboutActivity.class);
                startActivity(intent);
            }
        });
    }

    // ----------------------------------------------------------------
    // onCalculateClicked()  –  validate inputs, run calculation
    // ----------------------------------------------------------------

    /**
     * Triggered when the user presses "Calculate".
     *
     * Steps:
     *  1. Read the selected month from the Spinner.
     *  2. Validate the units EditText (must be 1 – 1000).
     *  3. Read the rebate % from the RadioGroup.
     *  4. Run the tiered billing calculation.
     *  5. Display the results in the result TextViews on screen.
     *  6. Store a BillRecord in latestCalculation for optional saving.
     */
    private void onCalculateClicked() {

        // Step 1 – Read selected month (Spinner returns a String item)
        String selectedMonth = spinnerMonth.getSelectedItem().toString();

        // Step 2 – Validate units input
        String unitsText = editTextUnits.getText().toString().trim();

        if (unitsText.isEmpty()) {
            // Show an inline error message on the EditText widget
            editTextUnits.setError(getString(R.string.error_units_empty));
            editTextUnits.requestFocus();
            return; // abort calculation
        }

        double units = Double.parseDouble(unitsText);

        // Range check: must be 1 – 1000 as per specification
        if (units < 1 || units > 1000) {
            editTextUnits.setError(getString(R.string.error_units_range));
            editTextUnits.requestFocus();
            return;
        }

        // Step 3 – Read selected rebate percentage from RadioGroup
        double rebatePercent = getSelectedRebatePercent();

        // Step 4 – Perform the tiered billing calculation
        double totalCharge = calculateTieredBill(units);

        // Apply the rebate: reduce total by rebate% of the total
        // e.g. 5% rebate on RM100 → RM100 - RM5 = RM95
        double rebateAmount = totalCharge * (rebatePercent / 100.0);
        double finalCost    = totalCharge - rebateAmount;

        // Step 5 – Display results in the TextViews
        // Locale.US ensures "." is used as decimal separator in all regions
        tvTotalCharge.setText(String.format(Locale.US, "RM %.2f", totalCharge));
        tvFinalCost.setText(  String.format(Locale.US, "RM %.2f", finalCost));

        // Step 6 – Cache the result for the Save button
        latestCalculation = new BillRecord(
                selectedMonth,
                units,
                rebatePercent,
                totalCharge,
                finalCost
        );
    }

    private double calculateTieredBill(double units) {
        double total = 0.0;

        // ── Tier 1 : 0 – 200 kWh ─────────────────────────────────────
        if (units <= 200) {
            // All units fall within the first tier
            total = units * RATE_TIER_1;
        }
        // ── Tier 2 : 201 – 300 kWh ───────────────────────────────────
        else if (units <= 300) {
            total  = 200 * RATE_TIER_1;              // first 200 kWh at tier 1
            total += (units - 200) * RATE_TIER_2;    // remainder at tier 2
        }
        // ── Tier 3 : 301 – 600 kWh ───────────────────────────────────
        else if (units <= 600) {
            total  = 200 * RATE_TIER_1;              // first 200 kWh
            total += 100 * RATE_TIER_2;              // next  100 kWh
            total += (units - 300) * RATE_TIER_3;    // remainder at tier 3
        }
        // ── Tier 4 : above 600 kWh ───────────────────────────────────
        else {
            total  = 200 * RATE_TIER_1;              // first 200 kWh
            total += 100 * RATE_TIER_2;              // next  100 kWh
            total += 300 * RATE_TIER_3;              // next  300 kWh
            total += (units - 600) * RATE_TIER_4;    // anything above 600
        }

        return total;
    }

    // ----------------------------------------------------------------
    // getSelectedRebatePercent()  –  read RadioGroup selection
    // ----------------------------------------------------------------

    /**
     * Reads which RadioButton is currently checked in the rebate group
     * and returns the corresponding percentage as a double.
     *
     * @return rebate % (0.0, 1.0, 2.0, 3.0, 4.0, or 5.0)
     */
    private double getSelectedRebatePercent() {
        // Get the ID of the currently checked RadioButton
        int checkedId = radioGroupRebate.getCheckedRadioButtonId();

        // Map each RadioButton ID to its rebate value
        if (checkedId == R.id.rb1) return 1.0;
        if (checkedId == R.id.rb2) return 2.0;
        if (checkedId == R.id.rb3) return 3.0;
        if (checkedId == R.id.rb4) return 4.0;
        if (checkedId == R.id.rb5) return 5.0;

        return 0.0; // default: rb0 or no selection
    }

    // ----------------------------------------------------------------
    // onSaveClicked()  –  persist latest calculation to SQLite
    // ----------------------------------------------------------------

    /**
     * Triggered when the user presses "Save to Database".
     *
     * Checks that a calculation exists, then calls DatabaseHelper to
     * insert the BillRecord.  Displays a Toast to confirm success or
     * failure.
     */
    private void onSaveClicked() {
        // Guard: user must calculate before saving
        if (latestCalculation == null) {
            Toast.makeText(this,
                    getString(R.string.error_calculate_first),
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Delegate the insert to DatabaseHelper
        long rowId = dbHelper.insertBill(latestCalculation);

        if (rowId != -1) {
            // Success: rowId is the new primary key assigned by SQLite
            Toast.makeText(this,
                    getString(R.string.msg_saved_ok),
                    Toast.LENGTH_SHORT).show();

            // Clear latestCalculation so the user can't double-save
            latestCalculation = null;

        } else {
            // -1 indicates an insert failure
            Toast.makeText(this,
                    getString(R.string.msg_save_failed),
                    Toast.LENGTH_SHORT).show();
        }
    }
}
