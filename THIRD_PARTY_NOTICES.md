# Сторонние компоненты

Anideck использует открытые библиотеки. Их лицензии действуют для них самих и не меняются лицензией этого репозитория.
Список составлен по зависимостям проекта (`android/`, `desktop/frame-ui/package.json`) и сборок приложения.

## Интерфейс Android
| Компонент | Лицензия |
|---|---|
| AndroidX (Core, Activity, Lifecycle, Room, WorkManager, DataStore), Jetpack Compose, Compose for TV, Media3 | Apache-2.0 |
| Accompanist | Apache-2.0 |
| Hilt / Dagger | Apache-2.0 |
| Ktor, kotlinx.coroutines, kotlinx.serialization | Apache-2.0 |
| Coil | Apache-2.0 |
| ZXing (генерация QR) | Apache-2.0 |
| Timber | Apache-2.0 |
| jsoup | MIT |
| NanoHTTPD | BSD-3-Clause |
| Line Awesome Icons for Compose, custom-qr-generator | см. репозитории библиотек |
| Шрифт Inter | SIL OFL 1.1, текст в `android/docs/licenses/Inter-OFL.txt` |

Часть структуры Android-проекта (стартовый шаблон Compose TV, пакет `com.techlads.composetv`) распространяется по лицензии Apache-2.0,
её текст сохранён в `android/LICENSE-APACHE-2.0.txt`. Исходный шаблон: Umair Khalid, https://github.com/UmairKhalid786/ComposeTv

## Интерфейс Windows
| Компонент | Лицензия |
|---|---|
| React, React DOM | MIT |
| TanStack Query, Radix UI, Tailwind CSS, tailwind-merge, clsx, Vite, Electron | MIT |
| class-variance-authority, Shaka Player | Apache-2.0 |
| lucide-react | ISC |
| qrcode, jassub | см. репозитории библиотек |
| Шрифт Inter (`@fontsource/inter`) | SIL OFL 1.1 |

## Бинарные компоненты в готовых сборках
Готовые сборки (Releases) содержат компоненты, которых нет в этом репозитории, например видеоплеер mpv/libmpv, FFmpeg,
faster-whisper, yt-dlp. У них свои лицензии (в том числе LGPL/GPL для mpv и FFmpeg в зависимости от варианта сборки).
Их тексты и ссылки на исходный код должны поставляться вместе со сборками.
