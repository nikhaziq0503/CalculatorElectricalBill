package com.example.calculatorelectricalbill;

// ====================================================================
// BillAdapter.java  –  Custom ArrayAdapter for the History ListView
// ====================================================================
// Android's built-in ArrayAdapter only supports simple string lists.
// Because we need to display data from BillRecord objects AND use a
// custom layout (list_item_bill.xml), we write our own adapter.
//
// Key concepts:
//   • ArrayAdapter<BillRecord> – typed generic adapter
//   • getView()   – called by ListView for each visible row
//   • ViewHolder  – caches the child View references to avoid repeated
//                   expensive calls to findViewById() during scrolling
// ====================================================================

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

public class BillAdapter extends ArrayAdapter<BillRecord> {

    // LayoutInflater converts XML layouts into real View objects
    private final LayoutInflater inflater;

    // ----------------------------------------------------------------
    // CONSTRUCTOR
    // ----------------------------------------------------------------

    /**
     * @param context  The Activity context (needed for inflation & resources).
     * @param billList The list of BillRecord objects to display.
     */
    public BillAdapter(Context context, List<BillRecord> billList) {
        // We pass 0 as the resource ID because we override getView() fully
        super(context, 0, billList);
        this.inflater = LayoutInflater.from(context);
    }

    // ----------------------------------------------------------------
    // ViewHolder  –  performance optimisation
    // ----------------------------------------------------------------

    /**
     * ViewHolder is a small static inner class that caches the TextView
     * references found inside each list row.
     *
     * Without ViewHolder: every call to getView() would call
     * row.findViewById() which is a slow tree search.
     *
     * With ViewHolder: we do the search ONCE per row and store the
     * result as a tag on the View.  Subsequent re-uses of the same
     * recycled View just cast the tag back out – O(1) lookup.
     */
    private static class ViewHolder {
        TextView tvMonth;
        TextView tvFinalCost;
    }

    // ----------------------------------------------------------------
    // getView()  –  called by ListView for each row
    // ----------------------------------------------------------------

    /**
     * Returns the View for one list item at a given position.
     *
     * @param position    Index in the data list.
     * @param convertView A recycled View that can be reused (may be null).
     * @param parent      The ListView that contains this row.
     * @return            The inflated and populated row View.
     */
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            // No recycled view available: inflate a brand-new row from XML
            convertView = inflater.inflate(R.layout.list_item_bill, parent, false);

            // Find and cache the TextViews inside this row
            holder = new ViewHolder();
            holder.tvMonth     = convertView.findViewById(R.id.tvItemMonth);
            holder.tvFinalCost = convertView.findViewById(R.id.tvItemFinalCost);

            // Attach the holder to the view so we can retrieve it later
            convertView.setTag(holder);

        } else {
            // Reuse the recycled view – retrieve its cached ViewHolder
            holder = (ViewHolder) convertView.getTag();
        }

        // ── Bind data to views ────────────────────────────────────────
        BillRecord record = getItem(position); // getItem() from ArrayAdapter

        if (record != null) {
            holder.tvMonth.setText(record.getMonth());
            holder.tvFinalCost.setText(
                    String.format(Locale.US, "RM %.2f", record.getFinalCost())
            );
        }

        return convertView;
    }
}
