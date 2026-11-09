
package com.abgstudios.chattingo;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import android.text.InputType;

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
        showWelcome();
    }

    private void setup(String heading) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(28, 30, 28, 30);

        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{navy, Color.rgb(35, 15, 75)}
        );
        root.setBackground(bg);

        TextView title = new TextView(this);
        title.setText(heading);
        title.setTextSize(30);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(white);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 25);
        root.addView(title);
    }

    private void showWelcome() {
        setup("Chattingo");

        TextView subtitle = new TextView(this);
        subtitle.setText("Connect. Chat. Share.");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(17);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        TextView welcome = new TextView(this);
        welcome.setText("Welcome to Chattingo");
        welcome.setTextColor(white);
        welcome.setTextSize(23);
        welcome.setTypeface(null, Typeface.BOLD);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(0, 65, 0, 25);
        root.addView(welcome);

        Button login = createButton("Login");
        root.addView(login);

        Button signup = createButton("Create Account");
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, 55);
        p.topMargin = 15;
        root.addView(signup, p);

        login.setOnClickListener(v -> showLogin());
        signup.setOnClickListener(v -> showSignup());

        setContentView(root);
    }

    private EditText addInput(String hint, int type) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextColor(white);
        input.setHintTextColor(Color.LTGRAY);
        input.setTextSize(16);
        input.setSingleLine(true);
        input.setInputType(type);
        input.setPadding(15, 10, 15, 10);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.rgb(38, 32, 65));
        shape.setCornerRadius(16);
        shape.setStroke(1, purple);
        input.setBackground(shape);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, 55);
        p.bottomMargin = 15;
        root.addView(input, p);
        return input;
    }

    private void showLogin() {
        setup("Welcome Back");

        EditText email = addInput(
            "Email or phone number",
            InputType.TYPE_CLASS_TEXT
        );

        EditText password = addInput(
            "Password",
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        Button login = createButton("Login");
        root.addView(login);

        Button back = createButton("Back");
        root.addView(back);

        login.setOnClickListener(v -> {
            if (email.getText().toString().trim().isEmpty() ||
                password.getText().toString().isEmpty()) {
                Toast.makeText(this,
                    "Enter email and password",
                    Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                    "Login backend is not connected yet",
                    Toast.LENGTH_LONG).show();
            }
        });

        back.setOnClickListener(v -> showWelcome());
        setContentView(root);
    }

    private void showSignup() {
        setup("Create Account");

        EditText name = addInput(
            "Full name", InputType.TYPE_CLASS_TEXT
        );

        EditText email = addInput(
            "Email address",
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        EditText password = addInput(
            "Create password",
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        Button signup = createButton("Sign Up");
        root.addView(signup);

        Button back = createButton("Back");
        root.addView(back);

        signup.setOnClickListener(v -> {
            if (name.getText().toString().trim().isEmpty() ||
                email.getText().toString().trim().isEmpty() ||
                password.getText().toString().isEmpty()) {
                Toast.makeText(this,
                    "Please fill all fields",
                    Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                    "Signup backend is not connected yet",
                    Toast.LENGTH_LONG).show();
            }
        });

        back.setOnClickListener(v -> showWelcome());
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

    @Override
    public void onBackPressed() {
        showWelcome();
    }
}
