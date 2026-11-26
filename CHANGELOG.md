# Changelog

Все заметные изменения проекта. Формат — [Keep a Changelog](https://keepachangelog.com/ru/1.1.0/),
версии — [SemVer](https://semver.org/lang/ru/).

## [Unreleased]

### Added

- Каркас клиентского мода Fabric 1.21.8.
- Конфиг `config/aurora.json` с атомарной записью, валидацией и миграциями.
- Реестр фич (`Feature` / `FeatureManager`).
- Кастомный прицел через `HudElementRegistry`: стили, цвет, размеры, обводка.
- Экран настроек на ванильных виджетах (`Right Shift`).
- Локализация `en_us` и `ru_ru`.
- Vendored EGM + адаптация под OpenCode V2.
- Документация: план проекта, правила агентов, совместная работа.

### Changed

- Сборка: JDK 21 для toolchain подхватывается автоматически (foojay resolver),
  Gradle/Loom работают на JDK 25.

### Fixed

- API 1.21.8: `DeltaTracker` вместо `RenderTickCounter`, `addRenderableWidget`
  вместо `addDrawableChild`.
- `assets/aurora/icon.png` добавлен в ресурсы — мод больше не ссылается на
  отсутствующий файл.

## [0.1.0] — 2026-11-26

Первый технический срез. Не релиз для игроков.
