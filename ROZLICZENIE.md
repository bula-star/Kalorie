# Kalorie — scenariusz prezentacji

| Etap | Co pokazać | Gdzie szukać w kodzie |
| --- | --- | --- |
| 1–2 | Dziennik żywieniowy, cele, pulpit, historia i ustawienia | MainActivity.kt, SettingsScreen.kt |
| 3–5 | Modele, wyszukiwanie w Open Food Facts, ładowanie i błędy | NutritionModels.kt, NutritionRepository.kt, NutritionViewModel.kt |
| 5–6 | Firebase Authentication, stan profilu, lokalny zapis w Room i tryb gościa | AuthViewModel.kt, AppViewModel.kt, KalorieDatabase.kt, MealDao.kt, ManualProductForm.kt |
| 7–8 | Pomiar kroków na pulpicie | StepCounter.kt, AndroidManifest.xml |
| 9 | Prezentacja i rozliczenie projektu | Scenariusz poniżej |

## Próby na urządzeniu

1. Włącz tryb samolotowy. Wybierz „Kontynuuj bez logowania”, a następnie „Dodaj posiłek”. Wpisz nazwę posiłku i spróbuj wyszukać produkt. Sprawdź oznaczenie trybu offline i filtrowanie zapisanych produktów bez oczekiwania na API.
2. Wybierz „Wpisz produkt ręcznie (offline)”. Wprowadź nazwę, 120 kcal i 2,5 g białka na 100 g. Wybierz „Przejdź do ilości”, ustaw 150 g i dodaj produkt. Oczekiwany wynik to 180 kcal i 3,75 g białka przed zaokrągleniem. Zapisz posiłek.
3. Uruchom aplikację ponownie bez sieci, wróć do trybu gościa i sprawdź wpis w historii oraz sumę na pulpicie.
4. Przywróć internet, wyjdź z trybu gościa w ustawieniach i zaloguj się na konto testowe Firebase. Sprawdź oddzielenie historii od wpisów gościa. Wyszukaj produkt online i zapisz posiłek. Firebase służy do logowania. Posiłki pozostają w lokalnej bazie telefonu.
5. Na telefonie z czujnikiem kroków otwórz pulpit. Na Androidzie 10 lub nowszym sprawdź odmowę, a potem przyznaj dostęp do aktywności fizycznej. Przejdź kilkanaście kroków z otwartym pulpitem. Przy czujniku sumującym pierwszy odczyt wyznacza punkt początkowy. Przejście do historii i powrót rozpoczyna nową sesję. Na urządzeniu bez czujnika kroków sprawdź pomiar z akcelerometru.

## Kompilacja i testy jednostkowe

W PowerShell w katalogu projektu uruchom `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`. Pakiet instalacyjny powstaje w `app/build/outputs/apk/debug/app-debug.apk`.

## Ponowne użycie produktu offline

Po zapisaniu posiłku włącz tryb samolotowy. Otwórz „Dodaj posiłek” → „Wyszukaj produkt”. Wyszukaj składnik po nazwie, wybierz go i zmień porcję. Dla produktu o wartości 120 kcal na 100 g porcja 50 g powinna dać 60 kcal. Zapisz drugi posiłek i sprawdź historię.

Lista obejmuje produkty z API i wpisane ręcznie. Jest osobna dla każdego profilu. Usunięcie posiłku nie usuwa produktu z listy. Przy aktualizacji z wersji 1 bazy Room produkty są odczytywane ze składników istniejących posiłków.

Włącz internet przy wpisanej nazwie. Sprawdź, czy obok zapisanych produktów pojawiają się wyniki online. Przy większej liczbie dopasowań wybierz „Pokaż więcej”. Wyłącz sieć i sprawdź, czy pozostają tylko lokalne dopasowania.

## Krokomierz na emulatorze Pixel 10 Pro

Otwórz pulpit i sprawdź opis „Pomiar szacunkowy z akcelerometru”. W PowerShell w katalogu projektu uruchom poniższy przykład dla emulatora używanego podczas testu. Jeśli numer urządzenia jest inny, sprawdź go poleceniem `adb devices`. Wartość spoczynkowa w przykładzie odpowiada pozycji testowanego emulatora.

```powershell
$adb = 'E:/Studio/Program/platform-tools/adb.exe'
$device = 'emulator-5554'
try {
    foreach ($i in 1..5) {
        & $adb -s $device emu sensor set acceleration 0:12.5:0.812349
        Start-Sleep -Milliseconds 130
        & $adb -s $device emu sensor set acceleration 0:9.77631:0.812349
        Start-Sleep -Milliseconds 350
    }
} finally {
    & $adb -s $device emu sensor set acceleration 0:9.77631:0.812349
}
```

W próbie na Pixel_10_Pro licznik wzrósł z 0 do 5. Symulacja sprawdza reakcję na sygnał czujnika. Dokładność podczas chodzenia wymaga osobnego testu na telefonie.

## Kalendarz historii

Zapisz posiłek i otwórz „Historia”. Przy dzisiejszej dacie powinna pojawić się kropka. Sprawdź podsumowanie i otwórz szczegóły wpisu. Wróć, wybierz dzień bez kropki i sprawdź komunikat o braku posiłków. Przejdź do poprzedniego miesiąca i wybierz „Dzisiaj”, aby wrócić do bieżącego dnia.
