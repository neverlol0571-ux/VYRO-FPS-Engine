# VYRO FPS Engine

# Полная документация на русском

**VYRO FPS Engine — клиентский Fabric-мод для Minecraft Java 1.21.11 с инструментами производительности, подробным HUD, навигацией, PvP/PvE-индикаторами и адаптивным управлением дополнительной нагрузкой.**

Проект в первую очередь ориентирован на Android ARM64 и запуск через MojoLauncher, но собирается как обычный клиентский Fabric-мод. Основная задача — дать игроку понятные инструменты контроля состояния игры и постепенно уменьшать лишнюю нагрузку, не ломая Minecraft, Sodium и другие моды.

> **Важно о производительности:** наличие оптимизатора не означает гарантированного прироста FPS. Часть функций собирает диагностику, часть ограничивает только фоновые задачи самого VYRO. Реальные результаты необходимо проверять на целевом устройстве в одинаковых игровых сценах.

---

## Содержание

- [Совместимость и установка](#совместимость-и-установка)
- [Быстрый старт и управление](#быстрый-старт-и-управление)
- [Все игровые функции](#все-игровые-функции)
  - [PvP](#pvp--боевые-индикаторы-и-управление)
  - [PvE и выживание](#pve-и-выживание)
  - [Интерфейс и HUD](#интерфейс-и-hud)
  - [Производительность](#производительность-и-диагностика)
- [VYRO Neural Adaptive Engine](#vyro-neural-adaptive-engine-vnae)
- [Команды диагностики](#команды-диагностики)
- [Как устроена оптимизация](#как-устроена-оптимизация)
- [Ограничения и честная совместимость](#ограничения-и-честная-совместимость)
- [Сборка и проверка](#сборка-и-проверка)

---

## Совместимость и установка

| Компонент | Поддерживаемая цель |
|---|---|
| Minecraft Java | **1.21.11** |
| Загрузчик | **Fabric** |
| Java | **JDK 21** |
| Основная платформа | Android ARM64 |
| Мобильный лаунчер | MojoLauncher |
| Тип мода | Клиентский |

### Установка

1. Установите Fabric Loader для Minecraft Java 1.21.11.
2. Убедитесь, что выбранная конфигурация запуска использует Java 21.
3. Поместите собранный файл VYRO FPS Engine JAR в папку `mods` нужного экземпляра игры.
4. Запустите игру через Fabric-профиль.
5. Откройте меню VYRO клавишей **G** (по умолчанию) и настройте нужные модули.

VYRO не заменяет Fabric Loader, Sodium или другие моды оптимизации. Не удаляйте существующие моды только ради установки VYRO.

---

## Быстрый старт и управление

| Клавиша по умолчанию | Действие |
|---|---|
| **G** | Открыть или закрыть главное меню VYRO |
| **M** | Открыть список точек и навигацию |
| **N** | Быстро открыть ввод координат новой точки |
| **[** | Выбрать предыдущую точку маршрута |
| **]** | Выбрать следующую точку маршрута |
| **K** | Добавить последнюю сохранённую точку смерти в список меток |

Клавиши можно переназначить в стандартных настройках управления Minecraft в категории VYRO.

### Главное меню

Меню разделено на четыре категории:

- **PvP** — боевые индикаторы, экипировка и автоматический бег.
- **PvE** — информация о блоках, выживании, добыче и навигации.
- **Интерфейс** — оформление, расположение и масштаб HUD, профили и поиск.
- **Производительность** — FPS, микрофризы, память, чанки, сущности и диагностика.

Встроенный поиск фильтрует функции по названию, описанию, идентификатору и категории. Переключатель функции меняет её фактическое состояние, а не только внешний вид кнопки. Настройки интерфейса сохраняются в конфигурации VYRO.

---

# Все игровые функции

В меню зарегистрировано **36 модулей**. Ниже приведены их полные названия, назначение и влияние на игровой процесс. HUD-функции отображают информацию поверх игры и не меняют серверные правила или состояние мира, если прямо не указано обратное.

## PvP — боевые индикаторы и управление

### 1. Armor HUD — индикатор прочности каждой части брони
Отдельно показывает состояние шлема, нагрудника, поножей и ботинок. Игрок может заранее заметить, какая часть комплекта скоро сломается, и вовремя заменить её. Модуль читает экипировку локального игрока и выводит значения на HUD; броню автоматически не чинит и не меняет.

### 2. Weapon HUD — индикатор предмета в основной руке
Отображает предмет, находящийся в основной руке, и его оставшуюся прочность, если предмет изнашивается. Помогает следить за мечом, инструментом или другим экипированным предметом, не открывая инвентарь.

### 3. Offhand HUD — индикатор предмета во второй руке
Показывает предмет во второй руке, количество предметов в стеке и прочность, если она применима. Полезен для контроля щита, тотема и других предметов второй руки. Не переставляет предметы и не управляет инвентарём.

### 4. Potion Tracker — отслеживание активных эффектов зелий
Выводит активные эффекты игрока, уровень эффекта и оставшееся время действия. Эффекты с малым временем до завершения выделяются цветом. Это помогает понимать, когда заканчивается скорость, сила, сопротивление или другой эффект; модуль не продлевает эффекты и не использует зелья автоматически.

### 5. CPS Counter — счётчик кликов в секунду
Отдельно отображает частоту зарегистрированных нажатий левой и правой кнопки мыши за скользящее окно примерно в одну секунду. Это только измеритель ввода: он не увеличивает скорость кликов, не генерирует нажатия и не автоматизирует атаки.

### 6. Reach Display — отображение расстояния до цели
Показывает расстояние от локального игрока до существа, на которое сейчас наведён прицел. Значение помогает оценивать дистанцию в обычной игре. **Модуль не увеличивает дальность удара, не меняет reach, не подменяет попадания и не отправляет дополнительные пакеты.**

### 7. Target Info — информация о цели под прицелом
Если прицел наведён на живое существо, панель показывает его обычные клиентские данные: имя, текущее и максимальное здоровье, броню и расстояние до игрока. Индикатор здоровья помогает визуально оценить состояние цели. Модуль не сканирует скрытые сущности, не ищет игроков за стенами и не раскрывает серверные данные, которых клиент не получил.

### 8. Hit Indicator — визуальное подтверждение попадания
Кратковременно подсвечивает центральный индикатор при обнаружении обычной клиентской анимации получения урона у существа под прицелом. Это визуальная обратная связь, а не система регистрации серверного урона: сетевые задержки и особенности синхронизации могут влиять на момент отображения.

### 9. Totem Counter — счётчик тотемов бессмертия
Подсчитывает тотемы бессмертия в доступных слотах инвентаря игрока и выводит общее количество. Помогает быстро оценить запас тотемов. Не использует их и не перемещает по слотам.

### 10. Combat Timer — таймер боевого состояния
Показывает локальный десятисекундный отсчёт после наблюдаемого боевого события: получения урона игроком либо обнаружения обычной анимации урона у существа под прицелом. Таймер нужен как ориентир для игрока; он не определяет серверный combat-tag и не гарантирует совпадение с правилами конкретного сервера.

### 11. Attack Cooldown — индикатор перезарядки атаки
Показывает прогресс стандартной перезарядки атаки Minecraft в процентах и полосой. Позволяет видеть, когда обычная атака игрока готова нанести полный урон. Модуль не ускоряет перезарядку и не меняет боевую механику.

### 12. Auto Sprint — автоматический бег с режимом ходьбы
Помогает поддерживать обычный спринт, когда игрок удерживает движение вперёд и соблюдены игровые условия. Двойное нажатие клавиши движения вперёд в коротком интервале переключает режим ходьбы. Автобег не активируется при приседании, езде верхом, в режиме наблюдателя, при недостаточном уровне голода или столкновении по горизонтали. Модуль управляет только локальным состоянием спринта через обычные механизмы клиента; не подделывает движение и не обходит ограничения сервера.

---

## PvE и выживание

### 13. Block Inspector — анализатор блока под прицелом
Показывает название блока, на который направлен прицел, и его координаты X/Y/Z. Данные обновляются с ограниченной частотой и кэшируются, пока игрок смотрит на тот же блок. Модуль не обходит чанки, не загружает новые области и не показывает блоки сквозь стены.

### 14. Food Status — индикатор голода и насыщения
Отображает уровень голода по шкале 0–20 и запас насыщения. При низком голоде появляется заметное предупреждение. Это помогает оценивать состояние выживания и вовремя поесть; еду модуль не использует.

### 15. Oxygen Status — индикатор запаса воздуха под водой
Показывает оставшийся запас воздуха в процентах и полосой, когда игрок находится под водой и воздух расходуется. При критически низком запасе индикатор меняет цвет. Модуль не пополняет кислород и не меняет механику дыхания.

### 16. Mount Status — состояние ездового существа
Когда игрок находится верхом, панель показывает имя существа, приблизительную горизонтальную скорость и здоровье, если существо имеет шкалу здоровья. Позволяет следить за состоянием лошади или другого подходящего транспорта. Не управляет животным автоматически.

### 17. Smart Farm — помощник по зрелости растений
Проверяет только возрастной параметр блока, на который непосредственно наведён прицел. Показывает текущую стадию роста и сообщает, готово ли растение к сбору. Не сканирует фермы, не ускоряет рост, не меняет блоки и не собирает урожай автоматически.

### 18. Mining Helper — помощник по добыче блоков
Ведёт локальную статистику успешно добытых игроком блоков. Это персональная статистика добычи, а не автоматическое копание: модуль не ломает блоки, не ускоряет инструмент и не меняет скорость добычи.

### 19. Durability Warning — предупреждение о критической прочности
Отслеживает прочность предмета в основной руке, второй руке и надетой брони. Предупреждение появляется, когда остаточная прочность достигает 20% или ниже. Помогает заметить износ до поломки; предметы не заменяются автоматически.

### 20. Death Coordinates — сохранение координат последней смерти
Сохраняет координаты последней локально наблюдаемой смерти в текущем измерении и показывает их на HUD. Данные хранятся в локальном конфигурационном файле. Координаты можно добавить в список точек клавишей **K**. Метка не переносится автоматически в другое измерение и не использует серверные данные.

### 21. Waypoints & Navigation — точки маршрута и навигация
Позволяет сохранять до 256 локальных точек с названием и координатами, выбирать активную точку и ориентироваться по направлению и расстоянию. Точки сохраняются между запусками игры. Можно быстро переключаться между точками клавишами **[** и **]**, а также добавлять координаты через экран меток или быстрый ввод. Метки привязаны к измерению, в котором были созданы.

### 22. Dynamic Hand Light — динамическое освещение предмета в руке
Передаёт состояние включения совместимому моду динамического освещения **LambDynamicLights**. При наличии и корректной работе совместимого мода предмет в руке может давать динамический свет по правилам этого мода. Сам VYRO не заменяет движок освещения Minecraft и не обещает динамический свет без установленной совместимой реализации.

---

## Интерфейс и HUD

### 23. FPS Counter — счётчик кадров в секунду
Показывает текущее значение FPS над панелью быстрого доступа. Цветовое оформление помогает быстро заметить низкую частоту кадров. Это значение клиента Minecraft, а не измерение времени выполнения GPU и не гарантия плавности каждого кадра.

### 24. Readiness Panel — панель готовности игрока
Компактная панель показывает здоровье локального игрока, уровень брони, сетевой пинг (если он доступен клиенту) и состояние прочности четырёх частей брони. Значения обновляются с ограниченной частотой, чтобы не выполнять лишние вычисления каждый кадр. Панель не анализирует других игроков.

### 25. HUD Editor — редактор расположения элементов интерфейса
Позволяет менять расположение поддерживаемых панелей VYRO перетаскиванием и сохранять выбранную раскладку. Это влияет на положение элементов интерфейса, а не на положение объектов в игровом мире. Редактор не изменяет стандартные игровые координаты HUD Minecraft.

### 26. HUD Scale — масштаб интерфейса VYRO
Меняет масштаб панелей VYRO независимо от стандартного масштаба интерфейса Minecraft. Это помогает подобрать читаемый размер на небольшом экране телефона или на большом дисплее. Масштабирование не меняет разрешение игры и не снижает графическую нагрузку рендера мира.

### 27. Keybind Manager — управление клавишами VYRO
Позволяет переназначить клавиши открытия меню, меток и навигационных действий. Изменения относятся к горячим клавишам VYRO и не должны менять назначения игровых действий Minecraft.

### 28. Quick Profiles — быстрые профили PvP, PvE и Survival
Позволяет быстро переключать наборы настроек интерфейса и модулей под разные сценарии игры: PvP, PvE или выживание. Профиль меняет состояние функций VYRO, а не правила сервера, характеристики персонажа или настройки Sodium. При ручном изменении отдельных переключателей используется пользовательская конфигурация.

### 29. Module Search — поиск модулей
Поле поиска в меню фильтрует список по названию, описанию, внутреннему идентификатору и категории. При активном поисковом запросе результаты ищутся по всем категориям; пустая строка сохраняет выбранную категорию. Функция упрощает навигацию по большому списку модулей.

### 30. Minimal HUD — минимальный интерфейс VYRO
Скрывает второстепенные панели VYRO, чтобы освободить обзор игрового мира. Счётчик FPS и стандартный HUD Minecraft сохраняются. Режим не отключает стандартный интерфейс Minecraft и не меняет настройки графики.

---

## Производительность и диагностика

### 31. Smart FPS Control — адаптивное управление дополнительной нагрузкой
Анализирует доступные VYRO интервалы кадров и состояние памяти JVM, затем регулирует бюджет необязательных фоновых задач самого мода. При сильной нагрузке дополнительные задачи замедляются или приостанавливаются; при стабильной работе бюджет может постепенно восстановиться. Контроллер не переписывает настройки Sodium, не меняет дальность прорисовки сам по себе и не вмешивается в физику, сеть или игровой мир.

### 32. Freeze Monitor — монитор микрофризов и длинных кадров
Собирает интервалы между кадрами, показывает длинные кадры и статистику задержек в скользящем окне. Помогает заметить рывки даже тогда, когда средний FPS выглядит нормальным. Измерения зависят от видимости HUD и особенностей клиентского цикла; это не GPU-профайлер и не точный анализ времени вывода кадра на экран.

### 33. Chunk Optimizer — планировщик анализа загруженных чанков
Отслеживает жизненный цикл уже загруженных клиентом чанков и ставит ограниченные задачи на анализ их компактных метаданных. Работа распределяется по небольшим временным срезам, приоритет зависит от близости чанка и направления движения. Очередь и кэш ограничены по размеру; устаревшие задачи отбрасываются при смене мира или выгрузке чанка.

**Что это меняет в игре:** модуль организует фоновую работу VYRO и предоставляет диагностические сведения о загруженных чанках. Он не запрашивает новые чанки, не предзагружает невидимую карту, не строит новые меши, не заменяет Sodium и не отключает рендеринг блоков. Профили секций — моментальные диагностические снимки, а не достоверная карта текущего состояния каждого блока.

### 34. Memory Monitor — монитор памяти JVM
Показывает использование кучи Java и приблизительную степень давления на память. Помогает замечать приближение к высокой загрузке памяти и сопоставлять его с длинными кадрами. Монитор не очищает память принудительно, не увеличивает выделенную лаунчером кучу и не меняет параметры запуска JVM.

### 35. Entity Load Monitor — монитор количества сущностей
С заданной периодичностью считывает агрегированное количество сущностей и игроков из клиентского мира. Показывает текущие значения, среднее и максимум по недавнему окну наблюдений, а также стоимость самого измерения. Используются агрегированные счётчики — модуль не обходит все сущности каждый кадр, не сохраняет их координаты и не раскрывает скрытых игроков.

### 36. MiniMap — мини-карта исследованной области
Отображает компактный обзор поверхности вокруг игрока по уже загруженным клиентом чанкам и показывает локальные метки маршрута. Обновление распределяется по нескольким тикам и ограничивается адаптивным бюджетом дополнительной работы. Для поиска чанков используется режим без их принудительной загрузки: неизвестные или ещё не загруженные участки остаются пустыми. Мини-карта не раскрывает скрытые области, не загружает дальние чанки и не является рентгеном.

---

## VYRO Neural Adaptive Engine (VNAE)

**VNAE — это экспериментальная система адаптации нагрузки и рекомендаций графических настроек.** В текущей реализации это не полноценная нейросеть, которая самостоятельно обучается во время игры. Основу составляет детерминированный контроллер с ограниченной телеметрией и строгими правилами безопасности.

### Что уже реализовано

- Сбор ограниченного окна интервалов кадров без скриншотов и буферов изображений.
- Фиксированный буфер наблюдений на 120 значений.
- Периодический расчёт статистики и давления памяти, а не тяжёлые вычисления каждый кадр.
- Четыре режима политики: производительность, сбалансированный, осторожный и критический.
- Немедленное снижение дополнительной нагрузки при ухудшении кадров или давления памяти.
- Постепенное восстановление бюджета после серии стабильных проверок, чтобы режим не переключался туда-сюда от единичного скачка.
- Возможность включать и выключать систему вручную.
- Консервативный советник графических настроек.
- Транзакционное применение одного разрешённого изменения за раз с проверкой результата и откатом при заметном ухудшении.

### Какие настройки VNAE может менять

Через явную команду применения и только при включённой системе допускается изменение одного шага одной из разрешённых графических настроек:

- качество облаков;
- плотность частиц;
- дальность прорисовки.

Перед изменением сохраняется исходное значение. После изменения собирается новое окно измерений кадров. Если p95 интервалов кадров ухудшается сильнее допустимого порога (большее из 5% или 1 мс), изменение откатывается. Исходные значения также можно восстановить вручную.

VNAE не должен менять настройки незаметно в фоне. Он не изменяет настройки Sodium через внутренние API, не меняет дальность симуляции, физику, сущности, сетевые пакеты или состояние мира.

### Инфраструктура локальной модели

В проекте подготовлена provider-neutral инфраструктура для будущего локального inference и нативный мост. Это **не означает, что готовая нейросетевая модель уже включена в мод или работает на Android**: веса модели пока не поставляются, а реальная работа на целевом устройстве требует отдельной проверки. До подтверждения совместимости Android inference не считается активной функцией оптимизации.

Предусмотренные ограничения среды модели: учёт памяти до 1 ГиБ, предварительное резервирование памяти, один низкоприоритетный worker, один запрос одновременно, пауза между запросами и отключение после повторных ошибок. Этот лимит относится к будущей модели и не должен прибавляться к heap JVM без учёта общей памяти Android-процесса.

### Команды VNAE

- `/vyrofps ai on` — включить VNAE.
- `/vyrofps ai off` — выключить VNAE и запросить восстановление исходных графических значений.
- `/vyrofps ai status` — показать состояние системы.
- `/vyrofps ai apply` — применить один разрешённый шаг рекомендации, если система готова.
- `/vyrofps ai restore` — восстановить сохранённые исходные значения.

VNAE выключен по умолчанию. Отключение, выход из мира и завершение клиента инициируют восстановление сохранённых значений.

---

## Команды диагностики

Все команды вводятся в игровом чате:

| Команда | Что показывает |
|---|---|
| `/vyrofps status` | Состояние клиента, память, интервал клиентского цикла и мир |
| `/vyrofps mods` | Список загруженных Fabric-модов |
| `/vyrofps compatibility` | Обнаруженные семейства модов оптимизации и заметки совместимости |
| `/vyrofps stutter` | Интервалы кадров, длинные кадры и наблюдения памяти |
| `/vyrofps health` | Сводка давления на кадры и память |
| `/vyrofps entities` | Агрегированное количество сущностей и игроков, средние/максимумы и стоимость выборки |
| `/vyrofps diagnostics` | Общий снимок runtime, памяти, кадров, сущностей, мира и планировщика |
| `/vyrofps chunks` | Индекс чанков, очередь, кэш, профили секций и статистика обработки |
| `/vyrofps scheduler` | Очередь фоновых задач, бюджет, время ожидания и длительность срезов |
| `/vyrofps scheduler on` | Разрешить необязательные задачи VYRO |
| `/vyrofps scheduler off` | Приостановить необязательные задачи VYRO |
| `/vyrofps report` | Сформировать объединённый диагностический отчёт |

Некоторые визуальные элементы и измерители можно отключить в меню, чтобы сравнить поведение игры без дополнительной телеметрии.

---

## Как устроена оптимизация

### Кооперативный планировщик фоновых задач

VYRO использует ограниченную очередь задач и короткие временные срезы на клиентском потоке. Это позволяет не запускать всю необязательную работу одним большим пакетом в одном тике.

- Ограниченное число ожидающих задач.
- Ограниченное число срезов работы за тик.
- Общий бюджет времени на необязательные задачи.
- Отдельный предел времени на один срез.
- Учёт времени ожидания, длительности срезов, ошибок и превышений бюджета.
- Адаптация бюджета по недавним интервалам кадров и состоянию памяти.
- Очистка устаревших задач при смене мира.
- Ограниченные структуры очередей и кэша, чтобы объём служебных данных не рос бесконечно.

Планировщик кооперативный: задача должна сама проверять дедлайн. Он не может принудительно остановить произвольный код в середине операции.

### Ограничение работы с чанками

Индекс чанков использует события загрузки/выгрузки Fabric. Обработка выполняется для чанков, уже присутствующих в клиентском мире. При выборке запрашивается только FULL-чанк с отключённой принудительной загрузкой. Профилирование ограничено временным бюджетом и может пропустить измерение, если времени недостаточно.

### Телеметрия кадров и сущностей

Измерители собирают компактные числовые наблюдения и используют фиксированные буферы. Это снижает количество временных объектов и не требует обхода полного списка сущностей каждый кадр. Измерения предназначены для диагностики и управления собственными фоновыми задачами VYRO, а не для заявления о гарантированном FPS.

---

## Ограничения и честная совместимость

1. VYRO — клиентский мод. Серверные механики и правила игры остаются под контролем сервера.
2. Мод не должен дублировать или ломать функции Sodium и других оптимизаторов.
3. VYRO не меняет графические настройки автоматически без явного действия пользователя.
4. Чанки не запрашиваются и не загружаются ради мини-карты или фонового анализа.
5. Не используются X-Ray, ESP, скрытое отслеживание игроков, изменение reach, автоматические атаки, обход античита или манипуляция серверным состоянием.
6. Телеметрия не должна сохранять скриншоты, чат, сетевые пакеты, учётные данные или координаты других игроков.
7. Измеренный интервал клиентского цикла не равен FPS; CPU-время прохода рендера не равно времени выполнения GPU.
8. Успешная сборка CI подтверждает компиляцию и упаковку JAR, но не гарантирует запуск на конкретной модели телефона.
9. До отдельной проверки на MojoLauncher и целевом Android-устройстве нельзя утверждать, что достигнуты 40/60 FPS или устранены все микрофризы.

---

## Сборка и проверка

Проект использует Gradle, Fabric Loom и JDK 21. GitHub Actions выполняет сборку и автоматические тесты. Готовый мод JAR появляется в `build/libs/` в артефактах соответствующего успешного workflow.

### Что проверяет CI

- компиляцию Java-кода;
- сборку Fabric-мода;
- автоматические unit-тесты вспомогательных компонентов;
- проверку отдельных алгоритмов планировщика, очередей, кэшей и VNAE.

### Что CI не может подтвердить

- фактический FPS на телефоне;
- отсутствие микрофризов на конкретном сервере;
- совместимость со всеми версиями Sodium и сторонними модами;
- работу нативного inference на Android;
- реальное поведение графических настроек на MojoLauncher.

Для честного сравнения производительности нужно запускать одинаковый мир/сервер, одинаковые настройки и одинаковую сцену, затем сравнивать VYRO и измерения без его дополнительных функций.

---

## Лицензия

Проект распространяется по лицензии MIT. Подробности — в файле [LICENSE](LICENSE).

VYRO FPS Engine — независимый проект сообщества и не связан с Mojang Studios или Microsoft.

---

# English documentation

**Android-first Fabric diagnostics and compatibility foundation for Minecraft Java 1.21.11.**

VYRO FPS Engine targets Android Java launchers and existing Fabric modpacks. Stability and compatibility take priority over aggressive tuning.

## Target profile

- Minecraft Java: **1.21.11**
- Mod loader: **Fabric**
- Target environment: Android ARM64 / MojoLauncher
- Graphics stack observed in the supplied log: Qualcomm Adreno 710, Freedreno/KGSL, OpenGL 4.6
- Existing optimization mods observed: Sodium, Sodium Extra, Lithium, ModernFix, FerriteCore, ImmediatelyFast, EntityCulling, MoreCulling, BadOptimizations, Dynamic FPS, Krypton and Clumps.

The device log reports a Xiaomi model identifier `2607DPC18G`; the retail device name is not inferred from that identifier.

## Implemented

- Client-only Fabric entrypoint and read-only platform/JVM diagnostics.
- Rolling client-loop interval and HUD frame-interval telemetry.
- Low-frequency entity-load telemetry using the target ClientWorld aggregate count APIs (sampled once per second; reports current counts plus average/maximum across the latest 60 samples and sampling cost; fixed primitive ring buffers; no entity iteration or retention).
- CPU-side duration sampling for Fabric's main world-render pass.
- Heap usage snapshots and conservative pressure labels.
- Loaded Fabric mod inventory and read-only compatibility overview.
- Fair-play local readiness overlay using only the local player's normal client-visible state.
- PvP Combat Timer: a 10-second local countdown refreshed by the local player taking damage or a crosshair-targeted living entity entering its normal hurt animation; no attack reach, packets, or server state are modified.
- Cooperative VYRO task scheduler:
  - bounded queue (32 tasks);
  - maximum two short task slices per client tick;
  - approximately 1 ms scheduling budget per tick;
  - records actual slice duration, queue wait until first execution, budget overruns, queue high-water mark, failures and rejected submissions;
  - adapts only VYRO's optional-work budget to recent smoothed HUD frame intervals and fresh heap-pressure samples; severe frame or heap pressure pauses optional slices, while stale samples use a conservative fallback;
  - includes automated JUnit tests for budget thresholds, stale samples, combined pressure, and bounded-cache eviction/invalidation;
  - clears queued work when the client world changes;
  - catches and reports task exceptions; can be paused with a command.
- Generic access-ordered cache utility with both entry-count and estimated-byte limits, plus eviction accounting.
- Client chunk lifecycle index using Fabric load/unload events. It tracks packed coordinates, bounds tracked and pending entries, and processes candidates by current distance plus a small movement-direction bonus in bounded scheduler slices. For each candidate it retrieves only an already-loaded FULL chunk with `create=false` on the client thread, then captures a compact immutable summary of section emptiness and random block/fluid tick flags. The summary cache is bounded and invalidated on unload/world change. `/vyrofps chunks` also reports the age of the latest sample so an old profile is not mistaken for live data. Fabric's client block-break event covers the local player's successful break, not arbitrary server-sent block changes; there is no general public Fabric event for every client-world block-state update in the target API. VYRO therefore does not pretend this cache is fully fresh and does not add a broad, fragile Mixin. No live chunk/section objects are retained, no individual block states are read, and rendering is untouched. These point-in-time profiles are diagnostics only and are never used to cull or skip rendering.
- Commands:
  - `/vyrofps status` — runtime, heap, client-loop interval and world state.
  - `/vyrofps mods` — loaded mod inventory.
  - `/vyrofps compatibility` — detected optimization-mod families and compatibility notes.
  - `/vyrofps stutter` — rolling HUD frame-interval, long-frame and heap observations.
  - `/vyrofps health` — read-only frame/heap pressure summary.
  - `/vyrofps entities` — current entity/player counts plus 60-sample averages/maxima and sampling cost.
  - `/vyrofps diagnostics` — combined runtime, heap, client-loop, world-pass, frame, entity-load, and scheduler snapshot.
  - `/vyrofps chunks` — bounded index, pending work, cache use, lifecycle counters, section-profile samples, and deadline-bounded priority-scan telemetry.
  - `/vyrofps scheduler` — scheduler queue, adaptive budget mode, queue wait, actual slice durations, budget overruns, and execution counters.
  - `/vyrofps scheduler on|off` — enable or pause optional VYRO tasks.
  - `/vyrofps report` — combined diagnostic report.

**Important:** chunk indexing and section profiles are metadata/diagnostics groundwork, not chunk mesh preparation or a direct FPS optimization. Section profiles are point-in-time summaries and are never treated as authoritative render data. It does not request chunks, preload unseen terrain, or replace Sodium's renderer.

- In-menu Module Search: live filtering by module name, description, ID, and category; an active query searches across all categories, while an empty query preserves the selected category.\n\n- Smart Farm growth advisor: a small HUD card reads only the currently crosshair-targeted age-based block state and reports its growth stage or harvest-ready state. It performs no chunk scan, block update, or automated harvesting.\n\n## Measurement limitations

Client tick intervals are not FPS. HUD frame intervals are observations taken while the HUD is visible, not GPU timings or exact presentation timestamps. Main world-pass duration is CPU-side wall time between Fabric render events; it is not GPU execution time or whole-frame time. Validate measurements with Sodium and the target launcher before drawing performance conclusions.

## Compatibility policy

1. No mixins into Sodium or other optimization mods in the current implementation.
2. Do not duplicate features already provided by installed mods.
3. Do not silently lower render distance, simulation distance, resolution, or visual quality.
4. Detect Android limitations gracefully; desktop-only OSHI probes and PCI/desktop GPU enumeration are not required.
5. Collect diagnostics before enabling adaptive behavior.
6. Treat warnings from another mod as compatibility findings, not as permission to patch that mod.
7. A shared feature category is not automatically a mod conflict.

## Planned engineering milestones

- Renderer-level frame-time monitoring validated with Sodium.
- Staged client-side preparation of already-received chunks, using the cooperative scheduler and a lifecycle-safe bounded cache.
- Network/stutter attribution and optional-work recovery.
- Tick-stall attribution and chunk/world-load diagnostics.
- Optional adaptive controller, disabled until measurements and explicit user opt-in.
- Compact in-game frame and JVM heap HUD monitors (toggle independently in the Performance category; telemetry text refreshes twice per second).\n- Full diagnostics screen and exportable report.
- Device testing on the target Android launcher before any performance claims.

## Build and validation

The project uses JDK 21 and Fabric Loom. GitHub Actions builds the project on the configured CI runner and produces a Fabric mod JAR in `build/libs/`.

A successful CI build confirms compilation and packaging, **not** successful loading on the target phone. On-device launch and compatibility testing are still required.

## License

MIT. See [LICENSE](LICENSE).

---

VYRO FPS Engine is an independent community project and is not affiliated with Mojang or Microsoft.


## Mobile-safe defaults (0.2.1 hotfix)

The HUD overlays and all periodic chunk/entity/frame sampling are disabled by default. This is intentional: the first 0.2.0 build added client-thread background chunk profiling and extra HUD drawing, which can cost CPU time and cause frame-time spikes on mobile devices. The mod currently provides command-driven diagnostics and compatibility inventory; it does not claim to increase FPS until measured on target hardware. Re-enable visual overlays only when needed after testing with `/vyrofps hud on` and `/vyrofps fieldhud on` (where registered in a future opt-in build).


## VYRO Neural Adaptive Engine (VNAE) — foundation

See [VNAE architecture and memory contract](docs/VNAE-architecture.md) for the full design.

VNAE is a staged local adaptive-performance subsystem. Its first implementation is a tiny deterministic controller, not a resident language model:

- `/vyrofps ai on|off|status` enables, disables, or reports it. It is OFF by default.
- A no-draw HUD callback records primitive frame-interval samples only while enabled; it does not capture screenshots or allocate image buffers.
- A fixed 120-sample ring buffer bounds telemetry. Percentile sorting and heap sampling run at most once per second, not every frame.
- Four policy tiers (performance, balanced, conservative, critical) throttle only VYRO-owned optional work. Downgrades are immediate; recovery requires eight healthy evaluations to prevent oscillation.
- Critical frame-time or heap pressure pauses optional VYRO work. The controller never changes vanilla/Sodium settings, chunks, entities, physics, networking, or other mods.
- The model provider and weights are not bundled yet. A provider-neutral inference host now exists with a 1 GiB accounted-memory ceiling, pre-load reservation, one low-priority worker, one in-flight request, a 15-second cooldown, typed graphics-only proposals, and automatic unload after repeated inference failures. This is runtime infrastructure, not a loaded neural model. See [VNAE model runtime](docs/VNAE-model-runtime.md).

### VNAE data and safety contract

Allowed future inputs: aggregate frame-time and heap statistics, client-loaded chunk metadata, coarse visibility metrics exposed by supported APIs, graphics-option values, and mod compatibility inventory. Do not retain screenshots, raw player/entity positions, chat, account identifiers, or network payloads. Do not infer hidden/off-screen player locations. No X-ray/ESP, combat assistance, anti-cheat bypass, entity deletion, or manipulation of authoritative world state.

### Planned stages

1. **Foundation (current):** bounded telemetry, deterministic pressure policy, opt-in switch, tests.
2. **Safe adaptive settings:** reversible changes only to documented graphics options, with saved originals, hysteresis, per-setting limits, and instant restore.
3. **Renderer-aware optimization:** supported renderer/Fabric APIs only; no Sodium internals or broad fragile Mixins. Never cull gameplay-relevant entities or alter world simulation.
4. **Optional local model:** evaluate small quantized models on target ARM64/Adreno hardware. The model proposes profiles; a strict validator and deterministic policy decide whether proposals are safe and affordable. If inference increases frame-time p95, it is suspended.
5. **Device validation:** compare identical scenes and settings with VNAE OFF/ON in MojoLauncher. No FPS or micro-stutter improvement is claimed until measured on-device.

The configured 4 GiB game heap remains the launcher allocation. The future model's 1 GiB budget must be accounted for separately in process/native memory and Android total-memory pressure; it must never be added blindly to the JVM heap.


### VNAE graphics advisor status

The deterministic graphics advisor ranks one conservative recommendation from frame-time and heap pressure: cloud quality, particle density, or render distance. It remains OFF by default. When explicitly enabled, `/vyrofps ai apply` can change only one allowlisted visual option by one step. The transaction records the original value and blocks another change until verification completes. The Minecraft adapter uses public GameOptions/SimpleOption APIs and does not access Sodium internals. CI tests cover the transaction boundary; actual rollback behavior and performance still require target-device validation.


### Reversible settings transactions and automatic verification

VNAE supports one-step changes to an explicit visual-settings allowlist: clouds, particles, and render distance. Each successful change starts a fresh 60-frame-interval measurement window. The transaction compares post-change p95 against the pre-change baseline and rolls back if it exceeds the larger of 5% or 1 ms. The original user values remain available to `/vyrofps ai restore`; `/vyrofps ai off`, world disconnect, and client shutdown also request restoration. The sampler uses fixed primitive arrays rather than allocating a new sort array each second. These checks are based on client-observed frame intervals, not GPU timestamps, and are not a guarantee of higher FPS. See [VNAE settings transactions](docs/VNAE-settings-transactions.md) and [automatic verification](docs/VNAE-auto-verification.md).


### Explicit VNAE graphics adjustment

The Minecraft 1.21.11 adapter uses public GameOptions/SimpleOption APIs for clouds, particles, and view distance. VNAE never changes these settings in the background. After enabling VNAE and allowing its frame-time window to warm up, `/vyrofps ai apply` may apply **one** advisor-selected step. The setting is automatically evaluated after 60 fresh frame intervals and rolled back if the measured p95 regresses beyond the configured tolerance. `/vyrofps ai restore` restores the original values; disabling VNAE, disconnecting from a world, and client shutdown also request restoration. The adapter is client-thread-only and does not access Sodium internals. This is a conservative first integration, not proof of an FPS gain; compare identical scenes on the target device.


### Correlated live pressure assessment

The combined diagnostics report now places five coarse signals side by side: visible-HUD frame-interval p95, JVM heap pressure, VYRO optional-task queue/overruns, pending client-loaded chunk metadata work, and aggregate entity count. It labels coincident signals as investigation leads only; thresholds are device-independent heuristics, entity count alone is not evidence of lag, and client-loop/world-pass measurements are not tick/GPU timings. This section is observational and does not change graphics settings or gameplay.
