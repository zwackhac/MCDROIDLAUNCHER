package org.zwackhac.mcdroidlauncher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String MC = "com.mojang.minecraftpe";
    private TextView status, output, deviceInfo;
    private LinearLayout root, side, center, right;
    private int bg = Color.rgb(4, 12, 28), panel = Color.rgb(8, 25, 51);
    private int blue = Color.rgb(0, 155, 255), cyan = Color.rgb(0, 225, 255);
    private int muted = Color.rgb(174, 199, 228);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        buildUi();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setPadding(dp(8), dp(6), dp(8), dp(6));
        root.setBackgroundColor(bg);

        side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(dp(8), dp(8), dp(8), dp(5));
        root.addView(side, new LinearLayout.LayoutParams(dp(112), -1));
        TextView brand = label("◆ MCDROID\n   LAUNCHER", 19, Color.WHITE, true);
        side.addView(brand);
        TextView version = label("BEDROCK CONTROL  •  0.4.0", 7, cyan, true);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, -2);
        vp.topMargin = dp(3);
        side.addView(version, vp);
        View line = new View(this);
        line.setBackgroundColor(Color.rgb(0, 93, 160));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.topMargin = dp(9); lp.bottomMargin = dp(8);
        side.addView(line, lp);
        nav("⌂", "Home", true, v -> showHome());
        nav("✣", "Mod Loader", false, v -> openSection("mods"));
        nav("⬡", "World Import", false, v -> openSection("worlds"));
        nav("●", "Account", false, v -> openSection("account"));
        nav("⚙", "Settings", false, v -> openSection("settings"));
        nav("▣", "Modules", false, v -> openSection("modules"));
        nav("⚒", "Patch Engine", false, v -> openSection("patches"));
        nav("ⓘ", "About", false, v -> showAbout());
        View spacer = new View(this);
        side.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));
        side.addView(label("MCDROID Launcher\nv0.4.0", 9, cyan, true));

        center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setPadding(dp(7), dp(2), dp(7), dp(2));
        root.addView(center, new LinearLayout.LayoutParams(0, -1, 2.55f));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        center.addView(header, new LinearLayout.LayoutParams(-1, dp(30)));
        TextView greeting = label("YOUR BEDROCK HUB", 11, Color.WHITE, true);
        header.addView(greeting, new LinearLayout.LayoutParams(0, -2, 1));
        TextView account = pill("●  Account");
        header.addView(account);

        LinearLayout hero = new LinearLayout(this);
        hero.setGravity(Gravity.CENTER);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(8), dp(7), dp(8), dp(7));
        hero.setBackground(gradient(new int[]{Color.rgb(16, 75, 126), Color.rgb(8, 27, 59)}, dp(12), blue));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        hp.topMargin = dp(5);
        center.addView(hero, hp);
        hero.addView(label("MINECRAFT  BEDROCK", 19, Color.WHITE, true));
        hero.addView(label("READY TO PLAY?", 14, Color.WHITE, true));
        TextView tagline = label("Launch, mod, and explore!", 10, cyan, true);
        hero.addView(tagline);
        TextView play = button("▶   PLAY MINECRAFT", true, v -> launchMinecraft());
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(38));
        pp.leftMargin = dp(42); pp.rightMargin = dp(42); pp.topMargin = dp(8);
        hero.addView(play, pp);

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, dp(74));
        tp.topMargin = dp(6);
        center.addView(tiles, tp);
        tile(tiles, "✣", "Mod Loader", "Import add-ons", v -> openSection("mods"), new int[]{0xff5020a9, 0xff171b55});
        tile(tiles, "⬡", "World Import", "Open .mcworld", v -> openSection("worlds"), new int[]{0xff087c70, 0xff082d42});
        tile(tiles, "●", "Account", "Microsoft sign-in", v -> openSection("account"), new int[]{0xff0758b9, 0xff091c51});

        right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(dp(5), dp(2), 0, dp(2));
        root.addView(right, new LinearLayout.LayoutParams(0, -1, 1.15f));
        TextView top = label("●  GAME STATUS", 12, Color.WHITE, true);
        top.setPadding(dp(9), dp(8), dp(5), dp(5));
        top.setBackground(round(panel, dp(10), cyan));
        right.addView(top);
        status = label("Checking Minecraft…", 10, muted, true);
        status.setPadding(dp(9), dp(7), dp(5), dp(5));
        right.addView(status);
        TextView refresh = button("↻  Check status", false, v -> refreshStatus());
        right.addView(refresh, new LinearLayout.LayoutParams(-1, dp(30)));

        TextView devTitle = label("▣  DEVICE INFO", 12, Color.WHITE, true);
        devTitle.setPadding(dp(9), dp(8), dp(5), dp(4));
        devTitle.setBackground(round(panel, dp(10), blue));
        LinearLayout.LayoutParams dtp = new LinearLayout.LayoutParams(-1, -2);
        dtp.topMargin = dp(7);
        right.addView(devTitle, dtp);
        deviceInfo = label(deviceSummary(), 9, muted, false);
        deviceInfo.setPadding(dp(9), dp(6), dp(5), dp(7));
        right.addView(deviceInfo);
        TextView news = label("◀  MCDROID NEWS\n\nLauncher companion for Minecraft Bedrock.\n\nAdd-ons and worlds are handed to the installed Minecraft app.", 9, muted, false);
        news.setPadding(dp(9), dp(8), dp(7), dp(7));
        news.setBackground(round(panel, dp(10), Color.rgb(65, 73, 210)));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, 0, 1);
        np.topMargin = dp(6);
        right.addView(news, np);
        TextView footer = label("✓  LAUNCHER READY", 9, Color.rgb(50, 230, 125), true);
        footer.setGravity(Gravity.CENTER);
        right.addView(footer, new LinearLayout.LayoutParams(-1, dp(25)));

        setContentView(root);
        refreshStatus();
    }

    private void nav(String icon, String name, boolean selected, View.OnClickListener click) {
        TextView item = label(icon + "  " + name, 11, selected ? Color.WHITE : muted, true);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(8), 0, dp(3), 0);
        item.setBackground(round(selected ? Color.rgb(0, 86, 170) : Color.TRANSPARENT, dp(9),
                selected ? cyan : Color.rgb(19, 48, 78)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(34));
        p.topMargin = dp(4);
        side.addView(item, p);
        item.setOnClickListener(click);
    }

    private void tile(LinearLayout parent, String icon, String title, String sub,
                      View.OnClickListener click, int[] colors) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(gradient(colors, dp(10), cyan));
        card.setPadding(dp(3), dp(4), dp(3), dp(3));
        card.setOnClickListener(click);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.rightMargin = dp(5);
        parent.addView(card, p);
        card.addView(label(icon + "  " + title, 10, Color.WHITE, true));
        card.addView(label(sub, 8, muted, false));
    }

    private TextView pill(String text) {
        TextView t = label(text, 9, Color.WHITE, true);
        t.setPadding(dp(8), dp(5), dp(8), dp(5));
        t.setBackground(round(panel, dp(15), blue));
        return t;
    }

    private TextView button(String value, boolean primary, View.OnClickListener action) {
        TextView t = label(value, 10, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(primary ? blue : Color.rgb(17, 45, 83), dp(9), primary ? cyan : blue));
        t.setOnClickListener(action);
        return t;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return t;
    }

    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        d.setStroke(dp(1), stroke);
        return d;
    }

    private GradientDrawable gradient(int[] colors, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        d.setCornerRadius(radius); d.setStroke(dp(1), stroke);
        return d;
    }

    private String deviceSummary() {
        String abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "Unknown";
        StatFs fs = new StatFs(getFilesDir().getAbsolutePath());
        long free = fs.getAvailableBytes() / (1024 * 1024);
        return "Android " + Build.VERSION.RELEASE + "\n" + abi + "\n" + free + " MB app storage free";
    }

    private boolean installed() {
        try { getPackageManager().getApplicationInfo(MC, 0); return true; }
        catch (Exception e) { return false; }
    }

    private void refreshStatus() {
        if (status == null) return;
        status.setText(installed() ? "✓  Minecraft installed\nReady to launch" : "!  Minecraft not found\nInstall the official app");
        status.setTextColor(installed() ? Color.rgb(48, 230, 125) : Color.rgb(255, 185, 90));
        if (deviceInfo != null) deviceInfo.setText(deviceSummary());
    }

    private void launchMinecraft() {
        Intent i = getPackageManager().getLaunchIntentForPackage(MC);
        if (i == null) {
            Toast.makeText(this, "Minecraft Bedrock is not installed.", Toast.LENGTH_LONG).show();
            return;
        }
        try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, "Unable to launch Minecraft.", Toast.LENGTH_LONG).show(); }
    }

    private void openHub() { openSection("mods"); }
    private void openSection(String section) {
        Intent intent = new Intent(this, FeatureSectionActivity.class);
        intent.putExtra("section", section);
        startActivity(intent);
    }
    private void showHome() { buildUi(); }
    private void showSettings() { openSection("settings"); }
    private void showAbout() {
        new android.app.AlertDialog.Builder(this).setTitle("About MCDROID")
                .setMessage("MCDROID Launcher v0.4.0\nAn independent launcher companion for Minecraft Bedrock.")
                .setPositiveButton("OK", null).show();
    }
    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
