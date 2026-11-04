package com.abgstudios.chattingo;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.graphics.drawable.GradientDrawable;

public class MainActivity extends Activity {

    int navy = Color.rgb(12, 15, 38);
    int purple = Color.rgb(115, 55, 230);
    int white = Color.WHITE;

    LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(28, 30, 28, 30);

        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{navy, Color.rgb(35, 15, 75)}
        );
        root.setBackground(bg);

        TextView logo = new TextView(this);
        logo.setText("●  ●  ●");
        logo.setTextSize(35);
        logo.setTextColor(white);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo);

        TextView title = new TextView(this);
        title.setText("Chattingo");
        title.setTextSize(36);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(white);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 20, 0, 5);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Connect. Chat. Share.");
        subtitle.setTextSize(16);
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        TextView welcome = new TextView(this);
        welcome.setText("Welcome to Chattingo");
        welcome.setTextSize(23);
        welcome.setTypeface(null, Typeface.BOLD);
        welcome.setTextColor(white);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(0, 65, 0, 25);
        root.addView(welcome);

        Button login = createButton("Login");
        root.addView(login);

        Button signup = createButton("Create Account");
        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, 55);
        params.topMargin = 15;
        root.addView(signup, params);

        setContentView(root);
    }

    private Button createButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(16);
        button.setTextColor(white);
        button.setAllCaps(false);
        button.setBackgroundColor(purple);

        return button;
    }
}
