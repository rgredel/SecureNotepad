package pl.edu.pk.securenotepad.ui.util;

import android.content.Context;

import androidx.biometric.BiometricManager;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Testy instrumentowane dla BiometricHelper.
 * 
 * Uwaga: Testy dostępności biometrii zależą od konfiguracji emulatora/urządzenia.
 * Na emulatorze bez konfiguracji biometrii oczekiwany status to BIOMETRIC_ERROR_NONE_ENROLLED
 * lub BIOMETRIC_ERROR_NO_HARDWARE.
 */
@RunWith(AndroidJUnit4.class)
public class BiometricHelperTest {

    private Context context;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Test
    public void testGetBiometricStatus_returnsValidStatus() {
        // Test że metoda zwraca jeden z known statusów
        int status = BiometricHelper.getBiometricStatus(context);
        
        // Status powinien być jednym ze znanych kodów BiometricManager
        assertTrue("Status should be a valid BiometricManager constant",
                  status == BiometricManager.BIOMETRIC_SUCCESS ||
                  status == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ||
                  status == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ||
                  status == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ||
                  status == BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ||
                  status == BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED ||
                  status == BiometricManager.BIOMETRIC_STATUS_UNKNOWN);
    }

    @Test
    public void testGetBiometricStatusMessage_returnsNonNull() {
        int status = BiometricHelper.getBiometricStatus(context);
        String message = BiometricHelper.getBiometricStatusMessage(context, status);
        
        assertNotNull("Status message should not be null", message);
        assertTrue("Status message should not be empty", message.length() > 0);
    }

    @Test
    public void testGetBiometricStatusMessage_allKnownStatuses() {
        // Test że wszystkie known statusy mają przypisane komunikaty
        String msg1 = BiometricHelper.getBiometricStatusMessage(context, BiometricManager.BIOMETRIC_SUCCESS);
        assertNotNull("SUCCESS message should not be null", msg1);
        
        String msg2 = BiometricHelper.getBiometricStatusMessage(context, BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE);
        assertNotNull("NO_HARDWARE message should not be null", msg2);
        
        String msg3 = BiometricHelper.getBiometricStatusMessage(context, BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED);
        assertNotNull("NONE_ENROLLED message should not be null", msg3);
        
        String msg4 = BiometricHelper.getBiometricStatusMessage(context, -999); // Unknown status
        assertNotNull("Unknown status message should not be null", msg4);
    }

    @Test
    public void testIsBiometricAvailable_returnsBoolean() {
        // Test że metoda zwraca boolean bez crashowania
        boolean isAvailable = BiometricHelper.isBiometricAvailable(context);
        
        // Na emulatorze bez konfiguracji biometrii oczekujemy false
        // Na urządzeniu z skonfigurowaną biometrią może być true
        // Sprawdzamy tylko że nie crashuje
        assertTrue("Method should return without crash", true);
    }

    @Test
    public void testIsBiometricAvailable_consistentWithStatus() {
        // Test że isBiometricAvailable jest spójne z getBiometricStatus
        boolean isAvailable = BiometricHelper.isBiometricAvailable(context);
        int status = BiometricHelper.getBiometricStatus(context);
        
        if (isAvailable) {
            // Jeśli dostępna, status powinien być SUCCESS
            assertTrue("If available, status should be SUCCESS",
                      status == BiometricManager.BIOMETRIC_SUCCESS);
        } else {
            // Jeśli niedostępna, status powinien być inny niż SUCCESS
            assertTrue("If not available, status should not be SUCCESS",
                      status != BiometricManager.BIOMETRIC_SUCCESS);
        }
    }

    @Test
    public void testBiometricCallback_interfaceExists() {
        // Test że interface BiometricCallback istnieje i można go zaimplementować
        BiometricHelper.BiometricCallback callback = new BiometricHelper.BiometricCallback() {
            @Override
            public void onAuthenticationSucceeded() {
                // Success
            }

            @Override
            public void onAuthenticationCancelled() {
                // Cancelled
            }

            @Override
            public void onAuthenticationError(int errorCode, String errorMessage) {
                // Error
            }
        };

        assertNotNull("Callback implementation should not be null", callback);
    }

    // Uwaga: testShowBiometricPrompt() wymaga FragmentActivity i UI interaction
    // Testy UI dla BiometricPrompt powinny być w Espresso UI tests
    // lub manual testing, ponieważ wymagają interakcji z systemowym dialogiem
}

