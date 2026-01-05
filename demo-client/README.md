# Demo Client - SecureNotepad Content Provider

Prosta aplikacja demonstrująca jak zewnętrzne aplikacje mogą pobierać notatki z SecureNotepad przez Content Provider.

## Wymagania

1. Zainstalowany SecureNotepad na urządzeniu
2. Uprawnienie `pl.edu.pk.securenotepad.READ_NOTES` (dangerous - wymaga zgody użytkownika)

## Instalacja

```bash
# Z głównego katalogu projektu
./gradlew :demo-client:installDebug
```

## Jak to działa

### 1. Dodaj permission do AndroidManifest.xml
```xml
<uses-permission android:name="pl.edu.pk.securenotepad.READ_NOTES" />
```

### 2. Zainicjuj autoryzację
```java
ContentResolver resolver = getContentResolver();
Uri uri = Uri.parse("content://pl.edu.pk.securenotepad.provider/notes");

Bundle authResult = resolver.call(uri, "authenticate", null, null);
String requestId = authResult.getString("requestId");
```

### 3. Nasłuchuj na broadcast z wynikiem autoryzacji
```java
BroadcastReceiver receiver = new BroadcastReceiver() {
    @Override
    public void onReceive(Context context, Intent intent) {
        boolean success = intent.getBooleanExtra("auth_success", false);
        String requestId = intent.getStringExtra("request_id");
        
        if (success) {
            // Pobierz notatki
            fetchNotes(requestId);
        }
    }
};

IntentFilter filter = new IntentFilter("pl.edu.pk.securenotepad.AUTH_RESULT");
registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
```

### 4. Pobierz notatki po autoryzacji
```java
void fetchNotes(String requestId) {
    Bundle result = resolver.call(uri, "getNotes", requestId, null);
    
    if (result.getBoolean("success")) {
        int count = result.getInt("count");
        String[] titles = result.getStringArray("titles");
        String[] contents = result.getStringArray("contents");
        // ...
    }
}
```

## Przepływ autoryzacji

```
Demo Client                     SecureNotepad
    │                                │
    ├─── call("authenticate") ──────►│
    │                                │ Dialog: "App prosi o dostęp"
    │                                │ BiometricPrompt
    │◄── AUTH_RESULT broadcast ──────│
    │                                │
    ├─── call("getNotes", id) ──────►│
    │◄── Bundle z notatkami ─────────│
```

## Bezpieczeństwo

- **Każdy dostęp wymaga autoryzacji biometrycznej** - użytkownik musi świadomie zatwierdzić
- **Jednorazowy dostęp** - requestId jest ważny tylko raz
- **Dangerous permission** - wymaga zgody użytkownika przy instalacji/runtime
- **Weryfikacja pakietu** - sprawdzane czy ten sam pakiet prosi i pobiera

## Struktura projektu

```
demo-client/
├── build.gradle                    # Konfiguracja modułu
├── src/main/
│   ├── AndroidManifest.xml         # Permission READ_NOTES
│   ├── java/.../DemoClientActivity.java
│   └── res/
│       ├── layout/activity_demo_client.xml
│       └── values/strings.xml, themes.xml
```

## Testowanie

1. Zainstaluj obie aplikacje:
   ```bash
   ./gradlew :app:installDebug
   ./gradlew :demo-client:installDebug
   ```

2. Otwórz SecureNotepad i utwórz kilka notatek

3. Otwórz Demo Client i kliknij "Pobierz notatki"

4. W SecureNotepad pojawi się dialog z prośbą o autoryzację

5. Zatwierdź biometrycznie

6. Demo Client wyświetli pobrane notatki

