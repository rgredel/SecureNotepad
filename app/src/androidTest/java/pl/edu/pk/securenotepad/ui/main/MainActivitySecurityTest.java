package pl.edu.pk.securenotepad.ui.main;

import android.view.WindowManager;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertTrue;

/**
 * Testy instrumentowane dla MainActivity - weryfikacja FLAG_SECURE.
 */
@RunWith(AndroidJUnit4.class)
public class MainActivitySecurityTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void testFlagSecure_isSet() {
        activityRule.getScenario().onActivity(activity -> {
            int flags = activity.getWindow().getAttributes().flags;
            boolean isFlagSecureSet = (flags & WindowManager.LayoutParams.FLAG_SECURE) != 0;

            assertTrue("FLAG_SECURE should be set to prevent screenshots and screen recording",
                      isFlagSecureSet);
        });
    }

    @Test
    public void testWindow_notNull() {
        activityRule.getScenario().onActivity(activity -> {
            assertTrue("Window should not be null", activity.getWindow() != null);
        });
    }
}

