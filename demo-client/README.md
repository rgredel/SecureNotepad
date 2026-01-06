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

## API Content Provider

### URI
```
content://pl.edu.pk.securenotepad.provider/notes
```

### Metody (call)

| Metoda | Argumenty | Opis |
|--------|-----------|------|
| `authenticate` | - | Inicjuje autoryzację biometryczną |
| `getNotes` | requestId | Zwraca listę notatek (tytuły, ID, daty) |
| `getNoteById` | requestId, Bundle{noteId} | Zwraca pełną notatkę z treścią |
| `checkAuthStatus` | requestId | Sprawdza status autoryzacji |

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

// Uruchom Activity autoryzacji (Intent zwrócony przez ContentProvider)
Intent authIntent = authResult.getParcelable("authIntent");
if (authIntent != null) {
    startActivity(authIntent);
}
```

### 3. Nasłuchuj na broadcast z wynikiem autoryzacji
```java
BroadcastReceiver receiver = new BroadcastReceiver() {
    @Override
    public void onReceive(Context context, Intent intent) {
        boolean success = intent.getBooleanExtra("auth_success", false);
        String requestId = intent.getStringExtra("request_id");
        
        if (success) {
            // Pobierz listę notatek
            fetchNotesList(requestId);
        }
    }
};

IntentFilter filter = new IntentFilter("pl.edu.pk.securenotepad.AUTH_RESULT");
registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
```

### 4. Pobierz listę notatek
```java
void fetchNotesList(String requestId) {
    Bundle result = resolver.call(uri, "getNotes", requestId, null);
    
    if (result.getBoolean("success")) {
        int count = result.getInt("count");
        String[] ids = result.getStringArray("ids");
        String[] titles = result.getStringArray("titles");
        long[] createdAts = result.getLongArray("createdAts");
        // requestId jest nadal ważny - możesz pobrać treść konkretnej notatki
    }
}
```

### 5. Pobierz pełną treść notatki
```java
void fetchNoteContent(String requestId, String noteId) {
    Bundle extras = new Bundle();
    extras.putString("noteId", noteId);
    
    Bundle result = resolver.call(uri, "getNoteById", requestId, extras);
    
    if (result.getBoolean("success")) {
        String id = result.getString("id");
        String title = result.getString("title");
        String content = result.getString("content");  // Odszyfrowana treść!
        long createdAt = result.getLong("createdAt");
        long updatedAt = result.getLong("updatedAt");
    }
}
```

## Przepływ autoryzacji

```
Demo Client                     SecureNotepad
    │                                │
    ├─── call("authenticate") ──────►│
    │◄── Bundle{requestId, authIntent}│
    │                                │
    ├─── startActivity(authIntent) ─►│
    │                                │ Dialog: "App prosi o dostęp"
    │                                │ BiometricPrompt
    │◄── AUTH_RESULT broadcast ──────│
    │                                │
    ├─── call("getNotes", reqId) ───►│
    │◄── Bundle{ids[], titles[]} ────│
    │                                │
    ├─── call("getNoteById", reqId, │
    │         {noteId}) ────────────►│
    │◄── Bundle{id, title, content} ─│
```

## Bezpieczeństwo

- **Każdy dostęp wymaga autoryzacji biometrycznej** - użytkownik musi świadomie zatwierdzić
- **Timeout 5 minut** - requestId wygasa po 5 minutach od autoryzacji
- **Dangerous permission** - wymaga zgody użytkownika przy instalacji/runtime
- **Weryfikacja pakietu** - sprawdzane czy ten sam pakiet prosi i pobiera
- **Sprawdzanie uprawnień** - wszystkie metody wymagają READ_NOTES permission

## Struktura projektu

```
demo-client/
├── build.gradle                    # Konfiguracja modułu
├── README.md                       # Ta dokumentacja
├── src/main/
│   ├── AndroidManifest.xml         # Permission READ_NOTES
│   ├── java/.../DemoClientActivity.java
│   └── res/
│       ├── layout/activity_demo_client.xml
│       ├── drawable/notes_background.xml
│       └── values/strings.xml, themes.xml
```

## Testowanie

1. Zainstaluj obie aplikacje:
   ```bash
   ./gradlew :app:installDebug
   ./gradlew :demo-client:installDebug
   ```

2. Otwórz SecureNotepad i utwórz kilka notatek

3. Otwórz Demo Client i kliknij "Pobierz listę notatek"

4. W SecureNotepad pojawi się dialog z prośbą o autoryzację

5. Zatwierdź biometrycznie

6. Demo Client wyświetli listę notatek

7. Wybierz notatkę ze Spinner i kliknij "Pobierz treść notatki"

8. Odszyfrowana treść zostanie wyświetlona

## Błędy i rozwiązania

| Błąd | Przyczyna | Rozwiązanie |
|------|-----------|-------------|
| "Missing permission" | Brak uprawnienia READ_NOTES | Poproś o uprawnienie runtime |
| "Invalid or expired requestId" | Timeout lub użyty requestId | Ponów autoryzację |
| "Package mismatch" | Inny pakiet próbuje użyć requestId | Bug - zgłoś issue |
| "Authentication not completed" | Nie ukończono biometrii | Poczekaj na AUTH_RESULT broadcast |

