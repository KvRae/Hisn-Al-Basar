package com.kvrae.faraj;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

/** Harmless pages, three deep, for checking that a detection backs out of an app. Java: no Kotlin runtime here. */
public class BackStackActivity extends Activity {
    private int depth;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        depth = getIntent().getIntExtra("depth", 1);
        TextView text = new TextView(this);
        text.setTextSize(40);
        text.setPadding(80, 300, 80, 80);
        text.setText("Faraj test page " + depth);
        setContentView(text);
        Log.i("FarajPage", "open " + depth);
        if (state == null && depth < 3) {
            startActivity(new Intent(this, BackStackActivity.class).putExtra("depth", depth + 1));
        }
    }

    @Override protected void onDestroy() {
        Log.i("FarajPage", "closed " + depth);
        super.onDestroy();
    }
}
