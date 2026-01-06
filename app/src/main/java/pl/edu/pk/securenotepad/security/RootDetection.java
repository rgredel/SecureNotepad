package pl.edu.pk.securenotepad.security;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStreamReader;

/**
 * Root Detection - wykrywa zroot'owane urządzenia i narzędzia do reverse engineering.
 *
 * Metody detekcji:
 * - Su binary presence (system/bin/su, system/xbin/su, sbin/su)
 * - Root management apps (SuperSU, Magisk)
 * - Test-keys w Build.TAGS
 * - Frida-server detection (procesy i biblioteki)
 */
public class  RootDetection {

    /**
     * Metoda 1: Sprawdza obecność plików su binary w znanych lokalizacjach.
     */
    public static boolean checkRootMethod1_SuBinary() {
        String[] paths = {
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        };

        for (String path : paths) {
            if (new File(path).exists()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Metoda 2: Sprawdza obecność aplikacji do zarządzania root.
     */
    public static boolean checkRootMethod2_RootApps(Context context) {
        String[] packages = {
            "com.noshufou.android.su",
            "com.noshufou.android.su.elite",
            "eu.chainfire.supersu",
            "com.koushikdutta.superuser",
            "com.thirdparty.superuser",
            "com.yellowes.su",
            "com.topjohnwu.magisk"
        };

        PackageManager pm = context.getPackageManager();
        for (String packageName : packages) {
            try {
                pm.getPackageInfo(packageName, 0);
                return true; // Aplikacja root znaleziona
            } catch (PackageManager.NameNotFoundException e) {
                // Pakiet nie istnieje - OK
            }
        }
        return false;
    }

    /**
     * Metoda 3: Próbuje wykonać komendę 'su' - jeśli działa, urządzenie jest zroot'owane.
     */
    public static boolean checkRootMethod3_SuCommand() {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(new String[]{"/system/xbin/which", "su"});
            BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line = in.readLine();
            return line != null; // Jeśli zwraca ścieżkę do su - urządzenie zroot'owane
        } catch (Exception e) {
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    /**
     * Metoda 4: Sprawdza Build.TAGS - urządzenia deweloperskie mają "test-keys".
     */
    public static boolean checkRootMethod4_BuildTags() {
        String buildTags = Build.TAGS;
        return buildTags != null && buildTags.contains("test-keys");
    }

    /**
     * Łączy wszystkie metody detekcji root.
     *
     * @param context Context aplikacji
     * @return true jeśli urządzenie jest zroot'owane
     */
    public static boolean isRooted(Context context) {
        return checkRootMethod1_SuBinary() ||
               checkRootMethod2_RootApps(context) ||
               checkRootMethod3_SuCommand() ||
               checkRootMethod4_BuildTags();
    }

    /**
     * Wykrywa działający frida-server - narzędzie do dynamic instrumentation.
     *
     * Sprawdza:
     * - Procesy z nazwą zawierającą "frida"
     * - Załadowane biblioteki frida w /proc/self/maps
     *
     * @return true jeśli wykryto frida-server
     */
    public static boolean checkFridaRunning() {
        return checkFridaProcesses() || checkFridaLibraries();
    }

    /**
     * Skanuje /proc/ w poszukiwaniu procesów frida.
     */
    private static boolean checkFridaProcesses() {
        try {
            // Sprawdź wszystkie procesy w /proc/
            File procDir = new File("/proc");
            File[] processes = procDir.listFiles();

            if (processes != null) {
                for (File process : processes) {
                    if (!process.isDirectory()) continue;

                    // Sprawdź cmdline tego procesu
                    File cmdlineFile = new File(process, "cmdline");
                    if (cmdlineFile.exists()) {
                        try (BufferedReader reader = new BufferedReader(new FileReader(cmdlineFile))) {
                            String cmdline = reader.readLine();
                            if (cmdline != null && (
                                cmdline.contains("frida-server") ||
                                cmdline.contains("frida-agent") ||
                                cmdline.contains("re.frida.server")
                            )) {
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            // Ignore - brak dostępu do /proc/ nie oznacza obecności frida
        }
        return false;
    }

    /**
     * Sprawdza załadowane biblioteki w pamięci procesu.
     * Frida ładuje swoją bibliotekę (frida-gadget.so, frida-agent.so).
     */
    private static boolean checkFridaLibraries() {
        try {
            // Odczytaj /proc/self/maps - zawiera wszystkie załadowane biblioteki
            File mapsFile = new File("/proc/self/maps");
            if (mapsFile.exists()) {
                try (BufferedReader reader = new BufferedReader(new FileReader(mapsFile))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.contains("frida-gadget") ||
                            line.contains("frida-agent") ||
                            line.contains("frida") && line.contains(".so")) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception e) {
            // Ignore
        }
        return false;
    }

    /**
     * Sprawdza czy aplikacja działa w emulatorze.
     * Emulatory często są używane do reverse engineering.
     *
     * @return true jeśli wykryto emulator
     */
    public static boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic") ||
               Build.FINGERPRINT.startsWith("unknown") ||
               Build.MODEL.contains("google_sdk") ||
               Build.MODEL.contains("Emulator") ||
               Build.MODEL.contains("Android SDK built for x86") ||
               Build.MANUFACTURER.contains("Genymotion") ||
               Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic") ||
               "google_sdk".equals(Build.PRODUCT);
    }
}

