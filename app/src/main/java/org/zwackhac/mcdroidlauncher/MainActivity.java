package org.zwackhac.mcdroidlauncher;

import android.app.Activity;
import android.content.Intent;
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
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class MainActivity extends Activity {
    private static final int PICK_LOG = 41;
    private TextView output;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildDashboard();
    }

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(24));
        page.setBackgroundColor(Color.rgb(10, 17, 31));
        scroll.addView(page);

        TextView brand = new TextView(this);
        brand.setText("MCDROID");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(30);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(brand);

        TextView subtitle = new TextView(this);
        subtitle.setText("BEDROCK LAUNCHER  •  DEVELOPMENT BUILD 0.1.0");
        subtitle.setTextColor(Color.rgb(105, 190, 255));
        subtitle.setTextSize(11);
        subtitle.setPadding(0, dp(4), 0, dp(22));
        page.addView(subtitle);

        TextView heading = new TextView(this);
        heading.setText("Welcome back");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(23);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(heading);

        TextView status = new TextView(this);
        status.setText("Core launcher port is in progress. This build contains device diagnostics and crash-log tools only.");
        status.setTextColor(Color.rgb(202, 214, 232));
        status.setTextSize(14);
        status.setPadding(0, dp(8), 0, dp(18));
        page.addView(status);

        addAction(page, "DEVICE DIAGNOSTICS", "Check Android version, CPU architecture and available storage.", v -> showDeviceInfo());
        addAction(page, "IMPORT CRASH LOG", "Open a text log and identify common crash signatures.", v -> chooseLog());
        addAction(page, "UPSTREAM SOURCE", "Open the LeviLaunchroid reference project.", v -> {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/0Sombra666/LeviLaunchroidUnlocked"));
            startActivity(i);
        });

        output = new TextView(this);
        output.setText("OUTPUT\nRun a diagnostic or import a crash log to see results here.");
        output.setTextColor(Color.rgb(196, 210, 229));
        output.setTextSize(13);
        output.setPadding(dp(14), dp(14), dp(14), dp(14));
        output.setBackgroundColor(Color.rgb(20, 31, 49));
        LinearLayout.LayoutParams outParams = new LinearLayout.LayoutParams(-1, -2);
        outParams.topMargin = dp(18);
        page.addView(output, outParams);

        TextView foot = new TextView(this);
        foot.setText("Independent community project • Not affiliated with Mojang or Microsoft");
        foot.setTextColor(Color.rgb(125, 143, 165));
        foot.setTextSize(11);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(24), 0, 0);
        page.addView(foot);
        setContentView(scroll);
    }

    private void addAction(LinearLayout parent, String title, String detail, View.OnClickListener listener) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackgroundColor(Color.rgb(24, 39, 61));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10);
        parent.addView(card, params);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.rgb(105, 190, 255));
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        card.addView(t);
        TextView d = new TextView(this);
        d.setText(detail);
        d.setTextColor(Color.rgb(205, 216, 231));
        d.setTextSize(12);
        d.setPadding(0, dp(5), 0, 0);
        card.addView(d);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(listener);
    }

    private void showDeviceInfo() {
        try {
            StatFs fs = new StatFs(getFilesDir().getAbsolutePath());
            long freeBytes = fs.getAvailableBytes();
            String abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "Unknown";
            String info = "DEVICE DIAGNOSTICS\n"
                    + "Manufacturer: " + Build.MANUFACTURER + "\n"
                    + "Model: " + Build.MODEL + "\n"
                    + "Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                    + "Primary ABI: " + abi + "\n"
                    + "App storage available: " + (freeBytes / (1024 * 1024)) + " MB\n\n"
                    + "This report describes the device only; it does not validate Minecraft compatibility.";
            output.setText(info);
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
            StringBuilder text = new StringBuilder();
            String line;
            int lines = 0;
            while ((line = reader.readLine()) != null && lines < 12000) {
                text.append(line).append('\n');
                lines++;
            }
            String log = text.toString();
            StringBuilder findings = new StringBuilder("CRASH LOG ANALYSIS\nLines read: ").append(lines).append("\n");
            int matches = 0;
            matches += addFinding(findings, log, "FATAL EXCEPTION", "Android fatal exception");
            matches += addFinding(findings, log, "SIGSEGV", "Native segmentation fault");
            matches += addFinding(findings, log, "UnsatisfiedLinkError", "Native library load/link error");
            matches += addFinding(findings, log, "OutOfMemoryError", "Memory allocation failure");
            matches += addFinding(findings, log, "ANR", "Application Not Responding marker");
            if (matches == 0) {
                findings.append("\nNo common crash signature found. This is a basic keyword scan, not a full diagnosis.");
            } else {
                findings.append("\n\nThese are keyword matches only, not a complete diagnosis.");
            }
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
