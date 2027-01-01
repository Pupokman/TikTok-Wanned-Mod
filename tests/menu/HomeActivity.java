package app.wanned.menutest;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import dalvik.system.PathClassLoader;

/** Disposable, permission-free UI fixture. Use the exact installed release as a read-only library. */
public final class HomeActivity extends Activity {
    private static final String TARGET = "com.zhiliaoapp.musically";
    private static final String CERT = "b26bce542444c126404857c14d36470af32452e9ced40a34a10cfffb47101f0f";
    public static Class<?> hook;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            PackageManager pm = getPackageManager();
            byte[] fingerprint = new byte[32];
            for (int i = 0; i < fingerprint.length; i++) {
                fingerprint[i] = (byte) Integer.parseInt(CERT.substring(i * 2, i * 2 + 2), 16);
            }
            if (!pm.hasSigningCertificate(TARGET, fingerprint, PackageManager.CERT_INPUT_SHA256)) {
                throw new IllegalStateException("Expected the Wanned release certificate");
            }
            ClassLoader release = new PathClassLoader(pm.getApplicationInfo(TARGET, 0).sourceDir, getClassLoader());
            release.loadClass("app.revanced.extension.shared.Utils")
                    .getMethod("setContext", Context.class).invoke(null, this);
            hook = release.loadClass("app.revanced.extension.tiktok.settings.TikTokActivityHook");
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setFitsSystemWindows(true);
            RelativeLayout profile = new RelativeLayout(this);
            LinearLayout search = new LinearLayout(this);
            search.setId(View.generateViewId());
            profile.addView(search, -1, 1);
            FrameLayout scroll = new FrameLayout(this);
            LinearLayout items = new LinearLayout(this);
            items.setOrientation(LinearLayout.VERTICAL);
            scroll.addView(items);
            RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(-1, -1);
            params.addRule(RelativeLayout.BELOW, search.getId());
            profile.addView(scroll, params);
            root.addView(profile, new LinearLayout.LayoutParams(-1, 0, 1));

            TextView home = new TextView(this);
            home.setText("Home");
            home.setGravity(Gravity.CENTER);
            home.setOnClickListener(v -> home.setText("Tap OK"));
            root.addView(home, -1, Math.round(80 * getResources().getDisplayMetrics().density));
            setContentView(root);
            hook.getMethod("attachHome", View.class).invoke(null, home);
            hook.getMethod("attachMenu", View.class).invoke(null, profile);
        } catch (Exception ex) {
            throw new IllegalStateException("Menu fixture failed", ex);
        }
    }
}
