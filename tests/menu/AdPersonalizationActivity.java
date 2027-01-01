package com.bytedance.ies.ugc.aweme.commercialize.compliance.personalization;

import android.app.Activity;
import android.os.Bundle;

import app.wanned.menutest.HomeActivity;

/** Same activity contract as the extension stub, no TikTok onboarding or account. */
public final class AdPersonalizationActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Object shown = HomeActivity.hook.getMethod("initialize", AdPersonalizationActivity.class)
                    .invoke(null, this);
            if (!Boolean.TRUE.equals(shown)) throw new IllegalStateException("Expected menu intent");
        } catch (Exception ex) {
            throw new IllegalStateException("Could not display Wanned Menu", ex);
        }
    }
}
