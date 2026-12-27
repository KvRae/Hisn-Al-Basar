package com.kvrae.faraj;

import android.app.Activity;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.ScrollView;
import java.io.IOException;

/** Shows the drawn contact list full screen, for checking the blur by eye. */
public class ChatActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ImageView image = new ImageView(this);
        image.setAdjustViewBounds(true);
        image.setPadding(0, 0, 0, 1200);
        try {
            image.setImageBitmap(BitmapFactory.decodeStream(getAssets().open("chat.png")));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(image);
        setContentView(scroll);
    }
}
