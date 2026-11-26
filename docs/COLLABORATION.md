# Совместная работа: Git, GitHub и второй разработчик

Короткий ответ на вопрос «нужен ли Git»: **да, Git нужен**. Без него два
разработчика и два AI-агента быстро затрут изменения друг друга. GitHub — лучший
хостинг для приватного проекта: бесплатные приватные репозитории, PR, review,
Issues, Actions.

Ниже — полный порядок действий.

---

## 1. Что настроить один раз

### Владелец проекта

```powershell
# 1. Поставить GitHub CLI (если ещё нет)
winget install --id GitHub.cli -e

# 2. Войти в GitHub (откроется браузер)
gh auth login

# 3. Инициализировать репозиторий (если ещё не сделан git init)
git init
git add .
git commit -m "chore: initial Aurora scaffold"

# 4. Создать приватный репозиторий и запушить
gh repo create aurora --private --source=. --remote=origin --push
```

Если репозиторий уже создан на сайте:

```powershell
git remote add origin https://github.com/<owner>/aurora.git
git branch -M main
git push -u origin main
```

### Друг

```powershell
winget install --id Git.Git -e
winget install --id Microsoft.OpenJDK.25 -e
winget install --id Microsoft.OpenJDK.21 -e
winget install --id GitHub.cli -e
gh auth login

git clone https://github.com/<owner>/aurora.git
cd aurora
.\gradlew.bat build
.\gradlew.bat runClient
```

Друг должен быть добавлен в **Settings → Collaborators** (или работать через
fork + Pull Request, если владелец не хочет давать write-доступ).

---

## 2. Защита `main`

В GitHub: **Settings → Branches → Add branch protection rule**.

- Branch name pattern: `main`
- Require a pull request before merging: **on**
- Require approvals: **1**
- Dismiss stale approvals: **on**
- Require status checks: `build (ubuntu-latest)` и `build (windows-latest)`
- Require conversation resolution: **on**
- Do not allow force pushes: **on**
- Do not allow deletions: **on**

> **Ограничение плана.** GitHub Free не даёт branch protection для приватных
> репозиториев (ответ API: `Upgrade to GitHub Pro or make this repository
> public`). Варианты: сделать репозиторий публичным, оформить GitHub Pro или
> держать правило «PR + зелёный CI» на уровне договорённости. Пока защита не
> включена, `main` обновляется только через PR — это правило команды, а не
> настройка GitHub.

Это не бюрократия: AI-агенты любят «улучшить» чужой файл. PR и CI ловят это
раньше, чем оно попадёт в `main`.

---

## 3. Ежедневный цикл

```powershell
git switch main
git pull --ff-only
git switch -c feat/hud-hit-marker

# ... работа ...

git add -A
git commit -m "feat(hud): add hit marker"
git push -u origin feat/hud-hit-marker

gh pr create --fill --base main
```

После ревью и зелёного CI:

```powershell
gh pr merge --squash --delete-branch
```

Правила:

- Одна ветка — одна задача.
- Маленькие PR (до ~400 строк диффа, если возможно).
- Rebase на `main` перед PR.
- Не мержить `main` в ветку без необходимости.
- Не force-push в `main`.
- Не коммитить `build/`, `.gradle/`, `run/`, `.tools/`, `*.iml`.

---

## 4. Как не конфликтовать

Конфликты в Git — это конфликты владения файлами. Договоритесь так:

| Зона | Владелец | Кто может менять |
| --- | --- | --- |
| `src/client/java/dev/aurora/client/hud/` | один человек | второй — через PR с ревью |
| `src/client/java/dev/aurora/client/camera/` | второй | первый — через PR |
| `config/`, `feature/`, `AuroraClient` | оба, малыми PR | обязательно ревью |
| `docs/`, `AGENTS.md` | оба | без ограничений |
| `build.gradle`, CI | один | второй — через PR |

Дополнительно:

- Не переформатируйте файлы целиком.
- Не переименовывайте пакеты в feature-PR.
- Если нужен общий файл — сначала маленький PR с инфраструктурой, потом фича.
- Если два PR трогают один файл — второй ребейзится после мержа первого.
- Issues с метками `hud`, `camera`, `atmosphere`, `infra` помогают не пересекаться.

---

## 5. Что общего у двух агентов

Чтобы AI-агенты не расходились в стиле:

1. **`AGENTS.md`** — единственный источник правил. Оба агента читают его.
2. **`docs/PROJECT_PLAN.md`** — roadmap и критерии приёмки.
3. **`docs/designs/`** — утверждённые спеки. Сначала спека, потом код.
4. **`docs/EGM_OPENCODE.md`** — как запускать дизайн-ревью.
5. **`CONTRIBUTING.md`** — человеческий процесс.

Если друг использует другой harness (DeepSeek Harness, Claude Code, Codex):

- EGM-скиллы — обычный Markdown, их можно читать вручную.
- Если в harness есть subagents, можно запускать те же персоны.
- Если subagents нет — не симулируйте Goldfish-ревью в одном контексте; сделайте
  обычное человеческое ревью PR.
- `AGENTS.md` и `docs/` работают в любом harness.

---

## 6. CI

`.github/workflows/build.yml`:

- запускается на `push` и `pull_request`;
- ставит JDK 21 (toolchain) и JDK 25 (Gradle);
- валидирует Gradle wrapper;
- собирает `./gradlew build`;
- загружает `build/libs/` как artifact.

`.github/workflows/release.yml`:

- запускается на тег `v*`;
- собирает jar;
- создаёт GitHub Release с заметками.

Секреты не нужны для сборки. Если позже добавим публикацию на Modrinth —
`MODRINTH_TOKEN` в GitHub Secrets, никогда в коде.

---

## 7. Релизы

```powershell
# обновить версию в gradle.properties и CHANGELOG.md
git add gradle.properties CHANGELOG.md
git commit -m "chore(release): 0.2.0"
git tag v0.2.0
git push origin main --tags
```

CI соберёт `aurora-0.2.0.jar` и создаст Release. Друг скачивает jar из Releases,
а не собирает вручную.

---

## 8. Крупные файлы и Git LFS

Код — в Git. Большие бинарники (PSD, Blend, WAV, большие PNG-атласы) — через
**Git LFS**:

```powershell
git lfs install
git lfs track "*.psd" "*.blend" "*.wav"
git add .gitattributes
```

Не кладите в Git:
- `build/`, `run/`, `.gradle/`;
- логи, crash-reports;
- jar-файлы Minecraft и модов;
- токены и ключи.

---

## 9. Резервные копии

GitHub — не бэкап. Раз в неделю:

```powershell
git bundle create aurora-backup.bundle --all
```

Или включите GitHub Actions artifact retention. Для приватного репозитория
владелец может сделать mirror в приватный GitLab.

---

## 10. Чек-лист перед первым совместным днём

- [ ] Приватный репозиторий создан.
- [ ] `main` запушен.
- [ ] Друг добавлен в Collaborators.
- [ ] Branch protection включён.
- [ ] CI зелёный на `main`.
- [ ] Друг клонировал, собрал, запустил клиент.
- [ ] Оба прочитали `AGENTS.md`, `docs/PROJECT_PLAN.md`, `CONTRIBUTING.md`.
- [ ] Созданы issues на M1 и распределены зоны.
- [ ] Договорились о времени синка (15 минут раз в день или по PR).
