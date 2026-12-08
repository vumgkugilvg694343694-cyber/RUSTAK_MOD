# Rust AK (Fabric 1.21.11, Yarn)

АК-47 в стиле Rust. Хитскан, 450 выстр/мин, магазин 30, перезарядка 2.5 с, отдача и разброс растут в очереди, хедшот x2.

## Управление
- ПКМ (держать) — автоматический огонь
- R — перезарядка (нужны предметы «Патроны 5.56» в инвентаре)

## Крафт
- АК-47: `III / WRW / W__` (I = железо, W = доски, R = редстоун)
- Патроны: порох + железный самородок + медный слиток = 8 шт.

## Сборка
1. Открой https://fabricmc.net/develop, выбери 1.21.11, сверь версии с `gradle.properties`.
2. Нужна Gradle wrapper: скопируй папку `gradle/` и файлы `gradlew`, `gradlew.bat` из шаблона с сайта выше (или `gradle wrapper`).
3. `./gradlew build` → jar в `build/libs/`.

## Если не компилируется (API менялся в 1.21.9–1.21.11)
- `player.getEntityWorld()` → `getServerWorld()` / `getWorld()`
- `target.timeUntilRegen` → другое имя поля
- `KeyBinding.Category.create(...)` → `KeyBinding.Category.GAMEPLAY`
- `player.playSoundToPlayer(...)` → удали строку (это только звук хитмаркера)
- `SoundEvents.X.value()` → убери `.value()`, если константа уже `SoundEvent`

Баланс — константы в начале `GunHandler.java`. Текстуры — оригинальные заглушки; свои кладутся в `assets/rustak/textures/item/`.
