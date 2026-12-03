# Памятка для ИИ-агентов и разработчиков (PepeVisual)

Прочитай этот файл целиком перед работой. Здесь - что уже сделано, как устроен проект и чего хочет владелец.
Инструкции по установке — в `README.md`, функции и настройки — в `FEATURES.md`, ручные проверки — в `TESTING.md`. Историю обновлений в README не добавлять.

## Проект
- Визуальный клиент (мод) **Fabric для Minecraft 1.21.11**, ориентирован на сервер **FunTime** (анархия).
- Mojang mappings, Java 21, Fabric Loader 0.18.4, Fabric API 0.141.6+1.21.11, Loom 1.14-SNAPSHOT.
- Пакет: `src/main/java/ru/visual/client/`
  - `VisualClient.java` - точка входа: клавиши, события Fabric, подписки.
  - `module/` - `Module`, `HudModule`, `ModuleManager` (список модулей, тик/HUD/3D, обработка ошибок), `Config`.
  - `module/impl/` - все функции (68 карточек, включая 15 GraphicsTweak и Particle Budget).
  - `setting/` - Bool/Num/Mode/Color настройки.
  - `gui/ClickGuiScreen.java` - меню (Right Shift), `gui/HudEditorScreen.java` - редактор HUD.
  - `util/` - `Draw` (2D), `R3D` (3D), `Projection`, `Lang` (перевод), `Cps`, `PlayerUtil` (пинги).
  - `mixin/` - 16 клиентских миксинов (`src/main/resources/pepevisual.mixins.json`).
- Разделы меню: Visual, HUD, NoRender, Movement, Utility, Optimization, Menu.

## Сборка и проверка
- Локально Java может не быть - проверка компиляции идёт через **GitHub Actions** (`.github/workflows/build.yml`) на каждый push.
- Ошибка CI «429 Too Many Requests» от Maven Central - это не ошибка кода: подождать ~1.5 мин и перезапустить (`gh run rerun <id>`).
- Сигнатуры методов Minecraft 1.21.11 удобно сверять по декомпилированным исходникам:
  `git clone --depth 1 https://github.com/rrrRex1024/minecraft-1-21-11-source`.
- Особенности 1.21.11: `Screen.hasControlDown()` нет - `this.minecraft.hasControlDown()`; `SoundEvents.UI_BUTTON_CLICK` - `Holder`,
  в `forUI` нужен `.value()`; 3D рисуется через `RenderTypes` (никаких ручных `RenderSystem`/GL-состояний).

## Правила кода (соблюдать)
- **Язык.** Внутренние значения (названия настроек, режимы, ключи конфига) - **на русском**, отображение идёт через `Lang.t(...)`
  и словарь `src/main/resources/assets/pepevisual/texts/en.json` (RU -> EN). Новая строка интерфейса = новая запись в `en.json`.
  Для новых модулей можно `Lang.of(ru, en)`. Формат `en.json`: по одной паре на строку, без завершающего перевода строки.
- **Модуль:** `onTick` / `onHud` / `onWorld` вызываются `ModuleManager` только в мире (проверка player/level уже есть) и в try/catch.
  Код, вызываемый из миксинов и событий экранов, работает вне этой защиты - проверяй null и не бросай исключений.
- **Смена мира:** всё, что привязано к миру (позиции, существа, очереди), сбрасывать в `onWorldChange(mc)`. Вызывается при выходе,
  смене измерения и переходе между серверами/лобби FunTime (там измерение не меняется - сравнивать мир по ссылке, а не по `dimension()`).
- **Настройки:** `add(...)`; видимые только при условии - `addIf(setting, () -> условие)`.
- **Рендер HUD:** `pushMatrix/popMatrix` и `enableScissor/disableScissor` - в try/finally.
- **Коллекции, пополняемые в реальном времени,** - обязательно с лимитом или очисткой.
- **Конфиги** пишутся через `Config.writeAtomic(...)`; при чтении каждое значение - отдельно, с безопасным значением по умолчанию.
- Не переносить строки внутри строковых литералов, сравнений режимов и ключей конфига.

