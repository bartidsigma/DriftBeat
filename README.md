# DriftBeat v1.1.0

Aplikacja na Androida: gdy telefon połączy się z Bluetooth samochodu, sama uruchamia **Spotify** i **Drift** (własna nakładka na Spotify, repo [bartidsigma/drift](https://github.com/bartidsigma/drift)). Zbudowana na bazie Jeep Auto Launcher, bez nawigacji i Yanosika.

## Funkcje

- **Start po połączeniu z autem.** Spotify rusza pierwszy (muzyka gra w tle), po chwili Drift wskakuje na pierwszy plan. Samochód zgłasza kilka połączeń naraz, więc start następuje najwyżej raz na minutę.
- **Play w Spotify (eksperymentalne).** Po uruchomieniu wysyła polecenie „odtwarzaj”.
- **Automatyczne wykrycie Drifta.** Aplikacja szuka pakietu `com.skin.widgets`, a gdy go nie ma, aplikacji z „drift” w nazwie. Możesz też wskazać dowolną inną ręcznie.
- **Zamknięcie Drifta po wyjściu z auta (domyślnie wyłączone, bo gasi jego widgety).** Najpierw prosi system o ubicie procesów w tle, potem (przy włączonych ułatwieniach dostępu) klika „Wymuś zatrzymanie” w Ustawieniach. Powrót do auta odwołuje zamknięcie.
- **Praca przy wyłączonym ekranie.** Na czas startu krótko trzyma procesor na chodzie i opcjonalnie wybudza ekran na kilka sekund.
- **Diagnostyka.** W sekcji „Samochód” widać ostatnie zdarzenie Bluetooth. Przyciski w sekcji „Test” uruchamiają i zatrzymują wszystko bez wsiadania do auta.

## Instalacja

Pobierz najnowszy `.apk` z zakładki **Releases** i zainstaluj. Kolejne wersje instalują się jako zwykła aktualizacja.

## Konfiguracja

1. W sekcji „Uprawnienia” przy każdej pozycji z bursztynową kropką dotknij „Przyznaj”.
2. W sekcji „Samochód” wybierz swoje auto z listy sparowanych urządzeń.
3. W sekcji „Po połączeniu” sprawdź, czy wykryto Drifta. Jeśli nie, wybierz go ręcznie.
4. Upewnij się, że przełącznik „Automatyka” jest włączony i dotknij „Uruchom teraz”, żeby przetestować.

Na Androidzie 13+ opcja ułatwień dostępu może być wyszarzona: Ustawienia → Aplikacje → DriftBeat → ⋮ → „Zezwól na ustawienia z ograniczeniami”. Na Oppo / ColorOS włącz autostart i ustaw baterię na „Bez ograniczeń”.

## Bateria i prywatność

Brak usługi w tle i odpytywania: system budzi aplikację tylko przy połączeniu i rozłączeniu Bluetooth, na kilka sekund. Aplikacja nie ma uprawnienia INTERNET. Serwis ułatwień dostępu słucha wyłącznie okien Ustawień i tylko wtedy, gdy czeka zadanie zamknięcia Drifta. Widoczność aplikacji ograniczona jest do tych z ikoną w launcherze (bez QUERY_ALL_PACKAGES).

## Dla programistów

Kotlin, bez zewnętrznych bibliotek, minSdk 29, targetSdk 35. Budowanie w GitHub Actions, podpisany `.apk` trafia do Releases.
