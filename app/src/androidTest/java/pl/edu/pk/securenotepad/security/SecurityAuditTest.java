package pl.edu.pk.securenotepad.security;

import android.content.Context;
import android.view.WindowManager;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/**
 * Security Audit Tests - weryfikacja zabezpieczeń aplikacji.
 *
 * Testowane aspekty:
 * 1. Root Detection - wykrywanie zroot'owanych urządzeń
 * 2. Frida Detection - wykrywanie narzędzi do reverse engineering
 * 3. Security Checker - ogólna weryfikacja bezpieczeństwa
 * 4. FLAG_SECURE - ochrona przed zrzutami ekranu
 */
@RunWith(AndroidJUnit4.class)
public class SecurityAuditTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    // ==================== Root Detection Tests ====================

    @Test
    public void rootDetection_isRooted_returnsBoolean() {
        // Test że metoda działa i zwraca boolean (nie crashuje)
        boolean isRooted = RootDetection.isRooted(context);

        // Na emulatorze może być true lub false - ważne że nie crashuje
        assertNotNull("isRooted should return a value", Boolean.valueOf(isRooted));
    }

    @Test
    public void rootDetection_checkSuBinary_doesNotCrash() {
        // Test że sprawdzanie su binary nie crashuje
        try {
            boolean hasSu = RootDetection.checkRootMethod1_SuBinary();
            // Sukces - nie crashnęło
            assertTrue(true);
        } catch (Exception e) {
            fail("checkRootMethod1_SuBinary should not throw exception: " + e.getMessage());
        }
    }

    @Test
    public void rootDetection_checkRootApps_doesNotCrash() {
        // Test że sprawdzanie root apps nie crashuje
        try {
            boolean hasRootApps = RootDetection.checkRootMethod2_RootApps(context);
            assertTrue(true);
        } catch (Exception e) {
            fail("checkRootMethod2_RootApps should not throw exception: " + e.getMessage());
        }
    }

    @Test
    public void rootDetection_checkBuildTags_doesNotCrash() {
        // Test że sprawdzanie build tags nie crashuje
        try {
            boolean hasTestKeys = RootDetection.checkRootMethod4_BuildTags();
            assertTrue(true);
        } catch (Exception e) {
            fail("checkRootMethod4_BuildTags should not throw exception: " + e.getMessage());
        }
    }

    // ==================== Frida Detection Tests ====================

    @Test
    public void rootDetection_checkFridaServer_doesNotCrash() {
        // Test że sprawdzanie Frida nie crashuje
        try {
            boolean hasFrida = RootDetection.checkFridaRunning();
            assertTrue(true);
        } catch (Exception e) {
            fail("checkFridaRunning should not throw exception: " + e.getMessage());
        }
    }

    // ==================== Security Checker Tests ====================

    @Test
    public void securityChecker_performSecurityCheck_returnsResult() {
        SecurityCheckResult result = SecurityChecker.performSecurityCheck(context);

        assertNotNull("Result should not be null", result);
        assertNotNull("Threats list should not be null", result.getThreats());
    }

    @Test
    public void securityChecker_resultIsUnsafe_matchesThreats() {
        SecurityCheckResult result = SecurityChecker.performSecurityCheck(context);

        // isUnsafe powinno być true jeśli są jakieś threats
        if (result.getThreats().isEmpty()) {
            assertFalse("Should be safe if no threats", result.isUnsafe());
        } else {
            assertTrue("Should be unsafe if there are threats", result.isUnsafe());
        }
    }

    // ==================== Security Check Result Tests ====================

    @Test
    public void securityCheckResult_emptyThreats_isSafe() {
        SecurityCheckResult result = new SecurityCheckResult(false, java.util.Collections.emptyList());

        assertFalse("Empty threats should be safe", result.isUnsafe());
        assertTrue("Threats should be empty", result.getThreats().isEmpty());
    }

    @Test
    public void securityCheckResult_withThreats_isUnsafe() {
        java.util.List<String> threats = java.util.Arrays.asList("Root detected", "Frida detected");
        SecurityCheckResult result = new SecurityCheckResult(true, threats);

        assertTrue("With threats should be unsafe", result.isUnsafe());
        assertEquals("Should have 2 threats", 2, result.getThreats().size());
    }

    // ==================== FLAG_SECURE Tests ====================

    /**
     * FLAG_SECURE jest testowany w MainActivitySecurityTest.
     * Ten test weryfikuje że flaga jest prawidłowo zdefiniowana.
     */
    @Test
    public void flagSecure_constantExists() {
        int flagSecure = WindowManager.LayoutParams.FLAG_SECURE;

        // FLAG_SECURE = 0x00002000 = 8192
        assertEquals("FLAG_SECURE should have correct value", 8192, flagSecure);
    }

    // ==================== Content Provider Security Tests ====================

    /**
     * Content Provider security jest testowany w NotesContentProviderTest.
     * Ten test weryfikuje że permission jest prawidłowo zdefiniowany.
     */
    @Test
    public void contentProvider_permissionDefined() {
        String permission = "pl.edu.pk.securenotepad.READ_NOTES";

        // Sprawdź czy permission istnieje (przez sprawdzenie manifest)
        try {
            android.content.pm.PermissionInfo info = context.getPackageManager()
                    .getPermissionInfo(permission, 0);

            assertNotNull("Permission should be defined", info);
            assertEquals("Permission should be dangerous level",
                        android.content.pm.PermissionInfo.PROTECTION_DANGEROUS,
                        info.protectionLevel & android.content.pm.PermissionInfo.PROTECTION_MASK_BASE);
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            fail("Permission should be defined in manifest: " + permission);
        }
    }

    // ==================== Encryption Security Tests ====================

    @Test
    public void encryption_keyStoreAvailable() {
        try {
            java.security.KeyStore keyStore = java.security.KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);

            assertTrue("AndroidKeyStore should be available", true);
        } catch (Exception e) {
            fail("AndroidKeyStore should be available: " + e.getMessage());
        }
    }

    @Test
    public void encryption_aesGcmAvailable() {
        try {
            javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");

            assertNotNull("AES/GCM cipher should be available", cipher);
        } catch (Exception e) {
            fail("AES/GCM should be available: " + e.getMessage());
        }
    }

    @Test
    public void encryption_pbkdf2Available() {
        try {
            javax.crypto.SecretKeyFactory factory =
                    javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            assertNotNull("PBKDF2WithHmacSHA256 should be available", factory);
        } catch (Exception e) {
            fail("PBKDF2WithHmacSHA256 should be available: " + e.getMessage());
        }
    }
}

