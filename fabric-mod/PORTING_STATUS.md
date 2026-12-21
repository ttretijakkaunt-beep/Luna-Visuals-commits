# ANGEL VISUALS — полный перенос клиента

> **Статус ребрендинга:** дерево и namespace переведены с Luna Visuals на
> ANGEL VISUALS (`com.angelvisuals`, `angel_visuals`) — см. `docs/REBRANDING.md`.
> Ниже — историческая запись переноса, выполненного до ребрендинга.

Исходник: `ttretijakkaunt-beep/newproject`, commit `cca34fb4076151519a3990ae7d17812115799d22`.
Область переноса по последнему требованию пользователя: **весь клиентский исходный код проекта, включая визуальные и не-визуальные модули**. Исключения по типам модулей не применялись.

## Перенесённые файлы

- [x] Полный Java source tree: все 633 исходных `.java` из `src/main/java/dev/client` и `src/main/java/dev/other` перенесены в `com.angelvisuals.client` и `com.angelvisuals.other`; внутренние package/import references переименованы.
- [x] Полная исходная иерархия модулей: 186 Java-классов в `modules`, включая render (56), combat (48), movement (25), player (18), misc (39) и вложенные компоненты.
- [x] Исходная система модулей, событий, настроек, ClickGUI, title screens, HUD/draggables, render API, mixins, command/component/client infrastructure перенесена целиком.
- [x] Все 316 файлов ресурсов скопированы; namespace ресурсов переименован в `angel_visuals`.
- [x] Access widener и mixin configuration перенесены с переименованным namespace и подключены в metadata.
- [x] Mod ID и отображаемое имя: `angel_visuals` / `ANGEL VISUALS`.
- [x] Minecraft target остаётся `1.21.11`; существующие значения версий в `gradle.properties` не менялись.
- [x] В `fabric-mod/libs` добавлена исходная локальная библиотека `MediaPlayerInfo`.
- [x] Launcher/offline launch код проекта не заменялся и не переписывался.

## Сборка и публикация

- [x] GitHub Actions `50642460796` собрал Fabric JAR и Windows installer для commit `149e6e0606bea77f8e24b2aa3c729e17780607fa`.
- [x] Workflow публикации завершился успешно; release `v0.1.2` обновлён новым EXE, Fabric JAR и Fabric API JAR.
- [ ] Ручное тестирование запуска и поведения клиента в Minecraft не проводилось в sandbox.

## Исходные игровые/сетевые функции

В соответствии с последним запросом они включены в полный перенос вместе с остальными исходниками; никаких исходных модулей из дерева `dev/client` или `dev/other` намеренно не исключали.
