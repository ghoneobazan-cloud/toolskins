# ToolSkins 3.5 — Combat & Visual Edition (MC 1.21.11, Fabric)

Это обновление поверх исходников 3.0, а не отдельный проект: в архиве только изменённые и новые
файлы плюс все ассеты. `build.gradle`, `settings.gradle`, `gradle.properties`, `.github/` не трогаются.

## Установка
1. Сделайте ветку или копию репозитория 3.0.
2. Распакуйте архив в корень репозитория с заменой файлов (`src/`, `tools/`).
3. Соберите как обычно (`./gradlew build` или GitHub Actions).
4. Если версия в `fabric.mod.json` записана числом, поменяйте на `3.5.0`.
5. Осмотр теперь на **R**. Если игра запомнила старую **G**, нажмите «Сброс» у этой клавиши в настройках управления.

`ViewModelScreen`, `Ui`, `DurabilityHud`, `SkinConfig`, `HandTransform`, `ItemModelManagerMixin`,
`ToolCategory`, `Material`, `Rarity`, `SwingStyle`, `SkinCatalog` остаются из вашей 3.0.
`toolskins.client.mixins.json` в архиве новый (добавлен `TintSourceTypesAccessor`).

## Что нового
- Копание: JACKHAMMER, LASER_CUT, CHAINSAW_SAW, HEAVY_PICK двигают саму модель; ванильный взмах отключается.
- Атака: THRUST, UPPERCUT, DOUBLE_SLASH (стороны чередуются), SPIN_360 (при крите два оборота), HEAVY_SLAM.
- Осмотр: TWIRL, CHECK_EDGE, REV_UP, FLIP_BALANCE.
- Перелив: PULSE, RAINBOW_FLOW, FIRE_EMBER, FROST_SHIMMER. Это цвет вершин (tint) без шейдеров,
  то есть окрашивание модели, а не добавочное свечение. Кнопка «Свет» переключает: авто → вкл/выкл ванильный блеск → четыре режима.
- Меню: вращающаяся 3D-модель, постамент, бейджи, тесты копания/атаки/осмотра, страницы сетки.
- 44 новых скина из приложенных паков (список: `tools/liked_skins.txt`).

## Массовый импорт (100+ моделей)
Нужен Python 3.8+, сторонние библиотеки не нужны. Из корня репозитория:

    python3 tools/import_skins.py --pack ~/Tactical3DTools_10_2_.zip --per-category 30 --dry-run
    python3 tools/import_skins.py --pack ~/Tactical3DTools_10_2_.zip --per-category 30

На этом паке команда добавляет больше 100 моделей. Несколько паков: повторите `--pack`.
Выборочно: `--only tools/my_list.txt` (строки `namespace:имя` или `namespace:имя=sword`).
Скрипт копирует модели и текстуры, подгоняет иконку под слот, назначает редкость и анимации по названию,
пишет `ImportedSkins.java`, переводы и `tools/imported_skins.json`. После импорта пересоберите мод.
Неудачный импорт проще всего откатить через git (`git checkout -- src tools && git clean -fd src tools`);
эта команда удалит все незакоммиченные изменения в этих папках, поэтому сначала закоммитьте 3.5.

## Что проверить на телефоне
Код не компилировался против настоящего Minecraft и не запускался в игре: проверен только против
заглушек API. Если сборка упадёт, пришлите лог. После сборки проверьте:
- углы и направление анимаций в руке (числа лежат в `HandAnimator.mine/attack/inspect`);
- FPS в меню: у сложных моделей до нескольких сотен граней в кадре (в обычной игре эта проекция не используется);
- перелив на иконках хотбара вместе с ImmediatelyFast и Sodium.

Если у модели в 3D-превью странный вид, это превью: в руке её рисует сам Minecraft.

## Авторские права
Модели и текстуры принадлежат авторам паков: Anvil Tools (kaufmo), ArcaneForge (HanzZEmporium),
TooManyRenames (MushirMickeyJoe), Tactical 3D Tools (CmdrMCNuggets), 3D Fantasy Weapons (nongko),
MC Dungeons Weapons (Shadow_236, Kai1907). Только для личного использования: не выкладывайте jar,
ассеты и этот архив в открытый доступ, в том числе в публичный GitHub-репозиторий.
