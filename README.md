# Pepe Visual (Fabric, Minecraft 1.21.11)

Визуальный клиент без PvP-функций. Весь код написан с нуля (аналоги функций FlyVisual и Pipizduci, не копия).
Лягушонок в `assets/pepevisual/textures/gui/pepe.png` нарисован специально для проекта, его можно заменить своей картинкой 128x128.

**Полный список всех функций и настроек: [FEATURES.md](FEATURES.md).**

## Как собрать
1. JDK 21 (или IntelliJ IDEA). Gradle Wrapper 9.2.0 уже в репозитории.
2. Сборка: `./gradlew build` (Windows: `gradlew.bat build`)
3. Готовый jar также собирается автоматически GitHub Actions (вкладка Actions -> артефакт `PepeVisual`).
4. Мод: `build/libs/PepeVisual-*.jar` -> в `mods/` вместе с Fabric Loader 0.18.4+ и Fabric API для 1.21.11.
5. Запуск из IDE: `./gradlew runClient`

Если Gradle не находит Fabric API, поменяй `fabric_version` в `gradle.properties`
(https://modrinth.com/mod/fabric-api/versions?g=1.21.11). Вшитые оптимизационные моды: `bundle_optimization=true/false`.

## Управление
- **Right Shift** - меню: окно по центру, слева разделы, справа карточки функций. ЛКМ - вкл/выкл, **ПКМ - настройки и клавиша**, колёсико - прокрутка, **просто печатай - поиск** по всем функциям.
- Привязка клавиши: ПКМ по функции -> "Клавиша" -> ЛКМ -> нажми кнопку (Esc - отмена, Delete - сброс).
- **C** (зажать) - Zoom, колесо мыши во время зума - сила приближения.
- **Редактор HUD** (кнопка внизу меню): элементы HUD перетаскиваются мышью, ПКМ - вернуть на место.
- Команды меток: `/pvwp add <имя>`, `/pvwp del <имя>`, `/pvwp list`, `/pvwp clear`.
- Описание появляется при наведении на любую функцию и любую настройку.

## Разделы
**Visual:** Trajectories (жемчуг эндера и др.), JumpCircles, DamageIndicators, HitParticles,
HitAnimations, Crosshair, Fullbright, Zoom (плавный, колесо мыши), **Block Outline**, **Custom Fog**, **World Time**, **ViewModel**,
**Explosions** (секунды до взрыва динамита и крипера), **Breadcrumbs** (след пройденного пути), **AimAlert** (кто целится в тебя),
**KillEffects** (эффекты убийства, включая дрон-шахед), **ProjectileWarning** (предупреждение о летящем снаряде),
**Trail** (след частиц позади игрока), **BreakParticles** (вспышка частиц при разрушении блока),
**TargetHighlight** (свечение цели, но только когда она видна - не сквозь стены),
**BrewReady** (подсветка зельеварни: зелёная - готово, оранжевая - варится, по линии обзода),
**NoBob** (без покачивания рук и предметов в руках при ходьбе и беге).
**Movement:** AutoSprint.
**HUD:** **Pepe (лягушонок в шапке меню)**, **LowHealth**, Interface, Watermark, **Biome**, ModuleList, Info, ArmorHUD, PotionHUD,
ItemCounter, Cooldowns, **AirBar**, **PingAlert**, **PingGraph**, **DayPhase**, Keystrokes, **Server Info**, **Saturation**, **Durability Warning**, **Notifications**,
**InventoryHUD**, **SessionStats** (время, блоки, убийства, смерти, путь), **ComboHUD** (комбо и дальность), **VoidWarning** (предупреждение о вакууме).
**NoRender**, **Utility** (**Waypoints**, **CoordCopy** (копирование координат в буфер обмена), **Death Info**, **LogoutSpots**, **TotemPops**, **ChatTimestamps**, **ChatESP** - подсветка важных сообщений в чате), **Optimization** (отдельные кнопки).
**Menu:** настройки меню (язык, масштаб, тема) и Interface (цвет, шрифт, скругление).

### Интерфейс
- Гладкий шрифт **Inter** (поддерживает русский) - в меню и HUD. Вернуть пиксельный: Interface -> «Шрифт» -> Minecraft.
- Скруглённые плашки и мягкие тени (Interface -> «Скругление углов», «Мягкие тени»), анимации в меню.
- Лягушонок Pepe в меню один - по центру шапки; HUD-лягушонок прячется, пока меню открыто.

## Если игра не запускается / не компилируется
Сборка проверяется GitHub Actions на каждом коммите. Рискованные места (API 1.21.11): `KeyMapping.Category.MISC`, `VanillaHudElements.*`, `MouseButtonEvent/KeyEvent`,
`GuiGraphics.blit` (PepeBackground), `getCooldownPercent` (Cooldowns). Миксины необязательные: неподошедший только пишет предупреждение в лог.
