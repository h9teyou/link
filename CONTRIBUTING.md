# Как участвовать в Aurora

Спасибо, что заглянул. Здесь описан рабочий процесс, чтобы два разработчика (и их
AI-агенты) не мешали друг другу.

## 1. Окружение

- JDK **25** — для Gradle/Loom.
- JDK **21** — toolchain и запуск Minecraft.
- Git.
- IntelliJ IDEA Community (рекомендуется) или VS Code + Java.
- Fabric Loader + Fabric API версий из `gradle.properties`.

Проверка:

```powershell
java -version
.\gradlew.bat build
```

## 2. Ветки

`main` защищена. Работаем в коротких ветках:

| Префикс | Когда |
| --- | --- |
| `feat/` | новая фича |
| `fix/` | исправление |
| `docs/` | документация |
| `chore/` | сборка, CI, зависимости |
| `refactor/` | без изменения поведения |

Пример: `feat/hud-hit-marker`, `fix/camera-zoom-fov`.

Одна ветка — одна логическая задача. Не смешивайте рефакторинг и фичу.

## 3. Коммиты

Conventional Commits:

```
feat(hud): add hit marker
fix(camera): restore fov after world unload
docs(plan): clarify m1 acceptance criteria
chore(ci): cache gradle wrapper
```

Тело коммита — по желанию, но объясняйте *почему*, а не *что*.

## 4. Pull Request

1. Обновите `main`: `git fetch origin && git rebase origin/main`.
2. Запустите `.\gradlew.bat build`.
3. Откройте PR с описанием:
   - что меняется;
   - как проверить;
   - скриншот/видео для визуальных изменений;
   - риски и совместимость (Sodium/Iris).
4. Дождитесь зелёного CI и ревью.
5. Squash merge (или rebase merge) — без merge-коммитов.

Шаблон PR: `.github/pull_request_template.md` (добавим при первом PR).

## 5. Код

- Java 21, 4 пробела в новых файлах, табы — как в существующем файле.
- Никаких wildcard-импортов и `System.out`.
- Публичные классы — с Javadoc; внутренние — с одной строкой назначения.
- Новые фичи — через `Feature` + `FeatureManager`, настройки — в `AuroraConfig`.
- Новые строки — в `en_us.json` и `ru_ru.json`.
- Никаких mixin внутрь Sodium/Iris.
- Никаких `@Overwrite`; только узкие `@Inject`.
- Никаких аллокаций в per-frame коде.

Подробнее — в [`AGENTS.md`](AGENTS.md).

## 6. Тесты

- `.\gradlew.bat build` — обязателен.
- Чистая логика — JUnit.
- Визуальные фичи — ручная матрица из `docs/PROJECT_PLAN.md` §9.
- Рендер — проверить vanilla, Sodium, Iris, Sodium + Iris.
- Производительность — Spark, не «на глаз».

## 7. Дизайн-ревью

Крупная фича (> 1 дня работы, новый рендер-путь, новая зависимость):

1. `docs/designs/NNNN-name.md` — контекст, цели, не-цели, архитектура, риски,
   тест-план, детальный план.
2. EGM-ревью (см. `docs/EGM_OPENCODE.md`).
3. Правки по findings.
4. Только потом код.

Мелкие фиксы и рефакторинг — без EGM, обычное ревью PR.

## 8. Релизы

- Версия — SemVer: `0.1.0`, `0.2.0`, `1.0.0`.
- `CHANGELOG.md` — Keep a Changelog.
- Тег `vX.Y.Z` → GitHub Actions собирает jar и создаёт Release.
- Перед релизом: матрица, `build`, проверка на чистом профиле.

## 9. Безопасность и секреты

- Не коммитьте токены, `.env`, личные пути.
- Для CI — GitHub Secrets.
- Мод не должен содержать сетевой код без явного решения и обсуждения.

## 10. Вопросы

Открывайте Issue с шаблоном (bug/feature/design) или пишите в обсуждении.
Для срочных блокеров — PR с минимальным воспроизведением.