## Пожелания владельца (обязательные)
- Отвечать **на русском**.
- Функции - практичные для реальных игроков FunTime, а не «удобные для ИИ».
- Меню: не квадратные коробки, красиво и плавно, без шрифта Minecraft; первая колонка не уходит за экран.
- Пепе - только в меню (по центру, один раз, реагирует на свои настройки), никогда на игровом экране.
- Предупреждения о взрывах - время в секундах, не проценты.
- Оптимизация - отдельные кнопки вкл/выкл в меню (без правки файлов).
- ArmorHUD - не на хотбаре; «100%» одним числом, пока всё целое; по отдельности - когда что-то повреждено.
- HUD показывает только собственные данные. Никакого чужого хотбара/эффектов, HealthBars, ESP и Tracers. JumpCircles и траектории — только собственные; рендер косметики с проверкой глубины.
- AutoSprint сделан миксином в `LocalPlayer.aiStep` - не возвращать старый вариант через `keySprint.setDown`.
- **Compliance с FunTime.** Убраны все функции, запрещённые на FunTime, и их аналоги: авто-кликеры/помощники
  (AutoBrew, AutoFarm, ChestSorter, AutoTool, AutoEat, AutoTotem, AutoArmor), BuildHelper (аккуратная установка блоков /
  Litematica-аналог), ищейки (DungeonFinder, BaseFinder), FreeLook (FreeCam), AutoWalk, AutoPearl, AutoWindCharge,
  AutoRespawn, AntiAFK, InventoryMove, Compass (Advanced Compass), Glow, ItemESP, StorageESP, ShulkerPreview (X-Ray/TrueSight-аналоги).
  Добавлять функцию - только если она точно не попадает под запретный список FunTime.

## Текущее состояние
- Версия 1.1.0. 68 карточек: Visual 18, HUD 25, NoRender 1, Movement 1, Utility 5, Optimization 16, Menu 2.
- Удалены DamageIndicators, AimAlert, TargetHighlight, BrewReady, LogoutSpots, TotemPops и неиспользуемые accessor/glow-миксины. Не возвращать их под другим названием.
- БПЛА в KillEffects — процедурная низкополигональная модель (`util/DroneModel`), не сущность сервера.
- `util/HudLayout` размещает только автоматические панели. Ручные позиции не резервируются и не двигают инвентарь.
- Particle Budget ограничивает только обычные массовые эффекты частиц на основном потоке. Нельзя менять/задерживать/переупорядочивать пакеты движения, боя, инвентаря, чата или keep-alive. TCP_NODELAY уже включён Minecraft; не обещать «ускорение интернета».
- ConnectionHUD — пинг/колебания/сглаженные счётчики пакетов. PerformanceHUD — время кадра/P95; не называть P95 показателем 1% low.
- `./gradlew build` запускает `regressionCheck` (чистая Java без JUnit). `python3 tools/verify_resources.py` проверяет ресурсы и привязки.
- При изменениях функций актуализировать README/FEATURES/TESTING. Компиляция не заменяет проверку игры.

- HitParticles — только фиксированный контакт своего удара, до 0,25 с, максимум 48 искр. Не хранить Entity/UUID цели, не следовать за ней и не продлевать эффект без новой атаки. Это не подтверждение урона или разрешение администрации сервера.

- NoRender не должен вызывать setRainLevel/setThunderLevel: осадки скрываются WeatherEffectRendererMixin, состояние погоды/освещения остаётся ванильным.
- Игровой JAR копируется prepareDistribution в build/distribution; CI проверяет его tools/verify_jar.py. Исходный ZIP удалён, не возвращать. Не коммитить собранные JAR.
- Для прямого скачивания без ZIP Actions: Build → Run workflow → publish_release; публикация отдельным prerelease с SHA коммита (не заменять чужие релизы).

- Аккаунты: mapped MinecraftAccountAccessor вместо reflection по содержимому future; заменять user и profileFuture даже при незавершённом запросе профиля. Только вне мира.
