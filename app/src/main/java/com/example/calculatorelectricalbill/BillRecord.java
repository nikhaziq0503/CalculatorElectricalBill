package com.example.calculatorelectricalbill;

// ====================================================================
// BillRecord.java  –  Plain Old Java Object (POJO) / Model Class
// ====================================================================
// This class acts as a data container (model) that mirrors one row in
// the "bills" database table.  By passing BillRecord objects between
// Activities (via Intent extras) and DatabaseHelper methods, we keep
// the code clean and type-safe instead of passing raw primitives.
//
// It is Serializable so that an entire object can be put into an
// Intent as an extra:
//   intent.putExtra("record", myRecord);   // ✔ works because Serializable
// ====================================================================

import java.io.Serializable;

public class BillRecord implements Serializable {

    // ── Fields (match the database columns exactly) ──────────────────
    private int    id;           // PRIMARY KEY (0 when not yet saved)
    private String month;        // e.g. "January"
    private double units;        // kWh consumed
    private double rebate;       // rebate % (0.0 – 5.0)
    private double totalCharge;  // calculated charge BEFORE rebate (RM)
    private double finalCost;    // charge AFTER rebate deduction (RM)

    // ----------------------------------------------------------------
    // CONSTRUCTORS
    // ----------------------------------------------------------------

    /**
     * Full constructor – used when loading a record from the database
     * (the id is already known).
     */
    public BillRecord(int id, String month, double units,
                      double rebate, double totalCharge, double finalCost) {
        this.id          = id;
        this.month       = month;
        this.units       = units;
        this.rebate      = rebate;
        this.totalCharge = totalCharge;
        this.finalCost   = finalCost;
    }

    /**
     * Constructor WITHOUT id – used when creating a new record before
     * it has been inserted into the database (id will be assigned by
     * SQLite's AUTOINCREMENT).
     */
    public BillRecord(String month, double units,
                      double rebate, double totalCharge, double finalCost) {
        this.id          = -1; // sentinel: "not yet saved"
        this.month       = month;
        this.units       = units;
        this.rebate      = rebate;
        this.totalCharge = totalCharge;
        this.finalCost   = finalCost;
    }

    // ----------------------------------------------------------------
    // GETTERS  (read-only access for Activities that only display data)
    // ----------------------------------------------------------------

    public int    getId()          { return id; }
    public String getMonth()       { return month; }
    public double getUnits()       { return units; }
    public double getRebate()      { return rebate; }
    public double getTotalCharge() { return totalCharge; }
    public double getFinalCost()   { return finalCost; }

    // ----------------------------------------------------------------
    // SETTERS  (used by DetailsActivity when the user edits a record)
    // ----------------------------------------------------------------

    public void setId(int id)                   { this.id = id; }
    public void setMonth(String month)           { this.month = month; }
    public void setUnits(double units)           { this.units = units; }
    public void setRebate(double rebate)         { this.rebate = rebate; }
    public void setTotalCharge(double charge)    { this.totalCharge = charge; }
    public void setFinalCost(double finalCost)   { this.finalCost = finalCost; }

    // ----------------------------------------------------------------
    // toString()  –  useful for Logcat debugging
    // ----------------------------------------------------------------

    @Override
    public String toString() {
        return "BillRecord{id=" + id
                + ", month='" + month + '\''
                + ", units=" + units
                + ", rebate=" + rebate + "%"
                + ", totalCharge=RM" + totalCharge
                + ", finalCost=RM" + finalCost + '}';
    }
}
