# Kalorie • dokumentacja techniczna

**Wersja aplikacji 1.0 · baza Room 2 · 17 grudnia 2026 r.**

Kalorie to dziennik żywieniowy na Androida. Użytkownik tworzy posiłki z produktów, porównuje dzienne spożycie z własnymi celami i przegląda historię. Może korzystać z konta Firebase lub z lokalnego profilu gościa. Pulpit pokazuje również kroki z bieżącej sesji.

**Jak czytać dokument.** Odnośniki prowadzą do plików projektu. Liczba po nazwie pliku wskazuje wiersz definicji lub użycia w opisanej wersji. W Android Studio można przejść do wiersza skrótem Ctrl+G. Nazwy funkcji ułatwiają ich odnalezienie po zmianach kodu.

[Przepływ danych](#przeplyw) · [Technologie](#technologie) · [Pliki Kotlin i funkcje własne](#kod) · [Funkcje wbudowane i biblioteki](#api) · [Konfiguracja i zasoby](#pliki) · [Testy](#testy)

<a id="przeplyw"></a>
## 1. Jak działa aplikacja

| Czynność | Gdzie zaczyna się w kodzie | Wynik |
|---|---|---|
| Uruchomienie | [MainActivity.kt:30](app/src/main/java/com/example/kalorie/MainActivity.kt#L30) → [MainActivity.kt:53](app/src/main/java/com/example/kalorie/MainActivity.kt#L53) | Aplikacja odczytuje motyw i ustala aktywny profil. |
| Wybór źródła produktu | [MainActivity.kt:509](app/src/main/java/com/example/kalorie/MainActivity.kt#L509), [MainActivity.kt:510](app/src/main/java/com/example/kalorie/MainActivity.kt#L510), [ProductSearch.kt:55](app/src/main/java/com/example/kalorie/ProductSearch.kt#L55) | Wspólna wyszukiwarka lub formularz ręczny dostarcza obiekt `FoodProduct`. |
| Dodanie porcji | [MainActivity.kt:529](app/src/main/java/com/example/kalorie/MainActivity.kt#L529) → [NutritionModels.kt:41](app/src/main/java/com/example/kalorie/NutritionModels.kt#L41) → [MainActivity.kt:480](app/src/main/java/com/example/kalorie/MainActivity.kt#L480) | Formularz dodaje składnik i ponownie oblicza sumy. Na tym etapie składnik pozostaje w pamięci formularza. |
| Zapis posiłku | [MainActivity.kt:615](app/src/main/java/com/example/kalorie/MainActivity.kt#L615) → [AppViewModel.kt:40](app/src/main/java/com/example/kalorie/AppViewModel.kt#L40) → [MealDao.kt:29](app/src/main/java/com/example/kalorie/MealDao.kt#L29) | Room w jednej transakcji zapisuje posiłek i produkty. Po sukcesie formularz wraca na pulpit. |
| Ponowne użycie offline | [ProductSearch.kt:45](app/src/main/java/com/example/kalorie/ProductSearch.kt#L45) → [AppViewModel.kt:38](app/src/main/java/com/example/kalorie/AppViewModel.kt#L38) → [MealDao.kt:23](app/src/main/java/com/example/kalorie/MealDao.kt#L23) | Lista odczytuje lokalne dane profilu. Wybrany produkt wraca do formularza, gdzie można wpisać inną masę. |
| Przeglądanie wpisów | [MealDao.kt:17](app/src/main/java/com/example/kalorie/MealDao.kt#L17) → [AppViewModel.kt:27](app/src/main/java/com/example/kalorie/AppViewModel.kt#L27) → [MainActivity.kt:320](app/src/main/java/com/example/kalorie/MainActivity.kt#L320) | Zmiany w tabeli posiłków odświeżają historię i dzienne podsumowanie. |

### Przykład obliczenia

Na etykiecie podano 120 kcal i 2,5 g białka w 100 g. Dla 150 g funkcja `forGrams` mnoży obie liczby przez 1,5. Posiłek otrzymuje 180 kcal i 3,75 g białka. Interfejs zaokrągla wynik do wyświetlenia. W bazie produktów pozostają wartości dla 100 g. Po ponownym wybraniu produktu offline porcja 50 g daje 60 kcal i 1,25 g białka.

### Jednostki masy

[MassUnit.kt](app/src/main/java/com/example/kalorie/MassUnit.kt) definiuje gramy i uncje. `LocalMassUnit` udostępnia wybór całemu interfejsowi. Wyszukiwarka i formularz ręczny używają porcji odniesienia 100 g lub 1 oz. Dla produktu o energii 120 kcal na 100 g wyszukiwarka pokaże 34,0 kcal na 1 oz. Zmiana jednostki zachowuje energię już zapisanych posiłków.

| Funkcja | Zastosowanie |
|---|---|
| `toGrams` | Przelicza wpisaną masę na gramy. Jedna uncja to 28,349523125 g. |
| `fromGrams` | Przelicza masę z bazy na jednostkę wybraną w ustawieniach. |
| `number` | Formatuje wartość liczbową z polskim separatorem dziesiętnym. |
| `format` | Dodaje symbol jednostki w szczegółach, podsumowaniach i historii. |
| `goalText` | Przygotowuje wartość celu do wyświetlenia i edycji. |
| `progressText` | Pokazuje spożycie i cel w tej samej jednostce na pulpicie. |
| `parseGoal` | Odczytuje cel z przecinkiem lub kropką i przelicza go na gramy. Przy zatwierdzeniu niezmienionego tekstu zachowuje pierwotną dokładność. |

### Które dane zostają po zamknięciu aplikacji

| Dane | Miejsce i zakres | Zachowanie |
|---|---|---|
| Posiłki | Room, tabela `meals`, klucz `id` | Każdy wpis ma właściciela `userId`, nazwę, czas, sumy składników odżywczych i listę składników w JSON. |
| Używane produkty | Room, tabela `saved_products`, klucz złożony `(userId, code)` | Ponowny zapis kodu aktualizuje wartości i czas użycia. Produkty o tej samej nazwie mogą mieć różne kody. Usunięcie wpisu posiłku z bazy pozostawia produkt. |
| Cele, motyw i jednostki | SharedPreferences, plik `kalorie_settings` | Ustawienia są wspólne dla profili w tej instalacji. |
| Tożsamość | Firebase Auth lub identyfikator gościa `local` | Firebase obsługuje konto. Aplikacja nie synchronizuje dziennika między telefonami. Wszystkie sesje gościa na urządzeniu korzystają z tego samego profilu. |
| Szkic posiłku i kroki | Stan Compose | Szkic może zniknąć po odtworzeniu ekranu. Kroki dotyczą otwartego pulpitu. Nie ma tabeli historii kroków. |

Bez sieci można wejść jako gość, przeglądać lokalne posiłki, wybierać zapisane produkty, wpisywać dane z etykiety, zapisywać posiłki i zmieniać ustawienia. Nowe logowanie, rejestracja i wyszukiwanie online wymagają połączenia. Samo wyszukanie produktu nie dodaje go do lokalnej listy.

<a id="technologie"></a>
## 2. Wykorzystane technologie

Wersje poniżej pochodzą z deklaracji w [katalogu wersji](gradle/libs.versions.toml) i [konfiguracji modułu](app/build.gradle.kts). BOM to zestaw wersji dobieranych wspólnie dla grupy bibliotek.

| Technologia | Rola w projekcie |
|---|---|
| Kotlin, Android SDK | Kod aplikacji w pakiecie `com.example.kalorie`. Minimalne API 26, kompilacja i docelowe API 37. Zgodność źródeł i kodu Java ustawiono na 11. |
| Jetpack Compose, Material 3, Compose BOM 2026.02.01 | Funkcje oznaczone `@Composable` tworzą ekrany, formularze i nawigację. Wtyczka Kotlin Compose ma wersję 2.2.10. |
| AndroidX Lifecycle, ViewModel Compose 2.9.4 | Modele widoku przechowują stan logowania, profilu i wyszukiwania. Widoki obserwują zmiany. To podział zbliżony do MVVM. |
| Kotlin Coroutines 1.10.2, Flow i StateFlow | Obsługa żądań w tle, anulowania, obserwowania bazy oraz aktualizacji ustawień. |
| Room 2.8.4, SQLite, KSP 2.2.10-2.0.2 | Room opisuje tabele i zapytania. KSP generuje implementacje DAO i bazy. SQLite przechowuje dane na urządzeniu. |
| Firebase Authentication, Firebase BOM 34.4.0 | Logowanie i rejestracja przez e-mail oraz hasło, obserwacja sesji i wylogowanie. |
| Open Food Facts, HttpURLConnection, org.json | Zapytanie HTTPS o produkty i odczyt danych żywieniowych. JSON służy również do zapisu składu posiłku. |
| SharedPreferences, SensorManager, Activity Result API | Trwałe ustawienia, odczyt czujników ruchu oraz pytanie o uprawnienie. |
| Gradle 9.6.0, Android Gradle Plugin 9.5.1, Google Services 4.6.0 | Budowanie APK, przetwarzanie konfiguracji Firebase i uruchamianie testów. |
| JUnit 4.13.2, AndroidX Test | Testy JVM i przykładowy test na urządzeniu. Projekt deklaruje też Espresso i Compose UI Test. |

<a id="kod"></a>
## 3. Pliki Kotlin i funkcje własne

Kod główny znajduje się w [app/src/main/java/com/example/kalorie/](app/src/main/java/com/example/kalorie/). Poniższe tabele rozróżniają funkcje projektu od metod udostępnianych przez Androida i biblioteki. Przy metodach nadpisanych projekt dostarcza ciało funkcji, a platforma decyduje o jej wywołaniu.

### 3.1. Uruchomienie i nawigacja — MainActivity.kt

| Definicja | Odpowiedzialność i miejsce użycia |
|---|---|
| [MainActivity.kt:30](app/src/main/java/com/example/kalorie/MainActivity.kt#L30) · `MainActivity.onCreate` | Android uruchamia tę metodę aktywności zadeklarowanej w manifeście. Tworzy preferencje, wybiera jasną lub ciemną paletę z zielonym kolorem głównym i osadza `KalorieRoot`. |
| [MainActivity.kt:53](app/src/main/java/com/example/kalorie/MainActivity.kt#L53) · `KalorieRoot` | Pobiera modele widoku. Wybiera UID Firebase, profil gościa albo ekran logowania. Wywołuje `setUser` w wierszu 70, a po wyborze profilu otwiera `KalorieApp`. |
| [MainActivity.kt:97](app/src/main/java/com/example/kalorie/MainActivity.kt#L97) · `KalorieApp` | Zarządza dolnym paskiem. `selectedScreen` wybiera pulpit (0), historię (1) lub ustawienia (2). Flaga `showAddMeal` przełącza na formularz i ukrywa pasek. |
| [MainActivity.kt:211](app/src/main/java/com/example/kalorie/MainActivity.kt#L211) · `DashboardScreen` | Wywołanie w [MainActivity.kt:180](app/src/main/java/com/example/kalorie/MainActivity.kt#L180). Filtruje posiłki od lokalnej północy do początku kolejnego dnia, sumuje energię i makroskładniki, pokazuje cele, kroki oraz przycisk dodawania. |
| [MainActivity.kt:232](app/src/main/java/com/example/kalorie/MainActivity.kt#L232) · `progress` | Lokalna funkcja pulpitu. Dzieli spożycie przez cel i ogranicza wynik do zakresu 0–1. Pasek pozostaje pełny po przekroczeniu celu, a opis podaje nadwyżkę. |
| [MainActivity.kt:278](app/src/main/java/com/example/kalorie/MainActivity.kt#L278) · `MacroCard` | Pulpit wywołuje ją dla białka, tłuszczów i węglowodanów. Rysuje nazwę, wynik i pasek postępu. |
| [MainActivity.kt:320](app/src/main/java/com/example/kalorie/MainActivity.kt#L320) · `HistoryScreen` | Wywołanie w [MainActivity.kt:186](app/src/main/java/com/example/kalorie/MainActivity.kt#L186). Wyświetla kalendarz i posiłki z wybranego dnia lub szczegóły wpisu znalezionego po `selectedMealId`. |
| [HistoryCalendar.kt:30](app/src/main/java/com/example/kalorie/HistoryCalendar.kt#L30) · `mealsByDay` | Filtruje wpisy według profilu i grupuje je na podstawie czasu zapisu w lokalnej strefie urządzenia. Zachowuje kolejność wpisów z Room. |
| [HistoryCalendar.kt:35](app/src/main/java/com/example/kalorie/HistoryCalendar.kt#L35) · `calendarWeeks` | Tworzy tygodnie od poniedziałku do niedzieli. Pola poza miesiącem pozostają puste. |
| [HistoryCalendar.kt:45](app/src/main/java/com/example/kalorie/HistoryCalendar.kt#L45) · `HistoryCalendar` | Kropka oznacza dzień z wpisami, obramowanie wskazuje dzisiaj, a wypełnienie wybraną datę. Strzałki zmieniają miesiąc. Pod kalendarzem widać liczbę posiłków i sumy kalorii oraz makroskładników z wybranego dnia lub komunikat o braku wpisów. |
| [MainActivity.kt:405](app/src/main/java/com/example/kalorie/MainActivity.kt#L405) · `HistoryCard` | Przygotowana karta typu posiłku, nazwy, kalorii i godziny. Obecna historia tworzy kartę bezpośrednio wewnątrz `HistoryScreen`. Ta funkcja nie jest wywoływana. |
| [MainActivity.kt:460](app/src/main/java/com/example/kalorie/MainActivity.kt#L460) · `AddMealScreen` | Wywołanie w [MainActivity.kt:170](app/src/main/java/com/example/kalorie/MainActivity.kt#L170). Zbiera nazwę, produkt i masę, umożliwia usunięcie składnika ze szkicu, wyświetla sumy i zleca zapis. Wymaga nazwy i co najmniej jednego składnika. |
| [MainActivity.kt:503](app/src/main/java/com/example/kalorie/MainActivity.kt#L503) · `selectProduct` | Lokalna funkcja przekazywana do listy zapisanych produktów oraz formularza ręcznego. Anuluje wyszukiwanie, ustawia wybór i czyści komunikat. Wybór z obu źródeł działa tak samo. |

### 3.2. Logowanie, profil i ustawienia

| Plik i funkcja | Co robi i skąd jest wywoływana |
|---|---|
| [LoginScreen.kt:16](app/src/main/java/com/example/kalorie/LoginScreen.kt#L16) · `LoginScreen` | `KalorieRoot` wyświetla formularz przy braku aktywnego profilu. Pola wyświetlają e-mail i maskowane hasło czarnym kolorem na białym tle w obu motywach. Przyciski wywołują logowanie, rejestrację lub funkcję `onGuest` przekazaną z [MainActivity.kt:76](app/src/main/java/com/example/kalorie/MainActivity.kt#L76). |
| [AuthViewModel.kt:10](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L10) · `AuthViewModel` | Inicjalizuje `userId` na podstawie bieżącego konta. W bloku `init` podłącza obserwatora zmian sesji. `loading` i `error` sterują wskaźnikiem postępu i tekstem błędu. |
| [AuthViewModel.kt:32](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L32) · `login` | Przycisk w [LoginScreen.kt:70](app/src/main/java/com/example/kalorie/LoginScreen.kt#L70). Sprawdza puste pola, rozpoczyna logowanie i aktualizuje stan po zakończeniu zadania Firebase. |
| [AuthViewModel.kt:52](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L52) · `register` | Przycisk w [LoginScreen.kt:80](app/src/main/java/com/example/kalorie/LoginScreen.kt#L80). Sprawdza obecność e-maila i minimum sześć znaków hasła, a potem zleca utworzenie konta. |
| [AuthViewModel.kt:73](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L73) · `logout`, [AuthViewModel.kt:77](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L77) · `onCleared` | Wylogowanie z ustawień dociera do [MainActivity.kt:88](app/src/main/java/com/example/kalorie/MainActivity.kt#L88). Gdy AndroidX zwalnia model widoku, `onCleared` odłącza obserwatora Firebase. |
| [AppViewModel.kt:15](app/src/main/java/com/example/kalorie/AppViewModel.kt#L15) · `AppViewModel` | Wspólny model pulpitu, historii i formularza. Pobiera DAO i tworzy strumień `meals` na podstawie aktualnego identyfikatora. |
| [AppViewModel.kt:34](app/src/main/java/com/example/kalorie/AppViewModel.kt#L34) · `setUser`, [AppViewModel.kt:38](app/src/main/java/com/example/kalorie/AppViewModel.kt#L38) · `savedProducts` | Pierwsza metoda ustawia profil, przy wartości null wybiera `local`. Druga zwraca strumień produktów dla profilu aktualnego w chwili wywołania. Pole wyszukiwania ponawia wywołanie po zmianie profilu. |
| [AppViewModel.kt:40](app/src/main/java/com/example/kalorie/AppViewModel.kt#L40) · `saveMeal` | Formularz w [MainActivity.kt:630](app/src/main/java/com/example/kalorie/MainActivity.kt#L630) przekazuje wpis i składniki. Metoda sprawdza właściciela, wywołuje transakcję i zwraca `Result<Unit>`. Formularz po błędzie wyświetla komunikat. |
| [AppViewModel.kt:50](app/src/main/java/com/example/kalorie/AppViewModel.kt#L50) · `deleteMeal` | Uruchamia usunięcie konkretnego wpisu bieżącego profilu. Obecny interfejs nie wywołuje tej metody. Przycisk „Usuń” w [MainActivity.kt:579](app/src/main/java/com/example/kalorie/MainActivity.kt#L579) dotyczy składnika przed zapisem. |
| [KaloriePreferences.kt:7](app/src/main/java/com/example/kalorie/KaloriePreferences.kt#L7) · `NutritionGoals`, [KaloriePreferences.kt:14](app/src/main/java/com/example/kalorie/KaloriePreferences.kt#L14) · `KaloriePreferences` | Model celów i dostęp do preferencji. Wartości domyślne aplikacji to 2200 kcal, 140 g białka, 75 g tłuszczu i 250 g węglowodanów. |
| [KaloriePreferences.kt:38](app/src/main/java/com/example/kalorie/KaloriePreferences.kt#L38) · `updateGoal` | Po zatwierdzeniu okna ustawień zmienia jedno pole celów i zapisuje je na urządzeniu. Cel energii przyjmuje całkowite kcal, a cele masy także wartości dziesiętne. Funkcja `readMass` wczytuje cele zapisane w gramach i obsługuje starsze preferencje całkowite. |
| [KaloriePreferences.kt:52](app/src/main/java/com/example/kalorie/KaloriePreferences.kt#L52) · `setDarkTheme`, [KaloriePreferences.kt:57](app/src/main/java/com/example/kalorie/KaloriePreferences.kt#L57) · `setUseOunces` | Przełączniki w ustawieniach aktualizują strumienie i preferencje. Motyw odczytuje aktywność. Jednostkę dla wszystkich ekranów udostępnia `CompositionLocalProvider`. |
| [SettingsScreen.kt:16](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L16) · `SettingsScreen`, [SettingsScreen.kt:116](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L116) · `GoalSetting` | Ekran otwierany w [MainActivity.kt:191](app/src/main/java/com/example/kalorie/MainActivity.kt#L191). Pomocnicza karta przyjmuje tytuł, wartość i reakcję na kliknięcie. Otwiera edycję celu lub informacje o aplikacji. |

### 3.3. Modele żywieniowe, formularz i wyszukiwanie online

| Plik i symbol | Rola w aplikacji |
|---|---|
| [NutritionModels.kt:3](app/src/main/java/com/example/kalorie/NutritionModels.kt#L3) · `Nutrition` | Przechowuje energię w kcal oraz białko, tłuszcz, węglowodany i błonnik w gramach. Domyślne zera stanowią punkt wyjścia przy sumowaniu. |
| [NutritionModels.kt:10](app/src/main/java/com/example/kalorie/NutritionModels.kt#L10) · `forGrams`, [NutritionModels.kt:21](app/src/main/java/com/example/kalorie/NutritionModels.kt#L21) · `operator plus` | Pierwsza metoda zwraca przeliczone wartości dla podanej masy. Druga umożliwia zapis `sum + item.nutrition` i dodaje odpowiadające sobie pola. |
| [NutritionModels.kt:30](app/src/main/java/com/example/kalorie/NutritionModels.kt#L30) · `FoodProduct`, [NutritionModels.kt:36](app/src/main/java/com/example/kalorie/NutritionModels.kt#L36) · `MealIngredient` | Produkt zawiera kod, nazwę i dane na 100 g. Składnik łączy produkt z masą w gramach. Getter `nutrition` oblicza wartości porcji przy odczycie. Formularz przelicza uncje na gramy mnożnikiem 28,349523125. |
| [NutritionModels.kt:44](app/src/main/java/com/example/kalorie/NutritionModels.kt#L44) · `SavedMeal` | Model używany przez plikowy mechanizm `MealStorage`. Getter `totalNutrition` sumuje składniki. Bieżący zapis Room korzysta z `MealEntity`. |
| [NutritionModels.kt:63](app/src/main/java/com/example/kalorie/NutritionModels.kt#L63) · `SearchState` | Przechowuje produkty z API, numer kolejnej strony, stan ładowania i ewentualny błąd. `append` dołącza stronę `ProductPage` bez powtarzania kodów, a `hasNextPage` sprawdza liczbę rekordów i łączną liczbę wyników. |
| [ManualProductForm.kt:12](app/src/main/java/com/example/kalorie/ManualProductForm.kt#L12) · `parseLabel` | Odczytuje pięć pól w kolejności energia, białko, tłuszcz, węglowodany, błonnik. Akceptuje przecinek i kropkę. Puste opcjonalne pola zamienia na zero. Brak kalorii, niepoprawne liczby lub wartości przekraczające limity dla wybranej porcji odniesienia zwracają null. |
| [ManualProductForm.kt:25](app/src/main/java/com/example/kalorie/ManualProductForm.kt#L25) · `ManualProductForm` | Na ekranie dodawania rozwija formularz. Po walidacji nazwy i etykiety generuje identyfikator z prefiksem `local-` i przekazuje produkt przez `onSelect`. Każde nowe ręczne wpisanie tworzy osobny kod. |
| [NutritionViewModel.kt:24](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L24) · `clearSearch` | Anuluje zadanie i zeruje stan przy zmianie frazy, utracie sieci lub wyjściu z wyszukiwarki. |
| [NutritionViewModel.kt:30](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L30) · `search` | Po wpisaniu nazwy [ProductSearch.kt:55](app/src/main/java/com/example/kalorie/ProductSearch.kt#L55) uruchamia wyszukiwanie. `loadPage` czeka 800 ms przed pierwszym żądaniem, pobiera stronę i zachowuje wcześniejsze wyniki w razie błędu. Kolejną stronę lub ponowienie użytkownik uruchamia przyciskiem. |
| [NutritionRepository.kt:17](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L17) · `searchProducts` | Wywołanie w [NutritionViewModel.kt:45](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L45). Wysyła GET do `https://world.openfoodfacts.org/cgi/search.pl` z zakodowaną frazą i numerem strony po 10 wyników. Odczytuje `products`, pomija rekordy bez nazwy, kodu, obiektu składników lub pola energii. Brakujące makroskładniki otrzymują zero. |
| [NutritionRepository.kt:156](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L156) · `ApiException` | Przenosi kod HTTP spoza zakresu 200–299 do obsługi błędów. Model widoku rozróżnia m.in. 429, błędy 5xx, brak rozpoznania hosta, przekroczenie czasu i inne błędy odczytu. |

**Ponawianie żądań.** Repozytorium ustawia po 10 sekund na połączenie i odczyt. Przy wyjątkach wejścia/wyjścia lub kodach 429, 502, 503 i 504 wykonuje do czterech prób z odstępami 1, 2 i 3 sekundy. Podczas awarii serwera nadal można wybierać produkty lokalne.

### 3.4. Baza danych, tryb offline i historia

| Plik i symbol | Rola oraz powiązania |
|---|---|
| [KalorieDatabase.kt:14](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L14) · `KalorieDatabase` | Deklaruje encje `MealEntity` i `SavedProduct` oraz wersję schematu 2. `mealDao()` w wierszu 16 udostępnia interfejs operacji na danych. |
| [KalorieDatabase.kt:22](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L22) · `getDatabase` | Wywołanie w [AppViewModel.kt:19](app/src/main/java/com/example/kalorie/AppViewModel.kt#L19). Tworzy jedną współdzieloną instancję `kalorie_database` z migracją 1 → 2. Synchronizacja chroni inicjalizację przed równoległym utworzeniem dwóch instancji. |
| [MealEntity.kt:7](app/src/main/java/com/example/kalorie/MealEntity.kt#L7) · `MealEntity` | Opis wiersza tabeli `meals`. Formularz zapisuje sumy do szybkiego wyświetlenia oraz pełny skład do późniejszego odczytu szczegółów. |
| [MealMapper.kt:7](app/src/main/java/com/example/kalorie/MealMapper.kt#L7) · `ingredientsToJson` | Wywołanie w [MainActivity.kt:626](app/src/main/java/com/example/kalorie/MainActivity.kt#L626). Zamienia listę na tekst JSON. Każdy element zawiera `code`, `name`, `grams` i zagnieżdżone `nutritionPer100g`. Ten format odczytują szczegóły i migracja. |
| [MealDao.kt:17](app/src/main/java/com/example/kalorie/MealDao.kt#L17) · `observeMeals`, [MealDao.kt:23](app/src/main/java/com/example/kalorie/MealDao.kt#L23) · `observeProducts` | Zapytania zwracają strumienie danych wybranego użytkownika. Posiłki są uporządkowane od najnowszego, a produkty według ostatniego użycia malejąco i następnie nazwy. |
| [MealDao.kt:20](app/src/main/java/com/example/kalorie/MealDao.kt#L20) · `insertMeal`, [MealDao.kt:26](app/src/main/java/com/example/kalorie/MealDao.kt#L26) · `insertProducts` | Room generuje operacje wstawienia. Przy konflikcie klucza `REPLACE` zastępuje odpowiedni rekord. Obie metody wywołuje `saveWithProducts`. |
| [MealDao.kt:29](app/src/main/java/com/example/kalorie/MealDao.kt#L29) · `saveWithProducts` | W transakcji zapisuje posiłek i przekształca składniki w rekordy produktów. Błąd drugiej operacji powoduje wycofanie całej transakcji. |
| [MealDao.kt:35](app/src/main/java/com/example/kalorie/MealDao.kt#L35) · `deleteMeal` | Zapytanie DELETE wymaga zgodności identyfikatora posiłku i właściciela. Wywołuje je metoda modelu aplikacji o tej samej nazwie. |
| [SavedProduct.kt:11](app/src/main/java/com/example/kalorie/SavedProduct.kt#L11) · `SavedProduct`, [SavedProduct.kt:18](app/src/main/java/com/example/kalorie/SavedProduct.kt#L18) · `toProduct` | Wiersz tabeli produktów przechowuje pola żywieniowe przez `@Embedded`. Kliknięcie w [NutritionModels.kt:77](app/src/main/java/com/example/kalorie/NutritionModels.kt#L77) odtwarza `FoodProduct` bez poprzedniej gramatury. |
| [SavedProduct.kt:21](app/src/main/java/com/example/kalorie/SavedProduct.kt#L21) · `FoodProduct.savedFor` | Funkcja rozszerzająca używana w [MealDao.kt:31](app/src/main/java/com/example/kalorie/MealDao.kt#L31). Do danych produktu dołącza właściciela i datę posiłku jako czas ostatniego użycia. |
| [SavedProduct.kt:24](app/src/main/java/com/example/kalorie/SavedProduct.kt#L24) · `matching` | Funkcja rozszerzająca listę, wywoływana w [NutritionModels.kt:77](app/src/main/java/com/example/kalorie/NutritionModels.kt#L77). Usuwa skrajne spacje zapytania i wyszukuje fragment nazwy bez rozróżniania wielkości liter. Puste zapytanie pokazuje wszystko. |
| [SavedProduct.kt:28](app/src/main/java/com/example/kalorie/SavedProduct.kt#L28) · `migration1To2.migrate` | Przy otwarciu bazy w wersji 1 tworzy tabelę produktów. Przechodzi przez posiłki od najstarszego i odczytuje JSON, aby nowsze dane zastąpiły starsze dla tego samego klucza. Pomija błędne tablice JSON i niekompletne rekordy. Rejestracja w [KalorieDatabase.kt:28](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L28). |
| [ProductSearch.kt:20](app/src/main/java/com/example/kalorie/ProductSearch.kt#L20) · `rememberOnline` | `connected` sprawdza sieć domyślną. `onCapabilitiesChanged` i `onLost` reagują na zmiany połączenia. Android potwierdza dostęp do internetu przez NET_CAPABILITY_VALIDATED. Po odzyskaniu sieci aktualna fraza jest wyszukiwana ponownie. |
| [ProductSearch.kt:45](app/src/main/java/com/example/kalorie/ProductSearch.kt#L45) · `ProductSearch` | Wspólna lista wyników. [NutritionModels.kt:75](app/src/main/java/com/example/kalorie/NutritionModels.kt#L75) (`productResults`) filtruje zapisane produkty po nazwie i dołącza wyniki API tylko dla niepustej frazy online. Przy zgodnym kodzie pierwszeństwo ma zapisany produkt. Po wyborze wywołuje `selectProduct`. |
| [MealDetailsScreen.kt:17](app/src/main/java/com/example/kalorie/MealDetailsScreen.kt#L17) · `MealDetailsScreen`, [MealDetailsScreen.kt:66](app/src/main/java/com/example/kalorie/MealDetailsScreen.kt#L66) · `NutritionRow` | Wywołanie w [MainActivity.kt:339](app/src/main/java/com/example/kalorie/MainActivity.kt#L339). Widok pokazuje datę, sumy oraz nazwy i masy składników. `NutritionRow` formatuje wiersz składnika odżywczego. Błędny JSON wyświetla komunikat o problemie z odczytem. |

**Osobny mechanizm plikowy.** [MealStorage.kt:10](app/src/main/java/com/example/kalorie/MealStorage.kt#L10) zawiera klasę `MealStorage`, do której nie odwołuje się bieżąca ścieżka zapisu. `save` (wiersz 14) dopisuje posiłek do listy, zapisuje plik tymczasowy i zmienia jego nazwę na `meals.json`. `load` (33) wykonuje odczyt w tle. `readInternal` (38) rekonstruuje obiekty `SavedMeal`, a `toJson` (84) serializuje pojedynczy posiłek. Migracja Room czyta tabelę `meals`, więc nie importuje tego pliku.

### 3.5. Czujniki — StepCounter.kt

| Definicja | Zachowanie |
|---|---|
| [StepCounter.kt:35](app/src/main/java/com/example/kalorie/StepCounter.kt#L35) · `StepCounterCard` | Karta osadzona w [MainActivity.kt:262](app/src/main/java/com/example/kalorie/MainActivity.kt#L262). Najpierw szuka `TYPE_STEP_DETECTOR`, a w razie jego braku wybiera `TYPE_STEP_COUNTER`. Gdy brakuje obu czujników lub rejestracja odbiorcy nie powiedzie się, karta korzysta z dostępnego akcelerometru. Jeśli urządzenie udostępnia oba tryby, można zmienić źródło pomiaru przyciskiem. |
| [StepCounter.kt:47](app/src/main/java/com/example/kalorie/StepCounter.kt#L47) · `hasPermission` | Dla API poniżej 29 zwraca prawdę. Od API 29 sprawdza uprawnienie do rozpoznawania aktywności. Użytkownik może uruchomić systemowe pytanie przyciskiem „Włącz licznik”. |
| [StepCounter.kt:76](app/src/main/java/com/example/kalorie/StepCounter.kt#L76) · `onSensorChanged` | Android dostarcza odczyt. Zdarzenie detektora dodaje jeden krok. Odczyt licznika sumarycznego przechodzi przez `delta`. Zdarzenia od nieaktywnego odbiorcy są ignorowane. |
| [StepCounter.kt:27](app/src/main/java/com/example/kalorie/StepCounter.kt#L27) · `StepCounter.delta` | Zapamiętuje poprzedni odczyt. Pierwszy ustala poziom początkowy. Kolejne zwracają nieujemną różnicę. Odczyty 400, 403, 1, 3 dają przyrosty 0, 3, 0, 2. |
| [StepCounter.kt:75](app/src/main/java/com/example/kalorie/StepCounter.kt#L75) · `onAccuracyChanged` | Wymagana metoda interfejsu odbiorcy. Zmiana dokładności nie wpływa na stan karty, więc metoda zwraca `Unit`. |
| [StepCounter.kt:62](app/src/main/java/com/example/kalorie/StepCounter.kt#L62) · `stop` | Wyrejestrowuje odbiorcę przy pauzie i usunięciu karty. Po wznowieniu kod ponownie sprawdza uprawnienie i zakłada odbiorcę z nowym punktem odniesienia. |
| [MotionStepDetector.kt:11](app/src/main/java/com/example/kalorie/MotionStepDetector.kt#L11) · `sample` | Oblicza długość wektora przyspieszenia i porównuje ją z wygładzonym poziomem odniesienia. Zlicza wzrost o co najmniej 1,6 m/s², po czym czeka na spadek odchylenia poniżej 0,4 m/s². Minimalny odstęp między krokami wynosi 280 ms. Wynik jest szacunkowy, ponieważ także potrząśnięcie urządzeniem może wywołać impuls. |

Kroki nie zmieniają celu kalorii ani sumy spożycia. Licznik nie działa w tle. Przejście do innej zakładki usuwa kartę i kończy sesję.

### 3.6. Dodatkowy motyw Compose

| Plik | Przeznaczenie |
|---|---|
| [Color.kt:1](app/src/main/java/com/example/kalorie/ui/theme/Color.kt#L1) | Definiuje odcienie fioletu i różu wykorzystywane przez palety w `Theme.kt`. |
| [Type.kt:10](app/src/main/java/com/example/kalorie/ui/theme/Type.kt#L10) | Obiekt `Typography` ustala m.in. wielkość i odstęp wierszy tekstu `bodyLarge`. |
| [Theme.kt:37](app/src/main/java/com/example/kalorie/ui/theme/Theme.kt#L37) | `KalorieTheme` wybiera paletę jasną, ciemną lub dynamiczną od API 31 i przekazuje typografię do `MaterialTheme`. Obecnie aktywność definiuje własną paletę w [MainActivity.kt:35](app/src/main/java/com/example/kalorie/MainActivity.kt#L35), więc ta funkcja pozostaje niewykorzystana. |

<a id="api"></a>
## 4. Funkcje wbudowane, systemowe i biblioteczne

Funkcje własne z rozdziału 3 opisują zachowanie dziennika. Poniżej pogrupowano używane w nich operacje według dostawcy. Adnotacje, klasy i właściwości oznaczono zgodnie z ich rolą.

### Kotlin i biblioteka standardowa

| Funkcja lub konstrukcja | Zastosowanie i przykład w kodzie |
|---|---|
| `filter`, `sumOf`, `find` | Wybierają dzisiejsze wpisy, sumują wybrane pole albo wyszukują pierwszy pasujący posiłek. [MainActivity.kt:211](app/src/main/java/com/example/kalorie/MainActivity.kt#L211), [MainActivity.kt:320](app/src/main/java/com/example/kalorie/MainActivity.kt#L320). |
| `fold`, `map`, `forEach`, `toList` | Redukują składniki do jednej sumy, tworzą listę produktów, przechodzą po elementach lub tworzą kopię listy do zapisu. [MainActivity.kt:480](app/src/main/java/com/example/kalorie/MainActivity.kt#L480), [MealDao.kt:31](app/src/main/java/com/example/kalorie/MealDao.kt#L31), [MealMapper.kt:7](app/src/main/java/com/example/kalorie/MealMapper.kt#L7), [MainActivity.kt:615](app/src/main/java/com/example/kalorie/MainActivity.kt#L615). |
| `trim`, `contains`, `isBlank`, `ifEmpty`, `replace` | Oczyszczają tekst, sprawdzają dopasowanie i normalizują separator dziesiętny. [SavedProduct.kt:24](app/src/main/java/com/example/kalorie/SavedProduct.kt#L24), [ManualProductForm.kt:12](app/src/main/java/com/example/kalorie/ManualProductForm.kt#L12). |
| `toDoubleOrNull`, `toIntOrNull`, `isFinite`, `coerceIn`, `coerceAtLeast` | Pozwalają wykryć błędne liczby, odrzucić nieskończoność i ograniczyć zakres paska lub przyrostu kroków. [MainActivity.kt:529](app/src/main/java/com/example/kalorie/MainActivity.kt#L529), [SettingsScreen.kt:16](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L16), [MainActivity.kt:232](app/src/main/java/com/example/kalorie/MainActivity.kt#L232), [StepCounter.kt:27](app/src/main/java/com/example/kalorie/StepCounter.kt#L27). |
| `copy`, `let`, `also`, `use` | `copy` to metoda generowana dla klasy danych. Tworzy zmienioną kopię celu. `let` wykonuje blok na wartości, `also` zachowuje wynik po przypisaniu instancji bazy, a `use` zamyka zasób po zakończeniu bloku. [KaloriePreferences.kt:38](app/src/main/java/com/example/kalorie/KaloriePreferences.kt#L38), [StepCounter.kt:62](app/src/main/java/com/example/kalorie/StepCounter.kt#L62), [KalorieDatabase.kt:22](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L22), [SavedProduct.kt:28](app/src/main/java/com/example/kalorie/SavedProduct.kt#L28). |
| `check`, `Result.success`, `Result.failure`, `runCatching`, `getOrNull` | Sprawdzają właściciela, reprezentują wynik zapisu albo umożliwiają obsługę błędu dekodowania składników. [AppViewModel.kt:40](app/src/main/java/com/example/kalorie/AppViewModel.kt#L40), [MealDetailsScreen.kt:17](app/src/main/java/com/example/kalorie/MealDetailsScreen.kt#L17). |

### Compose, AndroidX i współbieżność

Każdy wiersz opisuje jedno wywołanie lub pojęcie i wskazuje konkretny przykład w kodzie. Funkcje, klasy, właściwości i adnotacje pełnią różne role. Na przykład `@Composable` oznacza funkcję tworzącą interfejs, a `Text` wyświetla napis. Rekompozycja oznacza ponowne wykonanie fragmentu interfejsu po zmianie obserwowanego stanu.

#### 1. Uruchomienie interfejsu i motyw

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 1 | `ComponentActivity` | Klasa bazowa ekranu Androida. MainActivity dziedziczy po niej obsługę cyklu życia i możliwość osadzenia Compose. | [MainActivity.kt:29](app/src/main/java/com/example/kalorie/MainActivity.kt#L29) |
| 2 | `onCreate(savedInstanceState)` | Android wywołuje tę nadpisaną metodę przy tworzeniu aktywności. Aplikacja najpierw wywołuje implementację klasy bazowej, potem ustawia interfejs. | [MainActivity.kt:30](app/src/main/java/com/example/kalorie/MainActivity.kt#L30) |
| 3 | `setContent` | Przyjmuje blok z interfejsem Compose. W tym bloku aplikacja odczytuje preferencje i uruchamia główny widok KalorieRoot. | [MainActivity.kt:33](app/src/main/java/com/example/kalorie/MainActivity.kt#L33) |
| 4 | `@Composable` | Adnotacja oznacza funkcję uczestniczącą w budowaniu interfejsu. Compose może ponownie wykonać jej fragmenty, gdy zmieni się odczytywany stan. | [MainActivity.kt:52](app/src/main/java/com/example/kalorie/MainActivity.kt#L52) |
| 5 | `Color(...)` | Tworzy wartość koloru z liczby w formacie ARGB. Wartość 0xFF27966B oznacza nieprzezroczystą zieleń używaną jako kolor główny. | [MainActivity.kt:26](app/src/main/java/com/example/kalorie/MainActivity.kt#L26) |
| 6 | `darkColorScheme(primary = Green)` | Tworzy ciemną paletę Material 3. Aplikacja wybiera ją po włączeniu ciemnego motywu w ustawieniach. | [MainActivity.kt:36](app/src/main/java/com/example/kalorie/MainActivity.kt#L36) |
| 7 | `lightColorScheme(primary = Green)` | Tworzy jasną paletę z tym samym zielonym kolorem głównym. Jest używana przy wyłączonym ciemnym motywie. | [MainActivity.kt:37](app/src/main/java/com/example/kalorie/MainActivity.kt#L37) |
| 8 | `MaterialTheme` | Udostępnia kolory, typografię i kształty wszystkim elementom wewnątrz bloku. Zmiana palety wpływa na komponenty korzystające z motywu. | [MainActivity.kt:38](app/src/main/java/com/example/kalorie/MainActivity.kt#L38) |
| 9 | `MaterialTheme.colorScheme` | Właściwość dająca dostęp do aktywnej palety. Podtytuł pulpitu pobiera z niej kolor onSurfaceVariant. | [MainActivity.kt:237](app/src/main/java/com/example/kalorie/MainActivity.kt#L237) |
| 10 | `MaterialTheme.typography` | Właściwość udostępniająca zestaw stylów tekstu. Nagłówek ustawień korzysta ze stylu headlineMedium. | [SettingsScreen.kt:24](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L24) |
| 11 | `isSystemInDarkTheme()` | Odczytuje ustawienie systemowe. Jest domyślną wartością parametru w dodatkowym KalorieTheme. Aktywny ekran korzysta z preferencji aplikacji. | [Theme.kt:38](app/src/main/java/com/example/kalorie/ui/theme/Theme.kt#L38) |
| 12 | `dynamicDarkColorScheme(context)` | Tworzy ciemną paletę na podstawie kolorów systemowych. Dodatkowy KalorieTheme przewiduje ten wariant od API 31. | [Theme.kt:46](app/src/main/java/com/example/kalorie/ui/theme/Theme.kt#L46) |
| 13 | `dynamicLightColorScheme(context)` | Tworzy jasną paletę dynamiczną. Tak jak wariant ciemny występuje w niewywoływanym obecnie KalorieTheme. | [Theme.kt:46](app/src/main/java/com/example/kalorie/ui/theme/Theme.kt#L46) |
| 14 | `Typography(...)` | Konstruktor zestawu stylów tekstu dla dodatkowego motywu. Projekt definiuje w nim styl bodyLarge. | [Type.kt:10](app/src/main/java/com/example/kalorie/ui/theme/Type.kt#L10) |
| 15 | `TextStyle(...)` | Konstruktor pojedynczego stylu. Ustawia rodzinę i grubość czcionki, rozmiar, wysokość wiersza oraz odstępy liter. | [Type.kt:11](app/src/main/java/com/example/kalorie/ui/theme/Type.kt#L11) |

#### 2. Stan Compose i aktualizowanie widoku

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 16 | `remember` | Zachowuje wynik obliczenia między ponownymi wykonaniami tego samego fragmentu interfejsu. Dzięki temu zwykłe odświeżenie ekranu nie tworzy kolejnego obiektu preferencji. | [MainActivity.kt:34](app/src/main/java/com/example/kalorie/MainActivity.kt#L34) |
| 17 | `remember(saved, query, online, state.products)` | Wariant z kluczami przelicza listę, kiedy zmienią się zapisane produkty, fraza, dostępność sieci lub wyniki z API. | [ProductSearch.kt:60](app/src/main/java/com/example/kalorie/ProductSearch.kt#L60) |
| 18 | `rememberSaveable` | Zachowuje wartość w trakcie pracy widoku i umożliwia jej przywrócenie po odtworzeniu aktywności. Tutaj przechowuje wybór trybu gościa. | [MainActivity.kt:59](app/src/main/java/com/example/kalorie/MainActivity.kt#L59) |
| 19 | `mutableStateOf(false)` | Tworzy obserwowalny stan z wartością początkową false. Zmiana showAddMeal powoduje przełączenie między formularzem a zwykłym widokiem. | [MainActivity.kt:109](app/src/main/java/com/example/kalorie/MainActivity.kt#L109) |
| 20 | `mutableIntStateOf(0)` | Przechowuje obserwowalną liczbę całkowitą. Liczby 0, 1 i 2 wskazują odpowiednio pulpit, historię i ustawienia. | [MainActivity.kt:105](app/src/main/java/com/example/kalorie/MainActivity.kt#L105) |
| 21 | `mutableStateListOf<MealIngredient>()` | Tworzy listę, której zmiany obserwuje Compose. Po dodaniu lub usunięciu składnika widok aktualizuje skład i sumy wartości odżywczych. | [MainActivity.kt:477](app/src/main/java/com/example/kalorie/MainActivity.kt#L477) |
| 22 | `ingredients.add(...)` | Dodaje do obserwowanej listy wybrany produkt z masą przeliczoną na gramy. Zmiana dotyczy szkicu posiłku. | [MainActivity.kt:538](app/src/main/java/com/example/kalorie/MainActivity.kt#L538) |
| 23 | `ingredients.remove(ingredient)` | Usuwa pierwsze pasujące wystąpienie składnika ze szkicu. Operacja nie kasuje produktu zapisanego w Room. | [MainActivity.kt:579](app/src/main/java/com/example/kalorie/MainActivity.kt#L579) |
| 24 | `getValue(...)` | Operator odczytu delegowanej właściwości. Zapis z użyciem by pozwala odczytać dark jako wartość logiczną bez jawnego odwołania do pola value. | [MainActivity.kt:35](app/src/main/java/com/example/kalorie/MainActivity.kt#L35) |
| 25 | `setValue(...)` | Operator zapisu delegowanej właściwości. Przypisanie null do selectedProduct usuwa bieżący wybór i przywraca wyszukiwarkę. | [MainActivity.kt:512](app/src/main/java/com/example/kalorie/MainActivity.kt#L512) |
| 26 | `viewModel()` | Pobiera instancję modelu widoku związaną z bieżącym właścicielem albo tworzy ją przy pierwszym użyciu. Typ zmiennej wskazuje tutaj AuthViewModel. | [MainActivity.kt:55](app/src/main/java/com/example/kalorie/MainActivity.kt#L55) |
| 27 | `collectAsState()` | Zamienia StateFlow na stan odczytywany przez Compose. Pierwszą wartością jest bieżąca lista posiłków. Kolejne emisje powodują aktualizację podsumowania. | [MainActivity.kt:216](app/src/main/java/com/example/kalorie/MainActivity.kt#L216) |
| 28 | `collectAsState(initial = null)` | Wariant dla Flow wymaga wartości początkowej. Null oznacza oczekiwanie na pierwszy wynik Room, a pusta lista oznacza zakończony odczyt bez produktów. | [ProductSearch.kt:49](app/src/main/java/com/example/kalorie/ProductSearch.kt#L49) |
| 29 | `key(activeUserId)` | Wiąże tożsamość fragmentu interfejsu z profilem. Zmiana identyfikatora tworzy nowy fragment z własnym stanem lokalnym. | [MainActivity.kt:82](app/src/main/java/com/example/kalorie/MainActivity.kt#L82) |
| 30 | `LaunchedEffect(activeUserId)` | Uruchamia korutynę po wejściu do kompozycji i ponownie po zmianie klucza. Ustawia aktywny profil w AppViewModel. Poprzednie zadanie jest anulowane przy zmianie klucza lub usunięciu widoku. | [MainActivity.kt:69](app/src/main/java/com/example/kalorie/MainActivity.kt#L69) |
| 31 | `DisposableEffect(model, query, online)` | Wykonuje blok po utworzeniu fragmentu i definiuje sposób jego sprzątania. Przy zmianie frazy lub sieci kończy poprzedni efekt i rozpoczyna nowy. Do API trafia tylko niepusta fraza przy działającej sieci. | [ProductSearch.kt:54](app/src/main/java/com/example/kalorie/ProductSearch.kt#L54) |
| 32 | `onDispose` | Określa czynność wykonywaną przed zastąpieniem lub usunięciem efektu. Wyszukiwarka wywołuje clearSearch, aby anulować stare zadanie i wyczyścić jego wyniki. | [ProductSearch.kt:56](app/src/main/java/com/example/kalorie/ProductSearch.kt#L56) |

#### 3. Układ ekranu, nawigacja i przewijanie

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 33 | `Scaffold` | Organizuje ekran z miejscem na dolny pasek i obszarem treści. Przekazuje do treści odstępy innerPadding, aby pasek nie zasłaniał widoku. | [MainActivity.kt:112](app/src/main/java/com/example/kalorie/MainActivity.kt#L112) |
| 34 | `NavigationBar` | Tworzy dolny pasek zakładek. Podczas dodawania posiłku aplikacja pomija go w układzie. | [MainActivity.kt:117](app/src/main/java/com/example/kalorie/MainActivity.kt#L117) |
| 35 | `NavigationBarItem` | Tworzy jedną zakładkę. Parametr selected steruje wyróżnieniem, a onClick zmienia numer ekranu. Pierwsza pozycja otwiera pulpit. | [MainActivity.kt:120](app/src/main/java/com/example/kalorie/MainActivity.kt#L120) |
| 36 | `Icon` | Rysuje ikonę zakładki. Parametr contentDescription przekazuje jej opis narzędziom dostępności. | [MainActivity.kt:124](app/src/main/java/com/example/kalorie/MainActivity.kt#L124) |
| 37 | `Column` | Układa elementy jeden pod drugim. Główna kolumna mieści aktualny ekran, a jej zawartość można przewijać. | [MainActivity.kt:160](app/src/main/java/com/example/kalorie/MainActivity.kt#L160) |
| 38 | `Row` | Układa elementy obok siebie. W karcie makroskładnika umieszcza w jednym wierszu nazwę i wartość. | [MainActivity.kt:294](app/src/main/java/com/example/kalorie/MainActivity.kt#L294) |
| 39 | `Box` | Pozwala pozycjonować elementy w jednym obszarze. Podczas zmiany profilu umieszcza wskaźnik oczekiwania na środku ekranu. | [MainActivity.kt:78](app/src/main/java/com/example/kalorie/MainActivity.kt#L78) |
| 40 | `Spacer` | Wstawia pusty element o określonym rozmiarze. Na ekranie logowania tworzy odstęp 50 dp przed nagłówkiem. | [LoginScreen.kt:39](app/src/main/java/com/example/kalorie/LoginScreen.kt#L39) |
| 41 | `HorizontalDivider` | Rysuje linię poziomą oddzielającą kalorie od szczegółowej listy składników odżywczych. | [MealDetailsScreen.kt:34](app/src/main/java/com/example/kalorie/MealDetailsScreen.kt#L34) |
| 42 | `Arrangement.spacedBy(18.dp)` | Ustala stały odstęp między kolejnymi elementami kolumny. Nie dodaje marginesu przed pierwszym ani po ostatnim elemencie. | [MainActivity.kt:166](app/src/main/java/com/example/kalorie/MainActivity.kt#L166) |
| 43 | `Arrangement.SpaceBetween` | Wartość określająca rozmieszczenie dzieci. Wolna przestrzeń rozdziela nazwę makroskładnika i jego wynik. | [MainActivity.kt:296](app/src/main/java/com/example/kalorie/MainActivity.kt#L296) |
| 44 | `Alignment.Center` | Wartość wyrównania, która centruje zawartość Box w pionie i poziomie. | [MainActivity.kt:80](app/src/main/java/com/example/kalorie/MainActivity.kt#L80) |
| 45 | `Alignment.CenterVertically` | Wyrównuje elementy wiersza historii względem jego środka w pionie. | [MainActivity.kt:367](app/src/main/java/com/example/kalorie/MainActivity.kt#L367) |
| 46 | `Modifier` | Punkt początkowy łańcucha modyfikatorów. Kolejność wywołań wpływa na rozmiar, odstępy i obszar interakcji elementu. | [MainActivity.kt:161](app/src/main/java/com/example/kalorie/MainActivity.kt#L161) |
| 47 | `fillMaxSize()` | Rozciąga główną kolumnę do maksymalnej dostępnej szerokości i wysokości rodzica. | [MainActivity.kt:162](app/src/main/java/com/example/kalorie/MainActivity.kt#L162) |
| 48 | `fillMaxWidth()` | Rozciąga kartę kalorii na dostępną szerokość. Wysokość nadal wynika z zawartości i pozostałych ograniczeń. | [MainActivity.kt:239](app/src/main/java/com/example/kalorie/MainActivity.kt#L239) |
| 49 | `padding(innerPadding)` | Odsuwa treść od krawędzi o wartości wyliczone przez Scaffold. Kolejne wywołanie padding dodaje wewnętrzny odstęp 20 dp. | [MainActivity.kt:163](app/src/main/java/com/example/kalorie/MainActivity.kt#L163) |
| 50 | `height(10.dp)` | Ustawia żądaną wysokość paska postępu kalorii w granicach dopuszczonych przez rodzica. | [MainActivity.kt:252](app/src/main/java/com/example/kalorie/MainActivity.kt#L252) |
| 51 | `heightIn(max = 300.dp)` | Ogranicza wysokość wyników do 300 dp. Krótsza lista może zająć mniej miejsca, a dłuższa przewija się wewnątrz tego obszaru. | [ProductSearch.kt:90](app/src/main/java/com/example/kalorie/ProductSearch.kt#L90) |
| 52 | `weight(1f)` | Przydziela kolumnie z nazwą i kaloriami pozostałą szerokość wiersza po uwzględnieniu elementów bez wagi. | [MainActivity.kt:369](app/src/main/java/com/example/kalorie/MainActivity.kt#L369) |
| 53 | `background(Color.White)` | Rysuje białe tło pod etykietą pola e-mail, aby ciemny napis pozostał czytelny także po przesunięciu etykiety nad pole. | [LoginScreen.kt:53](app/src/main/java/com/example/kalorie/LoginScreen.kt#L53) |
| 54 | `clickable(onClick = onClick)` | Pozwala nacisnąć całą kartę ustawienia. Wykonuje przekazaną akcję, na przykład otwarcie edycji celu. | [SettingsScreen.kt:118](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L118) |
| 55 | `rememberScrollState()` | Tworzy i zapamiętuje stan przewijania, w tym aktualne przesunięcie zawartości. | [MainActivity.kt:164](app/src/main/java/com/example/kalorie/MainActivity.kt#L164) |
| 56 | `verticalScroll(...)` | Dodaje pionowe przewijanie kolumny z użyciem przekazanego stanu. Umożliwia dotarcie do elementów poniżej dolnej krawędzi ekranu. | [MainActivity.kt:164](app/src/main/java/com/example/kalorie/MainActivity.kt#L164) |
| 57 | `LazyColumn` | Tworzy pionową listę, która przygotowuje wiersze w miarę potrzeby. Jest używana dla połączonych wyników lokalnych i internetowych. | [ProductSearch.kt:90](app/src/main/java/com/example/kalorie/ProductSearch.kt#L90) |
| 58 | `items(results, key = ...)` | Opisuje sposób wyświetlenia każdego produktu. Kod produktu stanowi stabilny klucz, dzięki któremu Compose rozpoznaje wiersz po zmianie listy. | [ProductSearch.kt:91](app/src/main/java/com/example/kalorie/ProductSearch.kt#L91) |
| 59 | `dp` | Właściwość rozszerzająca liczbę do wymiaru niezależnego od gęstości pikseli. Aplikacja stosuje ją m.in. dla odstępów i wysokości. | [MainActivity.kt:165](app/src/main/java/com/example/kalorie/MainActivity.kt#L165) |
| 60 | `sp` | Właściwość tworząca jednostkę rozmiaru tekstu uwzględniającą skalowanie czcionek. Nagłówek pulpitu ma rozmiar 30 sp. | [MainActivity.kt:236](app/src/main/java/com/example/kalorie/MainActivity.kt#L236) |

#### 4. Komponenty Material 3 i obsługa formularzy

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 61 | `Text` | Wyświetla tekst z przekazanym stylem. Na karcie kalorii ustala treść nagłówka, rozmiar i grubość czcionki. | [MainActivity.kt:246](app/src/main/java/com/example/kalorie/MainActivity.kt#L246) |
| 62 | `Card` | Grupuje powiązane dane na wspólnym tle. Na pulpicie łączy kalorie, cel i pasek postępu w jeden element. | [MainActivity.kt:238](app/src/main/java/com/example/kalorie/MainActivity.kt#L238) |
| 63 | `Card(onClick = ...)` | Klikalny wariant karty. Po naciśnięciu wpisu historii zapisuje identyfikator posiłku, co otwiera jego szczegóły. | [MainActivity.kt:355](app/src/main/java/com/example/kalorie/MainActivity.kt#L355) |
| 64 | `RoundedCornerShape(24.dp)` | Tworzy kształt z zaokrąglonymi narożnikami. Karta kalorii stosuje promień 24 dp. | [MainActivity.kt:240](app/src/main/java/com/example/kalorie/MainActivity.kt#L240) |
| 65 | `CardDefaults.cardColors(...)` | Przygotowuje zestaw kolorów karty. Pozwala ustawić kolor powierzchni niezależnie od innych elementów ekranu. | [MainActivity.kt:286](app/src/main/java/com/example/kalorie/MainActivity.kt#L286) |
| 66 | `OutlinedTextField` | Tworzy edytowalne pole z obramowaniem. Parametr value dostarcza tekst, onValueChange zapisuje zmianę w stanie, a label opisuje pole. | [LoginScreen.kt:49](app/src/main/java/com/example/kalorie/LoginScreen.kt#L49) |
| 67 | `OutlinedTextFieldDefaults.colors(...)` | Tworzy konfigurację kolorów pól logowania. Tekst pozostaje czarny na białym tle podczas edycji i po utracie fokusu. | [LoginScreen.kt:22](app/src/main/java/com/example/kalorie/LoginScreen.kt#L22) |
| 68 | `PasswordVisualTransformation()` | Tworzy transformację maskującą znaki hasła na ekranie. Formularz nadal przekazuje do logowania oryginalną wartość. | [LoginScreen.kt:63](app/src/main/java/com/example/kalorie/LoginScreen.kt#L63) |
| 69 | `KeyboardOptions(...)` | Przekazuje wskazówki klawiaturze ekranowej. W formularzu wartości odżywczych sugeruje klawiaturę dziesiętną. Poprawność wpisu sprawdza osobno parseLabel. | [ManualProductForm.kt:44](app/src/main/java/com/example/kalorie/ManualProductForm.kt#L44) |
| 70 | `ImeAction.Search` | Wartość określająca akcję klawisza zatwierdzającego w wyszukiwarce. Sugeruje klawiaturze wyświetlenie lupy. | [ProductSearch.kt:75](app/src/main/java/com/example/kalorie/ProductSearch.kt#L75) |
| 71 | `KeyboardActions(...)` | Przypisuje reakcję do akcji klawiatury. Tutaj onSearch usuwa fokus. Samo pobieranie wyników rozpoczyna się po zmianie frazy. | [ProductSearch.kt:76](app/src/main/java/com/example/kalorie/ProductSearch.kt#L76) |
| 72 | `LocalFocusManager.current` | Właściwość udostępniająca menedżer fokusu dla bieżącego interfejsu. Wyszukiwarka używa go po zatwierdzeniu tekstu lub wybraniu produktu. | [ProductSearch.kt:51](app/src/main/java/com/example/kalorie/ProductSearch.kt#L51) |
| 73 | `clearFocus()` | Kończy aktywną edycję pola przy wyborze produktu. Dzięki temu klawiatura ekranowa może się schować. | [ProductSearch.kt:94](app/src/main/java/com/example/kalorie/ProductSearch.kt#L94) |
| 74 | `Button` | Tworzy przycisk głównej akcji. Przycisk zapisu jest aktywny po podaniu nazwy i dodaniu składnika, o ile zapis już nie trwa. | [MainActivity.kt:610](app/src/main/java/com/example/kalorie/MainActivity.kt#L610) |
| 75 | `OutlinedButton` | Tworzy przycisk z obramowaniem. Przycisk „Pokaż więcej” wywołuje loadPage, kiedy istnieje następna strona wyników. | [ProductSearch.kt:125](app/src/main/java/com/example/kalorie/ProductSearch.kt#L125) |
| 76 | `TextButton` | Tworzy przycisk tekstowy. Naciśnięcie „Wróć” wykonuje przekazaną funkcję onBack i zamyka formularz. | [MainActivity.kt:484](app/src/main/java/com/example/kalorie/MainActivity.kt#L484) |
| 77 | `AlertDialog` | Wyświetla okno nad bieżącym ekranem. Przy edycji celu zawiera pole liczbowe, zatwierdzenie, anulowanie i reakcję na zamknięcie. | [SettingsScreen.kt:79](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L79) |
| 78 | `Switch` | Pokazuje stan logiczny i przekazuje nową wartość po przełączeniu. W ustawieniach wywołuje setDarkTheme. | [SettingsScreen.kt:39](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L39) |
| 79 | `SingleChoiceSegmentedButtonRow` | Układa grupę przycisków przeznaczoną do wyboru jednej opcji. W aplikacji jest to wybór między gramami i uncjami. | [SettingsScreen.kt:46](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L46) |
| 80 | `SegmentedButton` | Tworzy pojedynczy segment. Wariant dla gramów jest zaznaczony przy wyłączonych uncjach, a jego naciśnięcie wywołuje setUseOunces(false). | [SettingsScreen.kt:47](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L47) |
| 81 | `SegmentedButtonDefaults.itemShape(0, 2)` | Dobiera narożniki segmentu na podstawie indeksu i liczby pozycji. Pierwszy z dwóch przycisków ma zaokrągloną zewnętrzną krawędź. | [SettingsScreen.kt:48](app/src/main/java/com/example/kalorie/SettingsScreen.kt#L48) |
| 82 | `LinearProgressIndicator(progress = ...)` | Wariant z określonym postępem. Otrzymuje ułamek między 0 a 1 i pokazuje, jaka część celu kalorii została osiągnięta. | [MainActivity.kt:250](app/src/main/java/com/example/kalorie/MainActivity.kt#L250) |
| 83 | `LinearProgressIndicator()` | Wariant bez wartości postępu. Sygnalizuje oczekiwanie na pierwszy odczyt bazy lub na zakończenie wyszukiwania online. | [ProductSearch.kt:86](app/src/main/java/com/example/kalorie/ProductSearch.kt#L86) |
| 84 | `CircularProgressIndicator()` | Wyświetla animowany wskaźnik oczekiwania. Pojawia się przy przełączaniu profilu, zanim aplikacja pokaże jego widok. | [MainActivity.kt:81](app/src/main/java/com/example/kalorie/MainActivity.kt#L81) |

#### 5. AndroidX Lifecycle i uprawnienia

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 85 | `ViewModel` | Klasa bazowa przechowująca stan powiązany z właścicielem modelu. Pozwala zachować stan logowania podczas odtworzenia aktywności po zmianie konfiguracji. | [AuthViewModel.kt:10](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L10) |
| 86 | `AndroidViewModel(application)` | Odmiana modelu widoku z dostępem do obiektu Application. AppViewModel używa go do uzyskania instancji bazy Room. | [AppViewModel.kt:16](app/src/main/java/com/example/kalorie/AppViewModel.kt#L16) |
| 87 | `onCleared()` | Metoda cyklu życia modelu. Przy jego zwalnianiu AuthViewModel odłącza obserwatora Firebase i wywołuje metodę klasy bazowej. | [AuthViewModel.kt:77](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L77) |
| 88 | `LocalContext.current` | Właściwość udostępniająca kontekst Androida w bieżącym miejscu kompozycji. Karta pobiera przez niego usługę czujników i sprawdza uprawnienie. | [StepCounter.kt:36](app/src/main/java/com/example/kalorie/StepCounter.kt#L36) |
| 89 | `LocalLifecycleOwner.current` | Udostępnia właściciela cyklu życia. Z jego właściwości lifecycle karta odczytuje zdarzenia wznowienia i wstrzymania. | [StepCounter.kt:37](app/src/main/java/com/example/kalorie/StepCounter.kt#L37) |
| 90 | `LifecycleEventObserver` | Tworzy obserwatora zdarzeń cyklu życia. W reakcji na ON_RESUME kod sprawdza dostęp do sensora, a przy ON_PAUSE zatrzymuje pomiar. | [StepCounter.kt:66](app/src/main/java/com/example/kalorie/StepCounter.kt#L66) |
| 91 | `addObserver(observer)` | Rejestruje obserwatora w cyklu życia. Od tego momentu może on reagować na zmiany stanu aktywności. | [StepCounter.kt:97](app/src/main/java/com/example/kalorie/StepCounter.kt#L97) |
| 92 | `removeObserver(observer)` | Usuwa obserwatora przy kończeniu efektu. W tym samym bloku aplikacja osobno zatrzymuje odbiór zdarzeń czujnika. | [StepCounter.kt:99](app/src/main/java/com/example/kalorie/StepCounter.kt#L99) |
| 93 | `ActivityResultContracts.RequestPermission()` | Tworzy kontrakt dla pojedynczego uprawnienia. Przyjmuje jego nazwę i zwraca wartość logiczną informującą o przyznaniu dostępu. | [StepCounter.kt:55](app/src/main/java/com/example/kalorie/StepCounter.kt#L55) |
| 94 | `rememberLauncherForActivityResult(...)` | Rejestruje w Compose mechanizm uruchamiania prośby i odbioru wyniku. Odpowiedź aktualizuje zmienne allowed i denied. | [StepCounter.kt:55](app/src/main/java/com/example/kalorie/StepCounter.kt#L55) |
| 95 | `request.launch(...)` | Uruchamia systemową prośbę o dostęp do rozpoznawania aktywności. Jest to metoda mechanizmu uprawnień AndroidX. Uruchamianie korutyn opisano poniżej. | [StepCounter.kt:112](app/src/main/java/com/example/kalorie/StepCounter.kt#L112) |

#### 6. Korutyny, zadania i anulowanie

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 96 | `suspend` | Modyfikator funkcji Kotlin. Pozwala zawiesić wykonanie saveMeal podczas oczekiwania na Room. Samo oznaczenie suspend nie przenosi pracy na inny wątek. | [AppViewModel.kt:40](app/src/main/java/com/example/kalorie/AppViewModel.kt#L40) |
| 97 | `viewModelScope` | Właściwość udostępniająca zakres korutyn modelu. Zwolnienie modelu anuluje związane z nim zadania. Wyszukiwarka dodatkowo anuluje zadanie po zmianie tekstu. | [NutritionViewModel.kt:42](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L42) |
| 98 | `viewModelScope.launch` | Uruchamia korutynę w zakresie modelu i zwraca Job. Wyszukiwarka zapisuje go w searchJob, aby móc przerwać ładowanie poprzedniej frazy. | [NutritionViewModel.kt:42](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L42) |
| 99 | `rememberCoroutineScope()` | Zwraca zakres korutyn związany z fragmentem kompozycji. Formularz zachowuje go między odświeżeniami. Opuszczenie formularza anuluje zadania tego zakresu. | [MainActivity.kt:466](app/src/main/java/com/example/kalorie/MainActivity.kt#L466) |
| 100 | `scope.launch` | Rozpoczyna zadanie po naciśnięciu przycisku zapisu. Czeka na wynik saveMeal i decyduje o powrocie na pulpit albo pokazaniu błędu. | [MainActivity.kt:629](app/src/main/java/com/example/kalorie/MainActivity.kt#L629) |
| 101 | `withContext(...)` | Wykonuje blok w podanym kontekście i zwraca jego wynik do wywołującej korutyny. Tutaj blok pobiera i przetwarza stronę produktów. | [NutritionRepository.kt:18](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L18) |
| 102 | `Dispatchers.IO` | Dyspozytor przeznaczony do blokujących operacji wejścia i wyjścia. Repozytorium wykonuje na nim połączenie HTTP poza wątkiem interfejsu. | [NutritionRepository.kt:18](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L18) |
| 103 | `Job` | Uchwyt zadania korutyny. Zmienna searchJob jest początkowo pusta, a po uruchomieniu wyszukiwania wskazuje zadanie pobierające stronę. | [NutritionViewModel.kt:19](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L19) |
| 104 | `cancel()` | Zgłasza anulowanie poprzedniego zadania. Przerywa oczekiwanie w delay. Trwający blokujący odczyt HTTP może zakończyć się później. | [NutritionViewModel.kt:25](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L25) |
| 105 | `delay(800)` | Zawiesza korutynę na 800 ms bez blokowania wątku. Jeśli w tym czasie użytkownik zmieni frazę, poprzednie zadanie zostanie anulowane przed wysłaniem zapytania. | [NutritionViewModel.kt:43](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L43) |
| 106 | `delay(attempt * 1000L)` | Przed ponowieniem nieudanego żądania czeka odpowiednio 1, 2 lub 3 sekundy. Czas wynika z numeru zakończonej próby. | [NutritionRepository.kt:148](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L148) |
| 107 | `coroutineContext.ensureActive()` | Przed kolejną próbą sprawdza, czy korutyna nadal jest aktywna. Przy anulowaniu zgłasza CancellationException i nie rozpoczyna kolejnego połączenia. | [NutritionRepository.kt:36](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L36) |
| 108 | `ensureActive()` | Sprawdza aktywność zadania po pobraniu danych. Analogiczne sprawdzenie występuje w obsłudze błędu. Chroni stan ekranu przed opublikowaniem wyniku anulowanego wyszukiwania. | [NutritionViewModel.kt:46](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L46) |
| 109 | `CancellationException` | Wyjątek sygnalizujący anulowanie korutyny. Model przekazuje go dalej, aby zmiana wyszukiwanej nazwy nie wyświetlała błędu sieciowego. | [NutritionViewModel.kt:48](app/src/main/java/com/example/kalorie/NutritionViewModel.kt#L48) |

#### 7. Strumienie danych i współdzielenie stanu

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 110 | `Flow<List<MealEntity>>` | Typ strumienia zwracanego przez Room. Podczas obserwacji dostarcza listę posiłków i kolejne wyniki zapytania po zmianach w tabeli. | [MealDao.kt:17](app/src/main/java/com/example/kalorie/MealDao.kt#L17) |
| 111 | `MutableStateFlow("local")` | Tworzy strumień stanu z wartością początkową local. Model może zastąpić ją identyfikatorem użytkownika Firebase. | [AppViewModel.kt:22](app/src/main/java/com/example/kalorie/AppViewModel.kt#L22) |
| 112 | `StateFlow<String>` | Interfejs udostępniający bieżącą wartość i jej zmiany do odczytu. Widok korzysta z userId bez bezpośredniego zapisywania do prywatnego strumienia. | [AppViewModel.kt:23](app/src/main/java/com/example/kalorie/AppViewModel.kt#L23) |
| 113 | `value` | Właściwość stanu. Przypisanie zmienia bieżący identyfikator. Ustawienie wartości równej poprzedniej nie powoduje kolejnej emisji StateFlow. | [AppViewModel.kt:35](app/src/main/java/com/example/kalorie/AppViewModel.kt#L35) |
| 114 | `@OptIn(ExperimentalCoroutinesApi::class)` | Adnotacja oznaczająca świadome użycie eksperymentalnego API korutyn w deklaracji strumienia meals. | [AppViewModel.kt:25](app/src/main/java/com/example/kalorie/AppViewModel.kt#L25) |
| 115 | `flatMapLatest` | Dla identyfikatora profilu rozpoczyna obserwację odpowiedniego zapytania Room. Po zmianie identyfikatora anuluje zbieranie poprzedniego strumienia i przełącza się na nowy. | [AppViewModel.kt:26](app/src/main/java/com/example/kalorie/AppViewModel.kt#L26) |
| 116 | `stateIn(...)` | Przekształca strumień w jeden współdzielony StateFlow. Pulpit i historia odczytują jego ostatni wynik. Przed pierwszym odczytem wartością początkową jest pusta lista. | [AppViewModel.kt:28](app/src/main/java/com/example/kalorie/AppViewModel.kt#L28) |
| 117 | `SharingStarted.WhileSubscribed(5000)` | Uruchamia zbieranie danych po pojawieniu się odbiorcy i zatrzymuje je 5 sekund po odejściu ostatniego. Ten czas dotyczy obserwacji źródła, a nie usuwania zapamiętanego wyniku. | [AppViewModel.kt:30](app/src/main/java/com/example/kalorie/AppViewModel.kt#L30) |

#### 8. AndroidX Room, SQLite i dostęp z wielu wątków

| Lp. | Element | Jak działa w aplikacji | Przykład w kodzie |
|---:|---|---|---|
| 118 | `@Database` | Adnotacja deklarująca encje i numer wersji schematu. W wersji 2 Room zarządza tabelami posiłków i zapisanych produktów. | [KalorieDatabase.kt:9](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L9) |
| 119 | `RoomDatabase` | Klasa bazowa lokalnej bazy danych. Na podstawie deklaracji KalorieDatabase procesor Room generuje implementację udostępniającą DAO. | [KalorieDatabase.kt:14](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L14) |
| 120 | `@Volatile` | Adnotacja JVM zapewniająca widoczność zmian pola INSTANCE między wątkami. Dzięki temu wątek odczytujący pole widzi opublikowaną instancję bazy. | [KalorieDatabase.kt:19](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L19) |
| 121 | `synchronized(this)` | Pozwala jednemu wątkowi naraz wykonać blok inicjalizacji. Ponowne sprawdzenie INSTANCE wewnątrz bloku zapobiega utworzeniu drugiej instancji. | [KalorieDatabase.kt:23](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L23) |
| 122 | `Room.databaseBuilder(...)` | Przygotowuje konfigurację trwałej bazy. Otrzymuje kontekst aplikacji, klasę KalorieDatabase i nazwę pliku kalorie_database. | [KalorieDatabase.kt:24](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L24) |
| 123 | `addMigrations(migration1To2)` | Rejestruje sposób przejścia ze schematu 1 do 2. Room może go użyć przy otwieraniu istniejącej bazy. | [KalorieDatabase.kt:28](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L28) |
| 124 | `build()` | Tworzy instancję bazy z przygotowanej konfiguracji. Aplikacja zachowuje ją w polu INSTANCE do kolejnych wywołań. | [KalorieDatabase.kt:28](app/src/main/java/com/example/kalorie/KalorieDatabase.kt#L28) |
| 125 | `@Entity` | Oznacza klasę reprezentującą wiersz tabeli. MealEntity odpowiada tabeli meals. | [MealEntity.kt:6](app/src/main/java/com/example/kalorie/MealEntity.kt#L6) |
| 126 | `@PrimaryKey` | Wskazuje pole jednoznacznie identyfikujące wiersz. W tabeli posiłków jest nim id. Dla produktów klucz złożony zadeklarowano w parametrach Entity. | [MealEntity.kt:8](app/src/main/java/com/example/kalorie/MealEntity.kt#L8) |
| 127 | `@Embedded` | Włącza pola zagnieżdżonego obiektu Nutrition do tabeli produktów. Kalorie i składniki odżywcze są przechowywane w osobnych kolumnach. | [SavedProduct.kt:15](app/src/main/java/com/example/kalorie/SavedProduct.kt#L15) |
| 128 | `@Dao` | Oznacza interfejs operacji na bazie danych. Room generuje implementacje zadeklarowanych w nim metod dostępu do danych. | [MealDao.kt:10](app/src/main/java/com/example/kalorie/MealDao.kt#L10) |
| 129 | `@Query` | Wiąże metodę z instrukcją SQL. Zapytanie o posiłki wykorzystuje parametr userId do filtrowania i createdAt do sortowania. | [MealDao.kt:13](app/src/main/java/com/example/kalorie/MealDao.kt#L13) |
| 130 | `@Insert` | Zleca Room wygenerowanie operacji wstawienia. Przy zapisie aplikacja przekazuje pojedynczy posiłek lub listę produktów. | [MealDao.kt:19](app/src/main/java/com/example/kalorie/MealDao.kt#L19) |
| 131 | `OnConflictStrategy.REPLACE` | Stała określająca reakcję na konflikt klucza. Przy ponownym użyciu produktu zapis zastępuje poprzedni rekord tego samego użytkownika i kodu. | [MealDao.kt:25](app/src/main/java/com/example/kalorie/MealDao.kt#L25) |
| 132 | `@Transaction` | Łączy zapis posiłku i składników w jedną transakcję. Jeśli zapis produktów zakończy się wyjątkiem, zmiany posiłku zostaną wycofane. | [MealDao.kt:28](app/src/main/java/com/example/kalorie/MealDao.kt#L28) |
| 133 | `Migration(1, 2)` | Określa początkową i docelową wersję schematu. Obiekt migration1To2 zawiera kod dostosowujący istniejącą bazę do wersji 2. | [SavedProduct.kt:27](app/src/main/java/com/example/kalorie/SavedProduct.kt#L27) |
| 134 | `migrate(db)` | Metoda nadpisana w projekcie. Room wywołuje ją podczas aktualizacji bazy, aby utworzyć tabelę produktów i odtworzyć jej zawartość ze składników posiłków. | [SavedProduct.kt:28](app/src/main/java/com/example/kalorie/SavedProduct.kt#L28) |
| 135 | `execSQL(sql)` | Wykonuje polecenie SQL bez zwracania listy rekordów. W migracji tworzy tabelę saved_products z kluczem złożonym z userId i code. | [SavedProduct.kt:29](app/src/main/java/com/example/kalorie/SavedProduct.kt#L29) |
| 136 | `query(sql)` | Wykonuje zapytanie odczytujące i zwraca kursor. Migracja odczytuje identyfikator właściciela, czas posiłku i składniki w kolejności od najstarszego wpisu. | [SavedProduct.kt:37](app/src/main/java/com/example/kalorie/SavedProduct.kt#L37) |
| 137 | `execSQL(sql, bindArgs)` | Wariant z parametrami przypisuje wartości do znaków zapytania w instrukcji SQL. Migracja wstawia lub zastępuje produkt odczytany ze składników. | [SavedProduct.kt:50](app/src/main/java/com/example/kalorie/SavedProduct.kt#L50) |

**Jak te elementy współpracują podczas wyszukiwania produktu**

1. Użytkownik wpisuje „ryż”. Pole `OutlinedTextField` przekazuje tekst przez `onValueChange`. Zmiana stanu `query` powoduje ponowne obliczenie dopasowań lokalnych.
2. Przy aktywnej sieci `DisposableEffect` uruchamia wyszukiwanie. Model tworzy zadanie przez `viewModelScope.launch` i czeka 800 ms. Dopisanie kolejnej litery w tym czasie anuluje oczekujące zadanie.
3. Po przerwie w pisaniu repozytorium wykonuje żądanie w `withContext(Dispatchers.IO)`. W tym czasie użytkownik może wybrać produkt lokalny.
4. Po powrocie odpowiedzi `ensureActive()` sprawdza aktualność zadania. Model publikuje wynik, a `LazyColumn` wyświetla połączoną listę bez powtarzania kodów.
5. Utrata połączenia zmienia stan sieci. Poprzedni efekt wykonuje `onDispose`, a wyszukiwarka pozostawia na liście tylko pasujące produkty z Room.

### Dane, sieć i platforma Android

| Element | Zastosowanie i miejsce |
|---|---|
| `getSharedPreferences`, `getInt`, `getBoolean`, `edit`, `putInt`, `putBoolean`, `apply` | Otwierają ustawienia, odczytują wartości i zatwierdzają zmiany z asynchronicznym zapisem na dysk. [KaloriePreferences.kt:14](app/src/main/java/com/example/kalorie/KaloriePreferences.kt#L14). |
| `FirebaseAuth.getInstance`, `addAuthStateListener`, `removeAuthStateListener` | Zapewniają dostęp do sesji i zarządzają obserwatorem konta. [AuthViewModel.kt:10](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L10), [AuthViewModel.kt:77](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L77). |
| `signInWithEmailAndPassword`, `createUserWithEmailAndPassword`, `addOnCompleteListener`, `signOut` | Logują, rejestrują, obsługują zakończenie zadania i wylogowują. [AuthViewModel.kt:32](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L32), [AuthViewModel.kt:52](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L52), [AuthViewModel.kt:73](app/src/main/java/com/example/kalorie/AuthViewModel.kt#L73). |
| `URLEncoder.encode`, `URL.openConnection`, `setRequestProperty`, `bufferedReader`, `readText`, `disconnect` | Kodują frazę, otwierają połączenie, ustawiają nagłówki, odczytują treść i zwalniają połączenie w bloku `finally`. [NutritionRepository.kt:17](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L17). |
| `JSONObject`, `JSONArray`, `put`, `getJSONArray`, `optJSONObject`, `optString`, `optDouble` | Tworzą i odczytują JSON. Metody `opt…` umożliwiają obsługę nieobecnych pól. [NutritionRepository.kt:17](app/src/main/java/com/example/kalorie/NutritionRepository.kt#L17), [MealMapper.kt:7](app/src/main/java/com/example/kalorie/MealMapper.kt#L7), [SavedProduct.kt:28](app/src/main/java/com/example/kalorie/SavedProduct.kt#L28). |
| `Calendar.getInstance`, `set`, `add`, `System.currentTimeMillis`, `SimpleDateFormat.format`, `UUID.randomUUID` | Wyznaczają granice dnia, zapisują czas, formatują datę i nadają identyfikatory. [MainActivity.kt:211](app/src/main/java/com/example/kalorie/MainActivity.kt#L211), [MainActivity.kt:615](app/src/main/java/com/example/kalorie/MainActivity.kt#L615), [MealDetailsScreen.kt:17](app/src/main/java/com/example/kalorie/MealDetailsScreen.kt#L17). |
| `getSystemService`, `getDefaultSensor`, `checkSelfPermission`, `rememberLauncherForActivityResult`, `launch` | Wyszukują dostępny czujnik, sprawdzają zgodę i wyświetlają systemowe pytanie. [StepCounter.kt:35](app/src/main/java/com/example/kalorie/StepCounter.kt#L35). |
| `DisposableEffect`, `LifecycleEventObserver`, `registerListener`, `unregisterListener`, `onDispose` | Łączą pracę odbiorcy z cyklem życia pulpitu. Zapobiegają kontynuowaniu pomiaru po zamknięciu karty. [StepCounter.kt:62](app/src/main/java/com/example/kalorie/StepCounter.kt#L62). |

<a id="pliki"></a>
## 5. Konfiguracja, zasoby i pozostałe pliki

### Budowanie projektu

| Plik | Za co odpowiada i gdzie jest używany |
|---|---|
| [settings.gradle.kts](settings.gradle.kts) | Nadaje projektowi nazwę Kalorie, dołącza moduł app, ustala repozytoria zależności i narzędzie do rozwiązywania wersji JDK. |
| [build.gradle.kts](build.gradle.kts) | Deklaruje dostępne wtyczki projektu. Moduł aplikacji aktywuje je u siebie. |
| [app/build.gradle.kts](app/build.gradle.kts) | Definiuje identyfikator, SDK, wariant release, Compose, konfigurację testów i zależności, w tym procesor Room. |
| [gradle/libs.versions.toml](gradle/libs.versions.toml) | Przechowuje wersje i aliasy bibliotek oraz wtyczek używanych w skryptach Gradle. |
| [gradle.properties](gradle.properties) | Ustawia m.in. pamięć JVM, UTF-8, pamięć podręczną konfiguracji i styl Kotlin. |
| [gradle/gradle-daemon-jvm.properties](gradle/gradle-daemon-jvm.properties) | Określa JDK 25 dla procesu Gradle i adresy pobrania środowisk dla różnych platform. |
| [gradlew](gradlew) | Uruchamia Gradle Wrapper w powłoce systemów Linux i macOS. |
| [gradlew.bat](gradlew.bat) | Uruchamia Gradle Wrapper w systemie Windows. Używany w poleceniach w rozdziale 6. |
| [gradle/wrapper/gradle-wrapper.jar](gradle/wrapper/gradle-wrapper.jar) | Kod startowy Wrappera uruchamiany przez oba skrypty. |
| [gradle/wrapper/gradle-wrapper.properties](gradle/wrapper/gradle-wrapper.properties) | Wskazuje dystrybucję Gradle 9.6.0, sumę kontrolną i ustawienia pobierania. |
| [local.properties](local.properties) | Zawiera lokalną ścieżkę Android SDK dla bieżącego komputera. Każde stanowisko może mieć inną ścieżkę. |
| [.gitignore](.gitignore) | Wskazuje pliki lokalne, dane IDE i wyniki kompilacji do pominięcia przez Git. |
| [app/.gitignore](app/.gitignore) | Wyłącza katalog build modułu aplikacji z wersjonowania. |
| [app/google-services.json](app/google-services.json) | Konfiguracja projektu Firebase dla wtyczki Google Services. Wtyczka przetwarza ją podczas budowania aplikacji. |
| [app/src/main/AndroidManifest.xml](app/src/main/AndroidManifest.xml) | Rejestruje MainActivity jako ekran startowy, uprawnienia INTERNET, ACCESS_NETWORK_STATE i ACTIVITY_RECOGNITION, opcjonalne czujniki, ikony, motyw i reguły kopii zapasowej. |
| [app/src/main/keepRules/rules.keep](app/src/main/keepRules/rules.keep) | Miejsce na reguły zachowania kodu przy optymalizacji R8. Plik zawiera obecnie komentarze. |
| [app/src/main/java/com/example/kalorie.zip](app/src/main/java/com/example/kalorie.zip) | Archiwum znajdujące się obok pakietu źródłowego. Skrypty projektu nie odwołują się do niego. Aktywny kod znajduje się w plikach Kotlin. |
| [ROZLICZENIE.md](ROZLICZENIE.md) | Scenariusz prezentacji na urządzeniu, powiązanie z wymaganiami i próba ponownego użycia produktów offline. |
| [DOKUMENTACJA.md](DOKUMENTACJA.md) | Niniejszy opis techniczny i indeks źródeł. |

### Zasoby Androida

Ścieżki w tej tabeli są względne wobec [app/src/main/res/](app/src/main/res/).

| Plik | Zastosowanie |
|---|---|
| [drawable/ic_launcher_background.xml](app/src/main/res/drawable/ic_launcher_background.xml) | Wektor tła ikon adaptacyjnych. |
| [drawable/ic_launcher_foreground.xml](app/src/main/res/drawable/ic_launcher_foreground.xml) | Wektor pierwszego planu i warstwy monochromatycznej ikon adaptacyjnych. |
| [mipmap-anydpi/ic_launcher.xml](app/src/main/res/mipmap-anydpi/ic_launcher.xml) | Ikona standardowa programu uruchamiającego. Łączy warstwy tła, pierwszego planu i monochromatyczną. |
| [mipmap-anydpi/ic_launcher_round.xml](app/src/main/res/mipmap-anydpi/ic_launcher_round.xml) | Ikona okrągła programu uruchamiającego. Łączy warstwy tła, pierwszego planu i monochromatyczną. |
| [mipmap-hdpi/ic_launcher.webp](app/src/main/res/mipmap-hdpi/ic_launcher.webp) | Ikona standardowa programu uruchamiającego. Android wybiera ten wariant dla gęstości hdpi. |
| [mipmap-hdpi/ic_launcher_round.webp](app/src/main/res/mipmap-hdpi/ic_launcher_round.webp) | Ikona okrągła programu uruchamiającego. Android wybiera ten wariant dla gęstości hdpi. |
| [mipmap-mdpi/ic_launcher.webp](app/src/main/res/mipmap-mdpi/ic_launcher.webp) | Ikona standardowa programu uruchamiającego. Android wybiera ten wariant dla gęstości mdpi. |
| [mipmap-mdpi/ic_launcher_round.webp](app/src/main/res/mipmap-mdpi/ic_launcher_round.webp) | Ikona okrągła programu uruchamiającego. Android wybiera ten wariant dla gęstości mdpi. |
| [mipmap-xhdpi/ic_launcher.webp](app/src/main/res/mipmap-xhdpi/ic_launcher.webp) | Ikona standardowa programu uruchamiającego. Android wybiera ten wariant dla gęstości xhdpi. |
| [mipmap-xhdpi/ic_launcher_round.webp](app/src/main/res/mipmap-xhdpi/ic_launcher_round.webp) | Ikona okrągła programu uruchamiającego. Android wybiera ten wariant dla gęstości xhdpi. |
| [mipmap-xxhdpi/ic_launcher.webp](app/src/main/res/mipmap-xxhdpi/ic_launcher.webp) | Ikona standardowa programu uruchamiającego. Android wybiera ten wariant dla gęstości xxhdpi. |
| [mipmap-xxhdpi/ic_launcher_round.webp](app/src/main/res/mipmap-xxhdpi/ic_launcher_round.webp) | Ikona okrągła programu uruchamiającego. Android wybiera ten wariant dla gęstości xxhdpi. |
| [mipmap-xxxhdpi/ic_launcher.webp](app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp) | Ikona standardowa programu uruchamiającego. Android wybiera ten wariant dla gęstości xxxhdpi. |
| [mipmap-xxxhdpi/ic_launcher_round.webp](app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp) | Ikona okrągła programu uruchamiającego. Android wybiera ten wariant dla gęstości xxxhdpi. |
| [values/colors.xml](app/src/main/res/values/colors.xml) | Zestaw kolorów XML z szablonu. Aktywny zielony kolor Compose ustala MainActivity. |
| [values/strings.xml](app/src/main/res/values/strings.xml) | Nazwa aplikacji wyświetlana przez system z zasobu app_name w manifeście. Większość tekstów ekranów zapisano w kodzie Kotlin. |
| [values/themes.xml](app/src/main/res/values/themes.xml) | Systemowy motyw Theme.Kalorie bez paska akcji, przypisany w manifeście aplikacji i aktywności. |
| [xml/backup_rules.xml](app/src/main/res/xml/backup_rules.xml) | Ustawienie fullBackupContent w manifeście. Przykładowe reguły włączenia i wyłączenia danych są zakomentowane. |
| [xml/data_extraction_rules.xml](app/src/main/res/xml/data_extraction_rules.xml) | Ustawienie dataExtractionRules dla kopii i transferu danych. Brak własnych aktywnych wykluczeń. |

Katalogi `.idea`, `.gradle` i `.kotlin` zawierają dane środowiska lub narzędzi. Katalogi `build` oraz `app/build` zawierają wyniki pracy narzędzi, w tym wygenerowane `KalorieDatabase_Impl.kt` i `MealDao_Impl.kt`. Ich źródłem są adnotacje Room. Dokument opisuje pliki projektu, bez indywidualnego katalogowania pamięci podręcznych i wyników kompilacji.

<a id="testy"></a>
## 6. Testy i uruchomienie

| Plik testowy | Co sprawdza |
|---|---|
| [MassUnitTest.kt](app/src/test/java/com/example/kalorie/MassUnitTest.kt) | `targetsAndProgressUseSameUnit` sprawdza jednostki pulpitu, `goalsAcceptDecimalsWithoutRoundingUnchangedValues` edycję i precyzję celów, a `ounceLabelRoundTrip` przeliczenie ręcznie wpisanych wartości na porcję. |
| [HistoryCalendarTest.kt](app/src/test/java/com/example/kalorie/HistoryCalendarTest.kt) | `leapMonthAndMondayStart` sprawdza luty i początek tygodnia, `sixWeekMonth` sześć wierszy kalendarza, a `localMidnightAndDaylightSaving` rozdział profili i dat przy zmianie czasu. |
| [MotionStepDetectorTest.kt](app/src/test/java/com/example/kalorie/MotionStepDetectorTest.kt) | `stationaryAndRotation` sprawdza brak kroków przy stałej długości wektora. `walkingWithRepeatedPeaks` sprawdza odrzucanie powtórnych impulsów. |
| [OfflineAndSensorTest.kt:7](app/src/test/java/com/example/kalorie/OfflineAndSensorTest.kt#L7) | `counterUsesDeltasAndHandlesReset` sprawdza serię odczytów i reset licznika. `manualValuesScaleToPortion` (12) weryfikuje przecinek, puste pole oraz przeliczenie na 150 g. `invalidLabelIsRejected` (18) sprawdza błędne wartości i przekroczenia zakresu. |
| [SavedProductTest.kt:10](app/src/test/java/com/example/kalorie/SavedProductTest.kt#L10) | `productRetainsLabelAndCanBeRescaled` sprawdza profil, datę, odtworzenie produktu i nową porcję. `localFilterMatchesPolishNamesAndPreservesOrder` (18) sprawdza polskie litery, spacje, kolejność i brak wyników. |
| [ProductSearchTest.kt](app/src/test/java/com/example/kalorie/ProductSearchTest.kt) | `offlineHidesRemoteResultsAndFiltersByName` sprawdza tryb offline, `onlineMergesResultsAndKeepsSavedVersion` łączenie list, `emptySearchShowsOnlySavedProducts` pustą frazę, a `pagesPreserveOrderAndStopAtLastResult` kolejność i koniec wyników. |
| [ExampleUnitTest.kt:14](app/src/test/java/com/example/kalorie/ExampleUnitTest.kt#L14) | `addition_isCorrect` sprawdza działanie 2 + 2. To przykładowy test środowiska JUnit. |
| [ExampleInstrumentedTest.kt:19](app/src/androidTest/java/com/example/kalorie/ExampleInstrumentedTest.kt#L19) | `useAppContext` pobiera kontekst na Androidzie i sprawdza identyfikator pakietu. Wymaga emulatora lub urządzenia. |

Testy korzystają z adnotacji `@Test` oraz asercji JUnit. `assertEquals` porównuje wynik z oczekiwanym, `assertNull` sprawdza odrzucenie danych, a `assertTrue` potwierdza warunek. Test urządzeniowy używa `AndroidJUnit4` i `InstrumentationRegistry.getInstrumentation()`.

### Polecenia PowerShell

W katalogu głównym projektu z dostępnym SDK Androida można zbudować pakiet debug i uruchomić testy JVM jednym poleceniem.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

Pakiet powstaje w `app/build/outputs/apk/debug/app-debug.apk`. Raport testów znajduje się w `app/build/reports/tests/testDebugUnitTest/index.html`. Przy podłączonym urządzeniu lub uruchomionym emulatorze test instrumentacyjny uruchamia się oddzielnie.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

**Zakres potwierdzenia.** Ostatnia kompilacja wersji z przeliczaniem jednostek zakończyła się powodzeniem. Przeszło 18 testów JVM, w tym 17 dotyczących logiki aplikacji. Osobno sprawdzono w SQLite zgodność kolumn nowej tabeli ze schematem Room i zachowanie klucza złożonego. Pełna migracja na Androidzie, fizyczne czujniki, uwierzytelnianie i rzeczywiste odpowiedzi API wymagają próby na urządzeniu. [Scenariusz prezentacji](ROZLICZENIE.md) opisuje kolejne kroki.
