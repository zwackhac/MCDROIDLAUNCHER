package org.zwackhac.mcdroidlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class MainActivity extends Activity {
    private static final int PICK_LOG = 41;
    private static final String MINECRAFT_PACKAGE = "com.mojang.minecraftpe";
    private TextView output;
    private TextView gameStatus;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8, 13, 24));
        getWindow().setNavigationBarColor(Color.rgb(8, 13, 24));
        buildDashboard();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshGameStatus();
    }

    private void buildDashboard() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setPadding(dp(18), dp(14), dp(18), dp(14));
        root.setBackgroundColor(Color.rgb(8, 13, 24));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setPadding(dp(18), dp(16), dp(18), dp(14));
        left.setBackground(panel(Color.rgb(15, 25, 43), dp(18)));
        root.addView(left, new LinearLayout.LayoutParams(0, -1, 0.43f));

        TextView brand = text("MCDROID", 27, Color.WHITE, true);
        left.addView(brand);
        TextView sub = text("BEDROCK CONTROL CENTER  /  0.2.0", 9, Color.rgb(93, 190, 255), true);
        LinearLayout.LayoutParams subp = new LinearLayout.LayoutParams(-1, -2);
        subp.topMargin = dp(4);
        left.addView(sub, subp);

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(37, 59, 84));
        LinearLayout.LayoutParams divp = new LinearLayout.LayoutParams(-1, dp(1));
        divp.topMargin = dp(14);
        divp.bottomMargin = dp(13);
        left.addView(divider, divp);

        left.addView(text("MINECRAFT BEDROCK", 16, Color.WHITE, true));
        gameStatus = text("Checking installation…", 11, Color.rgb(190, 205, 225), false);
        gameStatus.setPadding(0, dp(7), 0, dp(10));
        left.addView(gameStatus);

        TextView launch = actionButton("▶   PLAY MINECRAFT", true, v -> launchMinecraft());
        LinearLayout.LayoutParams launchp = new LinearLayout.LayoutParams(-1, dp(48));
        launchp.topMargin = dp(2);
        left.addView(launch, launchp);

        TextView store = actionButton("＋   OFFICIAL STORE", false, v -> openStore());
        LinearLayout.LayoutParams storep = new LinearLayout.LayoutParams(-1, dp(42));
        storep.topMargin = dp(8);
        left.addView(store, storep);

        TextView note = text("Launcher companion for your installed game. No game files are downloaded or modified.", 10, Color.rgb(132, 153, 180), false);
        note.setPadding(0, dp(14), 0, 0);
        left.addView(note);

        LinearLayout rightColumn = new LinearLayout(this);
        rightColumn.setOrientation(LinearLayout.VERTICAL);
        rightColumn.setPadding(dp(14), 0, 0, 0);
        root.addView(rightColumn, new LinearLayout.LayoutParams(0, -1, 0.57f));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);
        rightColumn.addView(top, new LinearLayout.LayoutParams(-1, dp(38)));
        TextView tools = text("QUICK TOOLS", 14, Color.WHITE, true);
        top.addView(tools, new LinearLayout.LayoutParams(0, -2, 1));
        TextView refresh = actionButton("↻  REFRESH", false, v -> refreshGameStatus());
        top.addView(refresh, new LinearLayout.LayoutParams(dp(112), dp(34)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsp = new LinearLayout.LayoutParams(-1, dp(88));
        actionsp.topMargin = dp(8);
        rightColumn.addView(actions, actionsp);
        addTool(actions, "DEVICE INFO", "Android • CPU • Storage", v -> showDeviceInfo(), 1);
        addTool(actions, "CRASH LOG", "Import and scan a log", v -> chooseLog(), 1);
        addTool(actions, "MODS & WORLDS", "Import Bedrock files", v -> openContentHub(), 1);

        output = text("SYSTEM OUTPUT\nReady. Select a tool or launch Minecraft.", 11, Color.rgb(190, 207, 229), false);
        output.setGravity(Gravity.TOP | Gravity.START);
        output.setPadding(dp(14), dp(12), dp(14), dp(12));
        output.setBackground(panel(Color.rgb(13, 23, 39), dp(14)));
        LinearLayout.LayoutParams outp = new LinearLayout.LayoutParams(-1, 0, 1);
        outp.topMargin = dp(10);
        rightColumn.addView(output, outp);

        TextView footer = text("MCDROID  •  INDEPENDENT PROJECT  •  NOT AFFILIATED WITH MOJANG / MICROSOFT", 8, Color.rgb(104, 125, 151), false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footp = new LinearLayout.LayoutParams(-1, dp(22));
        rightColumn.addView(footer, footp);

        setContentView(root);
        refreshGameStatus();
    }

    private void addTool(LinearLayout parent, String title, String detail, View.OnClickListener click, float weight) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(11), dp(9), dp(8), dp(8));
        card.setBackground(panel(Color.rgb(21, 37, 59), dp(13)));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(click);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        p.rightMargin = dp(7);
        parent.addView(card, p);
        card.addView(text(title, 10, Color.rgb(105, 195, 255), true));
        TextView d = text(detail, 9, Color.rgb(184, 201, 222), false);
        d.setPadding(0, dp(5), 0, 0);
        card.addView(d);
    }

    private TextView actionButton(String label, boolean primary, View.OnClickListener click) {
        TextView b = text(label, 11, primary ? Color.rgb(7, 21, 35) : Color.rgb(190, 220, 247), true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(panel(primary ? Color.rgb(80, 190, 255) : Color.rgb(25, 45, 70), dp(12)));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(click);
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return t;
    }

    private GradientDrawable panel(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private boolean isMinecraftInstalled() {
        try {
            getPackageManager().getApplicationInfo(MINECRAFT_PACKAGE, 0);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void refreshGameStatus() {
        if (gameStatus == null) return;
        if (isMinecraftInstalled()) {
            gameStatus.setText("●  INSTALLED  —  Ready to launch");
            gameStatus.setTextColor(Color.rgb(113, 224, 164));
        } else {
            gameStatus.setText("●  NOT FOUND  —  Install from the official store");
            gameStatus.setTextColor(Color.rgb(255, 190, 112));
        }
    }

    private void launchMinecraft() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(MINECRAFT_PACKAGE);
        if (launch == null) {
            Toast.makeText(this, "Minecraft Bedrock is not installed.", Toast.LENGTH_LONG).show();
            refreshGameStatus();
            output.setText("LAUNCH FAILED\nMinecraft Bedrock package was not found. Install the official app, then tap Refresh.");
            return;
        }
        try {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
            output.setText("LAUNCH\nLaunch request sent to Minecraft Bedrock.");
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Could not open Minecraft.", Toast.LENGTH_LONG).show();
        }
    }

    private void openStore() {
        Uri market = Uri.parse("market://details?id=" + MINECRAFT_PACKAGE);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, market));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + MINECRAFT_PACKAGE)));
        }
    }

    private void openContentHub() {\n        startActivity(new Intent(this, FeatureHubActivity.class));\n    }\n\n    private void openSource() {
        startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://github.com/0Sombra666/LeviLaunchroidUnlocked")));
    }

    private void showDeviceInfo() {
        try {
            StatFs fs = new StatFs(getFilesDir().getAbsolutePath());
            long freeBytes = fs.getAvailableBytes();
            String abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "Unknown";
            output.setText("DEVICE DIAGNOSTICS\n\n"
                    + "Manufacturer: " + Build.MANUFACTURER + "\n"
                    + "Model: " + Build.MODEL + "\n"
                    + "Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                    + "Primary ABI: " + abi + "\n"
                    + "App storage available: " + (freeBytes / (1024 * 1024)) + " MB\n"
                    + "Minecraft installed: " + (isMinecraftInstalled() ? "Yes" : "No") + "\n\n"
                    + "Device details do not guarantee game compatibility.");
        } catch (Exception e) {
            output.setText("Could not read device information: " + e.getMessage());
        }
    }

    private void chooseLog() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("text/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_LOG);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_LOG || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try (InputStream in = getContentResolver().openInputStream(data.getData());
             BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
            StringBuilder content = new StringBuilder();
            String line;
            int lines = 0;
            while ((line = reader.readLine()) != null && lines < 12000) {
                content.append(line).append('\n');
                lines++;
            }
            String log = content.toString();
            StringBuilder findings = new StringBuilder("CRASH LOG ANALYSIS\nLines read: ").append(lines).append("\n\n");
            int matches = 0;
            matches += addFinding(findings, log, "FATAL EXCEPTION", "Android fatal exception");
            matches += addFinding(findings, log, "SIGSEGV", "Native segmentation fault");
            matches += addFinding(findings, log, "UnsatisfiedLinkError", "Native library load/link error");
            matches += addFinding(findings, log, "OutOfMemoryError", "Memory allocation failure");
            matches += addFinding(findings, log, "ANR", "Application Not Responding marker");
            if (matches == 0) findings.append("No common crash signature found. Basic keyword scan only.");
            else findings.append("\nKeyword matches only — not a complete diagnosis.");
            output.setText(findings.toString());
        } catch (Exception e) {
            output.setText("Unable to read this log: " + e.getMessage());
        }
    }

    private int addFinding(StringBuilder out, String log, String needle, String label) {
        if (log.toLowerCase().contains(needle.toLowerCase())) {
            out.append("• ").append(label).append(" (").append(needle).append(")\n");
            return 1;
        }
        return 0;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}