package com.example.calculatorelectricalbill;

import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.text.Spanned;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AboutActivity extends AppCompatActivity {

    // ── View references ───────────────────────────────────────────────
    private TextView tvInstructions;

    // ----------------------------------------------------------------
    // LIFECYCLE
    // ----------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        // Show the back arrow in the ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.title_about));
        }

        // Find the instructions TextView
        tvInstructions = findViewById(R.id.tvInstructions);

        // ── Render HTML in the instructions string ────────────────────
        // The string resource contains <b> tags (e.g. <b>Calculate</b>).
        // TextView won't render these as bold unless we call Html.fromHtml().
        //
        // Html.fromHtml() was deprecated in API 24; the new overload takes
        // a flags argument.  We branch based on the device's API level.
        String rawHtml = getString(R.string.about_instructions);
        Spanned styledText;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // API 24+: use the newer overload with FROM_HTML_MODE_LEGACY
            styledText = Html.fromHtml(rawHtml, Html.FROM_HTML_MODE_LEGACY);
        } else {
            // API < 24: use the deprecated (but still functional) overload
            styledText = Html.fromHtml(rawHtml);
        }

        tvInstructions.setText(styledText);
    }

    // ----------------------------------------------------------------
    // Handle ActionBar back arrow
    // ----------------------------------------------------------------

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish(); // close this Activity, return to previous screen
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
