# Aurora

Клиентский визуальный мод для **Minecraft Java Edition 1.21.8** на **Fabric**.
Красивый HUD, кинематографичная камера и атмосфера — без изменения геймплея и без
установки на сервер.

> Статус: ранняя разработка (`0.1.0`). Фундамент готов: конфиг, реестр фич,
> кастомный прицел, экран настроек, локализация, CI-заготовка. Дальше — HUD и
> камера (M1).

---

## Что уже есть

- Кастомный прицел: крест, крест + точка, точка; цвет, толщина, длина, зазор,
  обводка, масштаб.
- Переключение фич без перезапуска.
- Конфиг `config/aurora.json` с атомарной записью, валидацией и миграциями.
- Экран настроек по `Right Shift`.
- Локализация `en_us` и `ru_ru`.
- Каркас для HUD, камеры и будущих эффектов.
- Дизайн-ревью через EGM (vendored).

## Требования

| Компонент | Версия | Зачем |
| --- | --- | --- |
| Minecraft | 1.21.8 | Целевая версия |
| Fabric Loader | 0.20.1+ | Запуск мода |
| Fabric API | 0.136.1+1.21.8 | API мода |
| JDK для Gradle | **25** | Требование Fabric Loom 1.19 |
| JDK для компиляции/запуска | **21** | Требование Minecraft 1.21.8 |
| Git | любая свежая | Версии и совместная работа |

Можно держать оба JDK. `JAVA_HOME` при сборке должен указывать на **JDK 25**;
Gradle найдёт JDK 21 через toolchain. Если JDK 21 не найден автоматически,
добавьте путь в `org.gradle.java.installations.paths` или установите JDK 21
системно.

## Сборка и запуск

```powershell
# Windows PowerShell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-25...-hotspot"
.\gradlew.bat build
.\gradlew.bat runClient
```

```bash
# Linux / macOS
JAVA_HOME=/path/to/jdk-25 ./gradlew build
JAVA_HOME=/path/to/jdk-25 ./gradlew runClient
```

Готовый jar: `build/libs/aurora-0.1.0.jar`.

### Разработка в IDE

1. Откройте папку проекта в IntelliJ IDEA (Gradle project).
2. Убедитесь, что Gradle JVM — JDK 25, Project SDK — JDK 21.
3. Запустите задачу `runClient` или конфигурацию Fabric Loom.

## Управление

| Клавиша | Действие |
| --- | --- |
| `Right Shift` | Открыть настройки Aurora |
| `Esc` | Закрыть настройки |

Клавишу можно переназначить в стандартных настройках управления Minecraft.

## Конфиг

Файл: `config/aurora.json` (в папке игры).

- Если файл повреждён, Aurora загрузит defaults и перезапишет его.
- Ручное редактирование поддерживается; после правки перезапустите клиент.
- Секретов и персональных данных там нет.

## Структура

```
src/main/java/dev/aurora/          общие константы
src/client/java/dev/aurora/client/ клиентский код
  config/                          конфиг
  feature/                         реестр фич
  hud/                             HUD-слои
  camera/                          камера (M1)
  mixin/                           client mixins
  ui/                              экраны
docs/PROJECT_PLAN.md               полный план
docs/COLLABORATION.md              как работать вдвоём
AGENTS.md                          правила для людей и AI-агентов
```

## План

Полный план, milestones M0–M6, бюджет производительности, матрица совместимости
и риски — в [`docs/PROJECT_PLAN.md`](docs/PROJECT_PLAN.md).

## Участие

См. [`CONTRIBUTING.md`](CONTRIBUTING.md) и [`AGENTS.md`](AGENTS.md).
Для крупных фич сначала дизайн-док в `docs/designs/`, затем EGM-ревью, затем код.

## Лицензия

MIT. См. [`LICENSE`](LICENSE).

Aurora не связана с Mojang Studios или Microsoft. В проекте не используются
ассеты Minecraft; для тестов нужна лицензионная копия игры.
