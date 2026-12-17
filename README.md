# Kalorie

Dziennik żywieniowy na Androida napisany w Kotlinie i Jetpack Compose. Aplikacja pozwala zapisywać posiłki, przeglądać historię w kalendarzu i śledzić dzienne cele. Wyszukiwarka łączy produkty z Open Food Facts i lokalnej bazy Room. Zapisane produkty oraz ręczne dodawanie działają offline.

## Uruchomienie

1. Otwórz projekt w Android Studio z Android SDK 37.
2. W Firebase dodaj aplikację Android z identyfikatorem `com.example.kalorie` i włącz logowanie przez e-mail i hasło.
3. Pobierz konfigurację Firebase i umieść ją w `app/google-services.json`. Ten plik pozostaje lokalny i jest potrzebny podczas kompilacji, również dla trybu gościa.
4. Uruchom aplikację na urządzeniu lub emulatorze z API 26 lub nowszym.

W PowerShell możesz zbudować APK i uruchomić testy jednostkowe jednym poleceniem.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

[Dokumentacja techniczna](DOKUMENTACJA.md) · [Scenariusz prezentacji](ROZLICZENIE.md)
