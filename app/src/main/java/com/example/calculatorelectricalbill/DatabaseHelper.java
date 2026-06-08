package com.example.calculatorelectricalbill;

// ====================================================================
// DatabaseHelper.java
// ====================================================================
// This class extends SQLiteOpenHelper to manage our local SQLite
// database.  It follows the traditional (non-Room) approach required
// by the syllabus.
//
// Responsibilities:
//   • Create the "bills" table on first install (onCreate).
//   • Upgrade the schema gracefully (onUpgrade).
//   • Provide CRUD helper methods used by all Activities.
// ====================================================================

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    // ----------------------------------------------------------------
    // DATABASE CONSTANTS
    // ----------------------------------------------------------------

    /** Name of the SQLite database file stored on the device. */
    private static final String DATABASE_NAME = "electrical_bill.db";

    /**
     * Schema version.  Increment this whenever the table structure
     * changes so that onUpgrade() is triggered automatically.
     */
    private static final int DATABASE_VERSION = 1;

    // ── Table & Column names ──────────────────────────────────────────
    public static final String TABLE_BILLS      = "bills";
    public static final String COL_ID           = "id";          // INTEGER PRIMARY KEY
    public static final String COL_MONTH        = "month";       // TEXT  e.g. "January"
    public static final String COL_UNITS        = "units";       // REAL  kWh consumed
    public static final String COL_REBATE       = "rebate";      // REAL  rebate % (0‒5)
    public static final String COL_TOTAL_CHARGE = "total_charge";// REAL  RM before rebate
    public static final String COL_FINAL_COST   = "final_cost";  // REAL  RM after rebate

    // Tag used for Logcat messages
    private static final String TAG = "DatabaseHelper";

    // ----------------------------------------------------------------
    // SQL STATEMENTS
    // ----------------------------------------------------------------

    /**
     * CREATE TABLE statement.
     * id          – auto-incremented primary key
     * month       – the billing month name (e.g. "March")
     * units       – number of kWh used (stored as REAL for precision)
     * rebate      – rebate percentage applied
     * total_charge– bill total before rebate
     * final_cost  – bill total after rebate deduction
     */
    private static final String CREATE_TABLE_BILLS =
            "CREATE TABLE " + TABLE_BILLS + " ("
                    + COL_ID           + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_MONTH        + " TEXT NOT NULL, "
                    + COL_UNITS        + " REAL NOT NULL, "
                    + COL_REBATE       + " REAL NOT NULL, "
                    + COL_TOTAL_CHARGE + " REAL NOT NULL, "
                    + COL_FINAL_COST   + " REAL NOT NULL"
                    + ");";

    // ----------------------------------------------------------------
    // CONSTRUCTOR
    // ----------------------------------------------------------------

    /**
     * Standard SQLiteOpenHelper constructor.
     *
     * @param context Application context passed in from an Activity.
     */
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // ----------------------------------------------------------------
    // LIFECYCLE CALLBACKS
    // ----------------------------------------------------------------

    /**
     * Called the very first time the database is created on the device.
     * We simply execute our CREATE TABLE statement here.
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_BILLS);
        Log.d(TAG, "Database and table created successfully.");
    }

    /**
     * Called when DATABASE_VERSION is incremented.
     * For simplicity (and to satisfy the assignment scope) we drop the
     * old table and recreate it.  In a production app you would
     * write ALTER TABLE migrations instead.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "Upgrading database from version " + oldVersion
                + " to " + newVersion + ". Old data will be erased.");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILLS);
        onCreate(db);
    }

    // ================================================================
    // C R U D   M E T H O D S
    // ================================================================

    // ----------------------------------------------------------------
    // CREATE – Insert a new bill record
    // ----------------------------------------------------------------

    /**
     * Inserts a new BillRecord row into the "bills" table.
     *
     * @param record A BillRecord object containing all field values.
     * @return       The row ID of the newly inserted row, or -1 on failure.
     *
     * How it works:
     *   1. We call getWritableDatabase() to open (or create) the DB
     *      in read/write mode.
     *   2. ContentValues acts like a Map<String, Object> to hold the
     *      column→value pairs we want to insert.
     *   3. db.insert() executes the SQL INSERT and returns the new row ID.
     */
    public long insertBill(BillRecord record) {
        // getWritableDatabase() opens the DB for writing
        SQLiteDatabase db = this.getWritableDatabase();

        // Build the column→value map
        ContentValues values = new ContentValues();
        values.put(COL_MONTH,        record.getMonth());
        values.put(COL_UNITS,        record.getUnits());
        values.put(COL_REBATE,       record.getRebate());
        values.put(COL_TOTAL_CHARGE, record.getTotalCharge());
        values.put(COL_FINAL_COST,   record.getFinalCost());

        // Execute the insert; returns new row ID or -1 on error
        long newRowId = db.insert(TABLE_BILLS, null, values);

        db.close(); // Always close the database connection when done
        Log.d(TAG, "insertBill() → row ID: " + newRowId);
        return newRowId;
    }

    // ----------------------------------------------------------------
    // READ – Retrieve all bill records
    // ----------------------------------------------------------------

    /**
     * Fetches every row from the "bills" table, ordered newest first
     * (descending by id).
     *
     * @return A List of BillRecord objects (empty list if no rows exist).
     *
     * How it works:
     *   1. getReadableDatabase() opens the DB for reading.
     *   2. db.query() is the type-safe alternative to rawQuery().
     *      Parameters: table, columns[], selection, selectionArgs[],
     *                  groupBy, having, orderBy.
     *   3. We iterate the Cursor (think of it as a result-set pointer)
     *      and build BillRecord objects from each row.
     */
    public List<BillRecord> getAllBills() {
        List<BillRecord> billList = new ArrayList<>();

        // Open database in read-only mode (more efficient for reads)
        SQLiteDatabase db = this.getReadableDatabase();

        // Query all columns, all rows, ordered by id descending
        Cursor cursor = db.query(
                TABLE_BILLS,    // table name
                null,           // null = SELECT *  (all columns)
                null,           // WHERE clause (null = no filter)
                null,           // WHERE arguments
                null,           // GROUP BY
                null,           // HAVING
                COL_ID + " DESC" // ORDER BY id DESC (newest first)
        );

        // Iterate through each row in the result set
        if (cursor != null && cursor.moveToFirst()) {
            do {
                // cursor.getColumnIndex() finds the column position by name
                BillRecord record = new BillRecord(
                        cursor.getInt(   cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_MONTH)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_UNITS)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_REBATE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_TOTAL_CHARGE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_FINAL_COST))
                );
                billList.add(record);
            } while (cursor.moveToNext()); // advance to next row

            cursor.close(); // Always close the Cursor to free resources
        }

        db.close();
        Log.d(TAG, "getAllBills() → returned " + billList.size() + " records.");
        return billList;
    }

    // ----------------------------------------------------------------
    // READ – Retrieve a single record by its ID
    // ----------------------------------------------------------------

    /**
     * Fetches one specific bill record by its primary key (id).
     *
     * @param id The row id to look up.
     * @return   The matching BillRecord, or null if not found.
     */
    public BillRecord getBillById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();

        // Use selection + selectionArgs to filter by ID.
        // Using "?" placeholders prevents SQL injection.
        Cursor cursor = db.query(
                TABLE_BILLS,
                null,
                COL_ID + " = ?",          // WHERE id = ?
                new String[]{String.valueOf(id)}, // bind the actual value
                null, null, null
        );

        BillRecord record = null;
        if (cursor != null && cursor.moveToFirst()) {
            record = new BillRecord(
                    cursor.getInt(   cursor.getColumnIndexOrThrow(COL_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_MONTH)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_UNITS)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_REBATE)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_TOTAL_CHARGE)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_FINAL_COST))
            );
            cursor.close();
        }

        db.close();
        return record;
    }

    public int updateBill(BillRecord record) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_MONTH,        record.getMonth());
        values.put(COL_UNITS,        record.getUnits());
        values.put(COL_REBATE,       record.getRebate());
        values.put(COL_TOTAL_CHARGE, record.getTotalCharge());
        values.put(COL_FINAL_COST,   record.getFinalCost());

        // WHERE clause targets the specific row
        int rowsAffected = db.update(
                TABLE_BILLS,
                values,
                COL_ID + " = ?",
                new String[]{String.valueOf(record.getId())}
        );

        db.close();
        Log.d(TAG, "updateBill() → rows affected: " + rowsAffected);
        return rowsAffected;
    }



    public int deleteBill(int id) {
        SQLiteDatabase db = this.getWritableDatabase();

        int rowsDeleted = db.delete(
                TABLE_BILLS,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );

        db.close();
        Log.d(TAG, "deleteBill(id=" + id + ") → rows deleted: " + rowsDeleted);
        return rowsDeleted;
    }
}
