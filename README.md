# TikTok Wanned Mod

[![Release build](https://img.shields.io/github/actions/workflow/status/Pupokman/tiktok-rv_testing/build-release.yml?branch=main&label=release%20build)](https://github.com/Pupokman/tiktok-rv_testing/actions/workflows/build-release.yml)
[![Latest release](https://img.shields.io/github/v/release/Pupokman/tiktok-rv_testing)](https://github.com/Pupokman/tiktok-rv_testing/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Pupokman/tiktok-rv_testing/total)](https://github.com/Pupokman/tiktok-rv_testing/releases)

> **Неофициальная сборка TikTok.** Это форк [thelok1s/tiktok-rv](https://github.com/thelok1s/tiktok-rv). TikTok и ByteDance не выпускают и не поддерживают эти APK.

TikTok Wanned Mod собирает один APK для Android на основе глобальной версии TikTok (`com.zhiliaoapp.musically`). Все релизы начиная с `v46.8.3-fixed.1` подписаны одним ключом.

Начиная с 48.4.2 (сборка 2) нужен **Android с поддержкой ARM64** (`arm64-v8a`). На устройствах с 32-битной системой APK не установится.

## Скачать и установить

[Скачать APK последнего релиза](https://github.com/Pupokman/tiktok-rv_testing/releases/latest/download/tiktok-rv-original.apk) · [Описание и контрольная сумма](https://github.com/Pupokman/tiktok-rv_testing/releases/latest)

Установите `tiktok-rv-original.apk` поверх предыдущего релиза этого форка. Слово `original` в имени файла указывает на глобальную версию TikTok. APK модифицирован.

Если установлен TikTok из Google Play или ранняя тестовая сборка с другой подписью, Android не примет обновление поверх неё. Сохраните важные черновики перед удалением приложения.

## 48.4.2 Beta 2

Бета-версии доступны в [списке релизов](https://github.com/Pupokman/tiktok-rv_testing/releases). Ссылка выше ведёт на стабильную версию.

- **Регион SIM-карты → Страна**. Беларусь (A1) заменяет прежнюю Латвию по умолчанию. Выберите страну из списка и перезапустите приложение. Коды заполнятся автоматически. Ручной ввод доступен через «Другая страна». Подмена SIM не меняет IP-адрес или страну аккаунта.
- **Сеть и воспроизведение**. Сохраняются параметры Beta 1. На новой установке включены лимит предзагрузки и увеличение буфера. У каждого из новых параметров есть штатный режим.
- **Качество**. Настраивается отдельно для Wi-Fi и мобильной сети. Если все доступные разрешения выше лимита, остаётся самое низкое. При неизвестных размерах или типе сети выбор остаётся за плеером.
- **DNS для видео**. По умолчанию работает штатный DNS. Можно выбрать Яндекс, Quad9, Quad9 ECS, NextDNS с ID профиля, AdGuard с фильтрацией или без неё, Mullvad, Cloudflare или Google. Провайдер получит имена видеосерверов. Режим действует на локальные запросы IPv4 для поддерживаемых доменов в медиазагрузчике. Другие компоненты TikTok могут использовать собственные адреса. При ошибке запрос обрабатывает штатный резолвер. Следующая попытка через DoH возможна через 30 секунд.
- **Запасной видеосервер**. Если плеер передаёт данные о загрузке, приложение сравнивает ссылки из одного списка TikTok. После двух ошибок 408 или 5xx оно может поставить запасную ссылку первой. Для сравнения скоростей нужны три замера на каждом сервере и разница более чем в 1,6 раза. Через три минуты без новых данных оценка устаревает. Смена сети сбрасывает оценки.
- **Сравнение с Beta 1**. Оставьте штатный DNS, автоматическое качество и частоту экрана. Выключите выбор запасного сервера, JATO и переключатель «Отключать TTQUIC для видео». Перезапустите приложение. В статистике плеера сбросьте счётчики и меняйте по одному параметру. При нуле замеров CDN порядок ссылок не меняется.

На телефоне приложение сохраняет название **TikTok**. В разделе «О моде» указаны TikTok Wanned Mod и номер сборки.

## Где искать настройки

Откройте **Профиль → ☰ → Настройки и конфиденциальность → Условия и политики → Настройки ReVanced**. При русской локали меню открывается на русском, в остальных случаях на английском.

### О приложении и другие настройки

- **О моде** показывает точный номер сборки и открывает этот форк на GitHub.
- **Проверить обновления** запрашивает последний релиз с GitHub только по нажатию. Если доступна новая версия или новая сборка той же версии, нажмите на появившийся номер, чтобы открыть релиз. Установка остаётся ручной.
- **Очищать ссылки TikTok** убирает известные метки вроде `_t`, `_r` и `utm_source` из обычного текста при копировании и отправке через Android. Параметры вроде `t=38` сохраняются. Короткие ссылки не разворачиваются.

## Что исправлено в этом форке

Часть кода ленты и настроек TikTok может находиться в отдельных модулях, например `df_a_dex.apk`. Раньше сборка применяла патчи только к базовому APK. В [сборке 47.7.3](https://github.com/Pupokman/tiktok-rv_testing/actions/runs/43562065149) ReVanced записал APK, хотя не смог применить патчи настроек, фильтра ленты, скорости воспроизведения и Clear Display.

Начиная с [48.3.3](https://github.com/Pupokman/tiktok-rv_testing/releases/tag/v48.3.3-fixed.1) APKEditor сначала объединяет базовый APK со всеми модулями. Затем ReVanced применяет патчи к полному APK. В [48.3.3 (сборка 2)](https://github.com/Pupokman/tiktok-rv_testing/releases/tag/v48.3.3-fixed.2) добавлен девятый патч для очистки ссылок. Если ReVanced не подтвердит применение каждого патча, сборка остановится до подписания.

## Патчи

- меню ReVanced в настройках TikTok
- фильтрация рекламы в ленте и автопропуск части рекламных вставок
- отключение обязательного экрана входа
- скачивание видео и удаление водяного знака там, где это позволяет текущая серверная логика TikTok
- управление скоростью воспроизведения
- показ полосы прокрутки видео
- очистка текстовых ссылок TikTok при копировании и отправке
- запоминание Clear Display
- подмена SIM-региона, в стабильной 48.4.2 (сборка 2) по умолчанию выбрана Латвия, в бете — Беларусь.

## Вход в аккаунт

Из-за патча отключения обязательного входа стандартные кнопки авторизации могут работать нестабильно. Если обычный вход не проходит, попробуйте восстановление аккаунта.

1. Откройте **Need help logging in?** / **Recover Your Account**.
2. Укажите почту, username или номер телефона.
3. Введите полученный код.
4. После сообщения об успешном входе перезапустите приложение.

## Подпись релизов

Все релизные сборки этого форка подписываются одним постоянным ключом.

SHA-256 сертификата

```text
B2:6B:CE:54:24:44:C1:26:40:48:57:C1:4D:36:47:0A:F3:24:52:E9:CE:D4:0A:34:A1:0C:FF:FB:47:10:1F:0F
```

## Сборка

[GitHub Actions](.github/workflows/build-release.yml) загружает TikTok из Google Play через `gplaydl`. Если скачать его не удалось, сборка пробует APKPure через `apkeep`. Приоритет у модульной версии для ARM64. Если подходящего набора модулей нет, сборка берёт цельный APK. Перед подписанием она оставляет только библиотеки ARM64 и проверяет, что код и ресурсы сохранились. Для повторной сборки укажите `version=48.4.2` с нужным номером в первой строке `.github/release-trigger`, а ниже напишите изменения TikTok. Для новой версии оставьте только текст изменений.

Патчи компилируются из `revanced-patches`. Ключ подписи хранится в GitHub Actions Secrets.

Перед публикацией сборка проверяет результаты ReVanced, имя пакета, версию, наличие AndroidManifest.xml и сертификат подписи.

Затем [тест запуска](.github/workflows/check-launch.yml) устанавливает подписанный APK на эмулятор Android 15, запускает TikTok и 30 секунд следит за процессом. В конце тест проверяет, что TikTok на переднем плане, и записывает расход памяти основного процесса (PSS) в лог. При ошибке публикация останавливается. Вход, воспроизведение и работу функций внутри приложения этот тест не проверяет.

В [истории релизов](https://github.com/Pupokman/tiktok-rv_testing/releases) повторные сборки одной версии получают отдельные номера.

## Upstream и лицензия

Этот форк основан на [thelok1s/tiktok-rv](https://github.com/thelok1s/tiktok-rv) и использует инструменты и код экосистемы ReVanced.

- [gplaydl](https://github.com/rehmatworks/gplaydl)
- [revanced-cli](https://github.com/ReVanced/revanced-cli)
- [revanced-patcher](https://github.com/ReVanced/revanced-patcher)
- [APKEditor](https://github.com/REAndroid/APKEditor)

Код патчей в `revanced-patches` распространяется по [GPLv3](LICENSE).

---

## English

This is an **unofficial TikTok build** and a fork of [thelok1s/tiktok-rv](https://github.com/thelok1s/tiktok-rv). TikTok and ByteDance do not publish or support these APKs.

[Download the latest APK](https://github.com/Pupokman/tiktok-rv_testing/releases/latest/download/tiktok-rv-original.apk) · [Release notes and checksum](https://github.com/Pupokman/tiktok-rv_testing/releases/latest)

Starting with 48.4.2 build 2, releases require **ARM64 Android** (`arm64-v8a`). The build prefers matching ARM64 splits and falls back to a single stock APK. Only ARM64 libraries ship in either case.

The filename `tiktok-rv-original.apk` refers to the global TikTok package. The APK is patched. Releases since `v46.8.3-fixed.1` share one signing key and should update in place. If you need to uninstall a differently signed build, save your drafts first.

The [beta](https://github.com/Pupokman/tiktok-rv_testing/releases) defaults to Belarus (A1). Choose a country under **SIM region → Country**. **Network and playback** includes preload and buffer limits, optional retries, DASH and Cronet controls and in-memory statistics. Beta 2 adds optional media DNS over HTTPS, local video server ranking, quality limits for Wi-Fi and mobile data, TTQUIC, JATO and display refresh controls. The launcher name stays TikTok. The selected DNS service sees the matching video hostnames. Use the default resolver to keep normal DNS behavior.

Open **Profile → ☰ → Settings and privacy → Terms and policies → ReVanced settings**. Russian locales get Russian labels. Other locales use English.

Under **Miscellaneous**, tap **About the mod** for the build tag and fork link. **Check for updates** queries GitHub on demand and compares the TikTok version and fork revision. Tap a newer tag to view the release. Installation is manual.

**Sanitize sharing links** removes known tracking parameters from plain-text TikTok links copied or shared through Android. It keeps timestamps and does not expand short links.

Starting with 48.3.3, the build merges all split APKs before patching so ReVanced can find code in feature modules. Starting with build 2, it checks that all nine patches succeeded and verifies the package, version, manifest and signing certificate. Before publishing, an Android 15 emulator installs the signed APK, launches it, monitors its process for 30 seconds and checks that TikTok is in the foreground. This test does not cover playback or sign-in.

Release certificate SHA-256

```text
B2:6B:CE:54:24:44:C1:26:40:48:57:C1:4D:36:47:0A:F3:24:52:E9:CE:D4:0A:34:A1:0C:FF:FB:47:10:1F:0F
```
