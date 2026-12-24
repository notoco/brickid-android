# Wspólny styl wizualny moich aplikacji (BrickID, Przepisnik, Memiarnia, przełącznik sieci, Tailscale)

Cel: każda z tych aplikacji ma wyglądać, jakby wyszła "z jednej fabryki" — ten sam
akcent, te same kształty, te same ikony, ten sam styl list. Nie chodzi o
identyczny kod (część apek to natywny Kotlin/Compose, część to WebView +
HTML/CSS/JS) — chodzi o te same *wartości* (kolory, promienie, ikony),
wyrażone w sposobie natywnym dla danego stosu.

Jeśli pracujesz nad jedną z tych aplikacji w osobnej sesji: wklej ten plik do
repo (np. jako `DESIGN.md`) i trzymaj się go przy każdej zmianie UI, chyba że
użytkownik wyraźnie powie inaczej dla tej jednej rzeczy.

## Paleta kolorów

Stonowana zieleń zamiast nasyconego "brandowego" koloru — łagodniejsza dla oczu
na wielu wypełnionych przyciskach.

| Rola | Jasny motyw | Ciemny motyw |
|---|---|---|
| tło (background) | `#F2F6F0` | `#000000` (prawdziwa czerń — AMOLED) |
| powierzchnia / kafelek (surface) | `#FFFFFF` | `#121A14` |
| tekst główny (ink) | `#18211B` | `#E9EFE8` |
| tekst drugorzędny (soft) | `#58655C` | `#9EADA1` |
| linia / obramowanie (outline) | `#E1E8DF` | `#29332B` |
| akcent (primary) | `#2F7040` | `#A4DC9F` |
| akcent na białym/czarnym (onPrimary) | `#FFFFFF` | `#10240F` |
| tło "na akcencie" / chip aktywny (primaryContainer) | `#D8ECD6` | `#24402C` |

Dark mode musi dawać realną czerń (`#000000`) tła, nie zwykły ciemny szary —
po to jest "AMOLED": oszczędza baterię na ekranach OLED i daje mocny kontrast.
Powierzchnia kafelków jest celowo odrobinę jaśniejsza od tła, inaczej kafelki
znikają na czarnym.

Motyw: zawsze 3 opcje w Ustawieniach — systemowy / jasny / ciemny, nigdy tylko
jedna wymuszona wersja.

## Kształty

Dużo bardziej zaokrąglone niż domyślne Material/Bootstrap — kafelki i karty
~20px promienia, duże elementy (arkusze, większe karty) ~24–28px, małe
(chipy, pola) ~14px. Przyciski główne: w pełni zaokrąglone "pigułki".

## Ikony

Wyłącznie **Tabler Icons** (MIT, https://tabler-icons.io) — zestaw konturowy
(stroke, nie wypełniony), żeby wszystkie apki miały ten sam język ikon.
- Natywny Kotlin/Compose: `br.com.devsrsouza.compose.icons:tabler-icons:1.1.1`
  (pakiet `compose.icons.tablericons.*`, obiekt `TablerIcons`).
- WebView/HTML/JS: własny moduł SVG jak w Przepisniku (`assets/icons.js`).
- Tabler w tej wersji nie ma osobnych wariantów "wypełniony/kontur" dla
  przełączanych stanów (gwiazdka ulubionych, zakładka zapisane) — stan
  pokazuje wyłącznie kolor (szary → kolor akcentu), nie kształt ikony.

## Typografia

Zwykła systemowa czcionka (system-ui / domyślna Compose) — żadnych
kondensowanych/display fontów do nagłówków, wyglądają sztucznie. Hojny
line-height (~1.5 dla tekstu).

## Listy

Każda pozycja listy to **osobny, zaokrąglony kafelek** z odstępem między
kafelkami (styl Memiarnia) — NIE jedna wspólna karta z liniami-separatorami
między wierszami. W kafelku: miniatura/ikona + tekst w jednej linii, a jeśli
pozycja ma klaster akcji (ulubione/udostępnij/usuń itp.) o szerokości
zagrażającej czytelności nazwy — akcje schodzą do osobnej linii pod spodem, a
nie na siłę obok tekstu w jednym rzędzie.

## Dolna nawigacja

Pływający, wcięty od krawędzi ekranu pasek w kształcie pigułki (zaokrąglone
rogi ~28px), a nie pasek na całą szerokość pod samą krawędź ekranu.
Prawdziwe rozmycie tła (`backdrop-filter: blur`) tam gdzie łatwo dostępne
(WebView/CSS); w natywnym Kotlinie wystarczy lekko półprzezroczysta
powierzchnia + cień, bez dodatkowej biblioteki do blur (minSdk bywa za niski
na natywny RenderEffect blur).

## Przyciski i chipy

Przycisk główny: wypełniony akcentem, tekst w kolorze `onPrimary`, kształt
pigułkowy. Przycisk drugorzędny: tło `primaryContainer`, tekst w kolorze
akcentu (ten sam wygląd co "aktywny chip"). Unikać domyślnego fioletu
Material tam, gdzie się nie ustawiło koloru kontenera jawnie — trzeba podać
`primaryContainer`/`onPrimaryContainer` wprost, inaczej framework wstawia
swój domyślny.
