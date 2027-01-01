# TikTok Wanned Mod

[![Release build](https://img.shields.io/github/actions/workflow/status/Pupokman/TikTok-Wanned-Mod/build-release.yml?branch=main&label=release%20build)](https://github.com/Pupokman/TikTok-Wanned-Mod/actions/workflows/build-release.yml)
[![Latest release](https://img.shields.io/github/v/release/Pupokman/TikTok-Wanned-Mod)](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Pupokman/TikTok-Wanned-Mod/total)](https://github.com/Pupokman/TikTok-Wanned-Mod/releases)

> **Неофициальная сборка TikTok.** Проект основан на [thelok1s/tiktok-rv](https://github.com/thelok1s/tiktok-rv). TikTok и ByteDance не выпускают и не поддерживают эти APK.

TikTok Wanned Mod собирает один APK для Android на основе глобальной версии TikTok (`com.zhiliaoapp.musically`). Все релизы начиная с `v46.8.3-fixed.1` подписаны одним ключом.

Начиная с 48.4.2 (сборка 2) нужен **Android с поддержкой ARM64** (`arm64-v8a`). На устройствах с 32-битной системой APK не установится.

## Скачать и установить

[Последняя стабильная версия, APK и контрольная сумма](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/latest)

В разделе **Assets** скачайте `TikTok-Wanned-Mod.apk` и установите его поверх предыдущей сборки. В выпусках до 48.4.2 Beta 2 включительно файл называется `tiktok-rv-original.apk`. На телефоне приложение называется **TikTok**.

Рядом с новым APK публикуются контрольная сумма `TikTok-Wanned-Mod.apk.sha256` и отчёт о подписи `TikTok-Wanned-Mod.txt`.

**Переход со старого адреса GitHub.** В Beta 1 и старых стабильных сборках кнопка проверки обновлений может сообщать об ошибке после переименования репозитория. Скачайте сборку 3 и установите поверх старой версии. С Beta 2 приложение ищет обновления по постоянному ID проекта.

Если установлен TikTok из Google Play или ранняя тестовая сборка с другой подписью, Android не примет обновление поверх неё. Сохраните важные черновики перед удалением приложения.

## 48.4.2 · Сборка 3

[Скачать TikTok-Wanned-Mod.apk для ARM64](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/download/v48.4.2-fixed.3/TikTok-Wanned-Mod.apk) · [Описание и SHA-256](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/tag/v48.4.2-fixed.3) · [Проверка на Android 15](https://github.com/Pupokman/TikTok-Wanned-Mod/actions/runs/53105891297)

Эту сборку можно установить поверх Beta 2. Номер версии в разделе **О моде** — `v48.4.2-fixed.3`. Стабильная версия предлагает только стабильные обновления.

### Wanned Menu

Удерживайте **«Главная»** на нижней панели TikTok. Обычное нажатие работает как раньше. В меню также можно попасть через **Профиль → ☰ → Wanned Menu**. Если у вас другой вид профиля, откройте **Настройки и конфиденциальность → Условия и политики → Wanned Menu**.

| Вкладка | Что внутри |
| --- | --- |
| Лента | Мои фильтры, реклама, эфиры, истории, фото и TikTok Shop |
| Плеер | Скорость 0,5×–2×, чистый экран, качество видео, буфер, частота экрана и статистика |
| Сеть | DNS для видео, запасной видеосервер, Cronet и TTQUIC |
| Файлы | Папка загрузок, водяной знак и очистка ссылок |
| SIM | Страна и оператор |
| О моде | Версия, ссылка на проект и проверка обновлений |

### Лента → Мои фильтры

Правила выключены, пока вы их не зададите. Они работают на телефоне и влияют на новые загрузки рекомендаций. Для подписок поставьте отдельную галочку. Уже загруженные ролики могут остаться в ленте.

- Введите `розыгрыш, #спойлер, @example`, чтобы скрыть публикации с такими фрагментами подписи и ролики автора с точным именем `example`. Регистр не важен. Каждое условие можно написать с новой строки.
- Укажите максимальную длину в секундах и возраст публикации в днях. Например, 60 и 7 оставят ролики до минуты за последнюю неделю. Ограничение по длине не применяется к фотографиям.
- Для просмотров и лайков укажите минимум, максимум или обе границы. Пустое поле или 0 снимает ограничение. Если данных нет, соответствующее условие пропускается.
- Если лента опустела, ослабьте условия или нажмите **Сброс** в «Моих фильтрах». Остальные настройки сохранятся.

### Регион

В разделе **SIM → Страна** по умолчанию выбрана Беларусь (A1). При выборе оператора из списка коды заполнятся автоматически. Для ручного ввода выберите «Другая страна». Перезапустите приложение. Настройка SIM не меняет IP-адрес или страну аккаунта.

### Сеть и воспроизведение

При первой установке включены ограничение предзагрузки и увеличенный буфер. После обновления с Beta 2 сохраняются выбранные настройки.

| Настройка | Что меняется |
| --- | --- |
| Качество по Wi-Fi и в мобильной сети | Для каждой сети можно выбрать авто, предел 360p–1080p или максимум. Если все варианты выше предела, остаётся самый низкий. При неизвестных размерах или типе сети решает плеер. |
| DNS для видео | Для части запросов IPv4 к видеосерверам можно включить DNS over HTTPS. По умолчанию работает штатный DNS. |
| Выбирать запасной видеосервер | Меняется порядок ссылок, которые прислал TikTok. Подписанные адреса сохраняются. |
| Отключать TTQUIC для видео | Управляет загрузчиком видео. Переключатель QUIC в Cronet работает отдельно. |
| Очередь кадров JATO | Включает эксперимент TikTok для ленты. Если прокрутка стала хуже, отключите его и перезапустите приложение. |
| Частота экрана в ленте | Запрашивает поддерживаемую частоту у Android. Частота кадров самого ролика не меняется. |

**Выбор DNS.** Доступны Яндекс, Quad9, Quad9 ECS, NextDNS, AdGuard с фильтрацией и без неё, Mullvad, Cloudflare и Google. Для NextDNS укажите ID профиля из шести символов (0–9, A–F). Выбранный сервис получит имена запрашиваемых видеосерверов. После смены DNS перезапустите TikTok. При ошибке или ожидании дольше 1,1 секунды загрузчик вернётся к штатному DNS. Следующая попытка через DoH возможна через 30 секунд.

**Проверка результата.** На одной сети откройте «Статистика плеера», сбросьте счётчики и пролистайте ленту. Измените один параметр и повторите проверку. Сравните время до первого кадра и число буферизаций при похожем количестве роликов. Ноль ответов DoH может означать, что плеер использовал кэш или другой способ поиска адресов.

Запасная ссылка может стать первой после двух ошибок 408 или 5xx. Для сравнения по скорости нужны три замера на каждом сервере и преимущество более чем в 1,6 раза. При нуле замеров CDN порядок не меняется. Через три минуты без данных оценка устаревает. Статистика серверов хранится в памяти и сбрасывается при смене сети.

### Обновления и ссылки

- **О моде** показывает точный номер сборки и открывает страницу проекта на GitHub.
- **Проверить обновления** запрашивает последний релиз с GitHub только по нажатию. Если доступна новая версия или новая сборка той же версии, нажмите на появившийся номер, чтобы открыть релиз. Установка остаётся ручной.
- **Очищать ссылки TikTok** убирает известные метки вроде `_t`, `_r` и `utm_source` из обычного текста при копировании и отправке через Android. Параметры вроде `t=38` сохраняются. Короткие ссылки не разворачиваются.

## Как применяются патчи

Часть кода ленты и настроек TikTok может находиться в отдельных модулях, например `df_a_dex.apk`. Раньше сборка применяла патчи только к базовому APK. В [сборке 47.7.3](https://github.com/Pupokman/TikTok-Wanned-Mod/actions/runs/43562065149) ReVanced записал APK, хотя не смог применить патчи настроек, фильтра ленты, скорости воспроизведения и Clear Display.

Начиная с [48.3.3](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/tag/v48.3.3-fixed.1) APKEditor сначала объединяет базовый APK со всеми модулями. Затем ReVanced применяет патчи к полному APK. В [48.3.3 (сборка 2)](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/tag/v48.3.3-fixed.2) добавлен девятый патч для очистки ссылок. Если ReVanced не подтвердит применение каждого патча, сборка остановится до подписания.

## Патчи

- Wanned Menu на русском и английском языках
- настройки плеера и сети
- фильтрация рекламы в ленте и автопропуск части рекламных вставок
- отключение обязательного экрана входа
- скачивание видео и удаление водяного знака там, где это позволяет текущая серверная логика TikTok
- управление скоростью воспроизведения
- показ полосы прокрутки видео
- очистка текстовых ссылок TikTok при копировании и отправке
- запоминание Clear Display
- подмена SIM-региона с профилем Беларусь (A1) по умолчанию.

## Вход в аккаунт

Из-за патча отключения обязательного входа стандартные кнопки авторизации могут работать нестабильно. Если обычный вход не проходит, попробуйте восстановление аккаунта.

1. Откройте **Need help logging in?** / **Recover Your Account**.
2. Укажите почту, username или номер телефона.
3. Введите полученный код.
4. После сообщения об успешном входе перезапустите приложение.

## Подпись релизов

Все релизные сборки TikTok Wanned Mod подписываются одним постоянным ключом.

SHA-256 сертификата

```text
B2:6B:CE:54:24:44:C1:26:40:48:57:C1:4D:36:47:0A:F3:24:52:E9:CE:D4:0A:34:A1:0C:FF:FB:47:10:1F:0F
```

## Сборка

[GitHub Actions](.github/workflows/build-release.yml) загружает TikTok из Google Play через `gplaydl`. Если скачать его не удалось, сборка пробует APKPure через `apkeep`. Приоритет у модульной версии для ARM64. Если подходящего набора модулей нет, сборка берёт цельный APK. Перед подписанием она оставляет только библиотеки ARM64 и проверяет, что код и ресурсы сохранились. Для повторной сборки укажите `version=48.4.2` с нужным номером в первой строке `.github/release-trigger`, а ниже напишите изменения TikTok. Для новой версии оставьте только текст изменений.

Патчи компилируются из `revanced-patches`. Ключ подписи хранится в GitHub Actions Secrets.

Для беты укажите `channel=beta` второй строкой. Номер следующей сборки определяется по Git-тегам. Бета публикуется отдельно и сохраняет прежнюю ссылку на стабильный выпуск.

Перед публикацией проверяются результаты ReVanced, название TikTok, имя пакета, версия, манифест и сертификат подписи. Также проверяется разрешение на чтение состояния сети. Для 48.4.2 сборка требует подтверждения, что добавлены оба входа в Wanned Menu из главной панели и профиля.

Затем [тест запуска](.github/workflows/check-launch.yml) устанавливает подписанный APK на эмулятор Android 15, запускает TikTok и 30 секунд следит за процессом. В конце тест проверяет, что TikTok на переднем плане, и записывает расход памяти основного процесса (PSS) в лог. При ошибке публикация останавливается. Для сборки 3 эмулятор сначала устанавливает Beta 2. Отдельный [тест Wanned Menu на Android 15](https://github.com/Pupokman/TikTok-Wanned-Mod/actions/runs/53108178803) проверил короткое и долгое нажатия, шесть вкладок, диалог фильтров и вход из профиля. Экран знакомства TikTok закрыл нижнюю панель, поэтому тест вызвал код установленного APK на кнопках в отдельном тестовом окне. Проверка в реальной ленте, вход в аккаунт и воспроизведение остаются за пределами этого теста.

В [истории релизов](https://github.com/Pupokman/TikTok-Wanned-Mod/releases) повторные сборки одной версии получают отдельные номера.

## Upstream и лицензия

TikTok Wanned Mod основан на [thelok1s/tiktok-rv](https://github.com/thelok1s/tiktok-rv) и использует инструменты и код экосистемы ReVanced.

- [gplaydl](https://github.com/rehmatworks/gplaydl)
- [revanced-cli](https://github.com/ReVanced/revanced-cli)
- [revanced-patcher](https://github.com/ReVanced/revanced-patcher)
- [APKEditor](https://github.com/REAndroid/APKEditor)

Код патчей в `revanced-patches` распространяется по [GPLv3](LICENSE).

---

## English

This is an **unofficial TikTok build** based on [thelok1s/tiktok-rv](https://github.com/thelok1s/tiktok-rv). TikTok and ByteDance do not publish or support these APKs.

[Latest stable release, APK and checksum](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/latest)

Starting with 48.4.2 build 2, releases require **ARM64 Android** (`arm64-v8a`). The build prefers matching ARM64 splits and falls back to a single stock APK. Only ARM64 libraries ship in either case.

After the repository rename, Beta 1 and older stable builds may fail to check for updates. Install build 3 over the previous version. Since Beta 2 the update checker uses the repository ID.

Under **Assets**, download `TikTok-Wanned-Mod.apk`. The checksum is `TikTok-Wanned-Mod.apk.sha256` and the signing report is `TikTok-Wanned-Mod.txt`. Releases through 48.4.2 Beta 2 use the older filename `tiktok-rv-original.apk`. Releases since `v46.8.3-fixed.1` share one signing key and should update in place. If you need to uninstall a differently signed build, save your drafts first.

[Download TikTok-Wanned-Mod.apk · 48.4.2 build 3](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/download/v48.4.2-fixed.3/TikTok-Wanned-Mod.apk) · [Release notes and SHA-256](https://github.com/Pupokman/TikTok-Wanned-Mod/releases/tag/v48.4.2-fixed.3)

Long-press **Home** in the bottom bar to open **Wanned Menu**. Other entry points are **Profile → ☰ → Wanned Menu** and **Settings and privacy → Terms and policies → Wanned Menu**. Russian locales get Russian labels. Other locales use English.

- **Feed → My filters** can hide caption substrings, #tags and exact @handles. Enter one per line or separate them with commas. Set maximum duration in seconds, age in days and ranges for views and likes. Zero or blank means no limit. Filters run locally on newly loaded recommendations. Following is opt-in. Reset only clears custom filters.
- **Player** includes speed, Clear Display, quality limits for Wi-Fi and mobile data, buffer, preloading, DASH, refresh rate and playback statistics.
- **Network** includes optional media DNS over HTTPS, local server ranking, Cronet and TTQUIC. The selected DNS service sees the matching video hostnames. Use the default resolver to keep normal DNS behavior.
- **Files** contains downloads and link cleanup. **SIM → Country** defaults to Belarus (A1).
- **About** shows the build number and project link. **Check for updates** queries GitHub on demand. Tap a newer tag to view the release. Installation is manual.

**Sanitize sharing links** removes known tracking parameters from plain-text TikTok links copied or shared through Android. It keeps timestamps and does not expand short links.

Starting with 48.3.3, the build merges all split APKs before patching so ReVanced can find code in feature modules. Build 3 checks that all ten patches succeeded and verifies the package, version, manifest and signing certificate. Before publishing, an Android 15 emulator installs the signed APK, launches it, monitors its process for 30 seconds and checks that TikTok is in the foreground. The [menu UI test](https://github.com/Pupokman/TikTok-Wanned-Mod/actions/runs/53108178803) exercised the installed build’s menu on fixture views because onboarding hid the actual Home tab. It covered tap and long press, all six tabs, the filter dialog and the profile entry. Live feed interaction, playback and sign-in were outside this test.

Release certificate SHA-256

```text
B2:6B:CE:54:24:44:C1:26:40:48:57:C1:4D:36:47:0A:F3:24:52:E9:CE:D4:0A:34:A1:0C:FF:FB:47:10:1F:0F
```
