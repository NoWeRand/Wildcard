package com.fakie.wildcard.card;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Authoritative registry of all cards from the modifier prompt.
 * Codes match the prompt notation (S1..S15, R1..R36, E1..E34, L1..L13, A1..A7).
 */
public final class Cards {
    private static final Map<String, Card> BY_ID = new LinkedHashMap<>();
    private static final Map<Rarity, List<Card>> BY_RARITY = new EnumMap<>(Rarity.class);
    private static final List<Card> ALL;
    /** Human-friendly English aliases (e.g. S2 -> "Golden_Rain_FM"). */
    private static final Map<String, String> ENGLISH_NAMES = new LinkedHashMap<>();
    /** Normalised lookup: id, English alias or name (any language) -> card. */
    private static final Map<String, Card> BY_KEY = new HashMap<>();

    static {
        for (Rarity rarity : Rarity.values()) {
            BY_RARITY.put(rarity, new ArrayList<>());
        }

        // ---- SIMPLE ----
        add("S1", Rarity.SIMPLE, "АУДИОФИЛ", "Все звуки выкручены на максимум и увеличены в громкости в 10 раз. Изменить громкость нельзя.");
        add("S2", Rarity.SIMPLE, "ЗОЛОТОЙ ДОЖДЬ ФМ", "До конца игры проигрываются популярные музыкальные треки из чартов (с АП).");
        add("S3", Rarity.SIMPLE, "МАМА УЙДИ ПЖ", "Ко всем названиям блоков добавляются маты.");
        add("S4", Rarity.SIMPLE, "ЛС*", "HUE постоянно прокручивается по кругу каждую секунду.");
        add("S5", Rarity.SIMPLE, "ДЕПРЕССИЯ", "Игра становится чёрно-белой.");
        add("S6", Rarity.SIMPLE, "А Я РЕАЛЬНО ПОВЕРИЛ", "На экране появляется один фейковый волосок.");
        add("S7", Rarity.SIMPLE, "ДИСИЛКСЯИ", "Буквы в названиях предметов, в меню игры и вообще везде периодически меняются местами, а потом возвращаются.");
        add("S8", Rarity.SIMPLE, "БУРГЕРЫ", "Язык игры принудительно переключается на английский.");
        add("S9", Rarity.SIMPLE, "А ЧО?", "Появляется новое изменение, но это просто филлерная карточка — она ничего не делает.");
        add("S10", Rarity.SIMPLE, "ТЫ УРОД", "У вас появляется третья рука по центру экрана, которая работает, если положить в её слот предмет.");
        add("S11", Rarity.SIMPLE, "ЧИИИВО?", "Вся музыка и звуки мобов проигрываются задом наперёд и со случайной тональностью.");
        add("S12", Rarity.SIMPLE, "Я НЕ КОНТОРСКИЙ", "Справа сверху постоянно висит баннер «SWINLINE».");
        add("S13", Rarity.SIMPLE, "FLASHING LIGHTS", "От вас исходит постоянная аура света в радиусе 10 блоков.");
        add("S14", Rarity.SIMPLE, "ДИЕТА", "Еда восстанавливает на 1 единицу голода меньше, но даёт «Скорость I» на 5 секунд.");
        add("S15", Rarity.SIMPLE, "2 + 2 = 8", "С каждого бревна получается в 2 раза больше досок.");

        // ---- RARE ----
        add("R1", Rarity.RARE, "ДЕЛО ПОМОЩИ УТОПАЮЩИМ...", "Вы задыхаетесь под водой в 2 раза быстрее.");
        add("R2", Rarity.RARE, "ДЯДЯ, ДАЙ ЗАКУРИТЬ", "Печи и коптильни переплавляют предметы на 25% быстрее, но потребляют в 2 раза больше топлива.");
        add("R3", Rarity.RARE, "КЛАУСТРОФОБИЯ", "Если над головой нет открытого неба, скорость копания снижается на 15%.");
        add("R4", Rarity.RARE, "SUB-3", "Все мирные мобы в панике убегают от вас, если подойти ближе чем на 10 блоков.");
        add("R5", Rarity.RARE, "МОЙ МАЛЕНЬКИЙ... КОЗЁЛ!", "Козлы спавнятся во всех биомах и со 100% шансом пытаются сбить вас с ног разбегом.");
        add("R6", Rarity.RARE, "КАПЧА", "Каждые 10 минут появляется проверка с картинками. Пока вы её не пройдёте, персонаж не может двигаться.");
        add("R7", Rarity.RARE, "МАМА, Я ЗАЦЕПЕР", "Урон от падения увеличен на 100%, но высота прыжка увеличена на один блок.");
        add("R8", Rarity.RARE, "ВЕЧНЫЙ ДВИГАТЕЛЬ", "Пока вы бежите, получаете «Спешку II», но если останавливаетесь на 3 секунды — получаете «Утомление II».");
        add("R9", Rarity.RARE, "BARREL", "Каждые 10 секунд камера резко проворачивается на 360 градусов в случайную сторону.");
        add("R10", Rarity.RARE, "БЛОГЕР", "Камера заблокирована в режиме F5. Вид спереди.");
        add("R11", Rarity.RARE, "ТРУБАЗОРКОСТЬ", "FOV установлен на 30.");
        add("R12", Rarity.RARE, "КАТАРАКТА", "Визуальный эффект катаракты — жёлтое пятно посередине экрана.");
        add("R13", Rarity.RARE, "ПРОТРИ ГЛАЗА", "Яркость игры заблокирована на минимуме.");
        add("R14", Rarity.RARE, "ОЧКИ НАДА?", "Дальность прорисовки ограничена двумя чанками.");
        add("R15", Rarity.RARE, "ВПЕРЁД В ПРОШЛОЕ", "Стрелочки становятся WASD.");
        add("R16", Rarity.RARE, "ЭТО СПАРТА", "При дуновении в рог мобов откидывает на 10 блоков с уроном (5 единиц урона).");
        add("R17", Rarity.RARE, "ГТА 6", "Кони и верблюды становятся в два раза быстрее, на них можно садиться без седла.");
        add("R18", Rarity.RARE, "БУСТЕР", "Возле вас периодически спавнятся медные големы, которые вас защищают.");
        add("R19", Rarity.RARE, "ИИСУС", "Вы можете ходить по воде, но при нажатии Ctrl проваливаетесь в неё.");
        add("R20", Rarity.RARE, "МАТЬ ТЕРЕЗА", "Ваша рука превращается в бесконечную костную муку.");
        add("R21", Rarity.RARE, "СВИН РАЙДЕР", "Можно садиться на свиней без седла; они становятся в четыре раза быстрее, удочка с морковкой не нужна.");
        add("R22", Rarity.RARE, "ПАТЧ ДОТА 2", "Можно кидаться кирпичами, наносящими 10 единиц урона.");
        add("R23", Rarity.RARE, "ЭНЕРДЖАЙЗЕР", "Можно бегать при любом количестве голода.");
        add("R24", Rarity.RARE, "ГИГАНТ", "Вы становитесь в 2 раза больше.");
        add("R25", Rarity.RARE, "КАРЛИК", "Вы становитесь в 2 раза меньше.");
        add("R26", Rarity.RARE, "ЖИРНИЧ", "Вы становитесь медленнее, но живучее.");
        add("R27", Rarity.RARE, "ТОЩИЧ", "Вы становитесь слабее, но потребляете меньше еды.");
        add("R28", Rarity.RARE, "МАТЕМАТИК", "Можно посмотреть, куда приземлится ваш брошенный предмет.");
        add("R29", Rarity.RARE, "TRUE ADAM", "Все мирные мобы начинают тянуться к вам.");
        add("R30", Rarity.RARE, "КУП-КУПЧИК", "Вы восстанавливаете здоровье, находясь в воде.");
        add("R31", Rarity.RARE, "ТРАВОМАН", "Трава даёт вам силу, поэтому её стоит брать с собой.");
        add("R32", Rarity.RARE, "КОЛЛАБА ГОДА", "Пиглины могут спавниться на хоглинах и больше не дерутся друг с другом.");
        add("R33", Rarity.RARE, "МАЛЕНЬКИЙ ВКУСНЕНЬКИЙ МАЛЫШОЧЕК", "Варден становится размером с собаку и получает столько же здоровья, сколько собака.");
        add("R34", Rarity.RARE, "АМПУТИ", "Вы не можете пользоваться второй рукой.");
        add("R35", Rarity.RARE, "PRANK", "Криперы и случайный мирный моб меняются своими свойствами и лутом.");
        add("R36", Rarity.RARE, "БЛОГЕР, СТРИМЕР, АКТЁР", "Камера заблокирована в режиме F5. Вид сзади.");

        // ---- EPIC ----
        add("E1", Rarity.EPIC, "Я ###ФИЛ", "Можно накормить моба и себя одним типом еды и получить потомство этого моба (кроме боссов).");
        add("E2", Rarity.EPIC, "БА-БАХ!", "Область взрыва увеличена в 2 раза.");
        add("E3", Rarity.EPIC, "ЛОВЛЮ В ПОКЕБОЛ", "При нажатии куриным яйцом по любому мобу можно забрать его в яйцо соответствующего моба (кроме боссов).");
        add("E4", Rarity.EPIC, "MANHUNT", "Мобы не видят и не слышат вас, пока вы крадётесь на шифте, но нанести им урон можно только ударом строго с прыжка на шифте (кроме боссов).");
        add("E5", Rarity.EPIC, "ЗАКЛАДЧИК", "Сундуки больше не открываются. Чтобы получить лут, их нужно ломать, но 30% содержимого сгорает.");
        add("E6", Rarity.EPIC, "P2P... АРБИТРАЖ...", "Алмазы и изумруды в инвентаре каждую минуту случайным образом меняют количество от -100% до +100%.");
        add("E7", Rarity.EPIC, "THE ASK MACHINE", "Все виды големов автоматически становятся враждебными к вам.");
        add("E8", Rarity.EPIC, "VAMPIRRRE", "Вы становитесь вампиром: горите на солнце и можете питаться только сырым мясом.");
        add("E9", Rarity.EPIC, "МОЛОДОЕ БЛАГОСЛОВЕНИЕ", "С неба периодически падают случайные руды в количестве от 1 до 8, только когда вы смотрите в небо.");
        add("E10", Rarity.EPIC, "STEAMPUNK", "Возможен крафт только медных вещей, но их прочность приравнена к алмазной.");
        add("E11", Rarity.EPIC, "БОСС, РОСПИСЬ", "Каждые 5 минут в инвентарь падают 10 книг с пером. Пока хоть одна не подписана, на вас действуют «Слабость», «Тошнота», «Отравление» и «Голод».");
        add("E12", Rarity.EPIC, "РУКА МИДАСА", "Любая броня, оружие, слитки, руды и блоки металла, попадающие к вам в инвентарь, мгновенно превращаются в золотые аналоги.");
        add("E13", Rarity.EPIC, "ПАЦАНЫ, Я НЕ МЕСТНЫЙ", "Разбойники и пилладжеры считают вас своим, а при входе в любую деревню начинается рейд, в котором нужно перебить всех жителей.");
        add("E14", Rarity.EPIC, "АНДРЕЙ БУРИМ FLOW", "Можно есть только сырую картошку.");
        add("E15", Rarity.EPIC, "IMBALANCE", "Мобы не атакуют вас, пока вы сами не нанесёте им урон (кроме боссов).");
        add("E16", Rarity.EPIC, "OZEMPIC ASS", "При каждом употреблении пищи накладываются эффекты «Голод» и «Тошнота», зато голод тратится в 4 раза медленнее.");
        add("E17", Rarity.EPIC, "RRAGE BITE", "Все мобы атакуют вас, но всегда наносят только 1 единицу урона, даже сквозь броню.");
        add("E18", Rarity.EPIC, "БЫТОВОЙ ИНВАЛИД", "При взаимодействии с печью, коптильней и варочной стойкой они взрываются.");
        add("E19", Rarity.EPIC, "1 СЕНТЯБРЯ", "Каждый новый день начинается рейд пилладжеров на вас.");
        add("E20", Rarity.EPIC, "ДИАБЕТИК", "Нужно обязательно есть сахар, арбузы, свёклу, торт или борщ каждые 2 минуты.");
        add("E21", Rarity.EPIC, "ТЫ ЧЕГО ДРУЖОК?", "Враждебные мобы становятся мирными, а некоторых из них можно приручить и разводить (кроме боссов).");
        add("E22", Rarity.EPIC, "А4", "Каждый моб-ребёнок становится вашим питомцем и защищает вас.");
        add("E23", Rarity.EPIC, "МАНИПУЛЯТОР", "При надевании тыквы все мобы перестают обращать на вас внимание (кроме боссов).");
        add("E24", Rarity.EPIC, "СОКОЛИНЫЙ ГЛАЗ", "Стрелы заряжаются моментально и летят строго по прямой, без обычной траектории.");
        add("E25", Rarity.EPIC, "XRAY", "При просмотре через подзорную трубу руды начинают обводиться цветом, соответствующим их типу. Блоки земли не исчезают.");
        add("E26", Rarity.EPIC, "СРЕДНЕЕ ЗНАЧЕНИЕ", "Все блоки ломаются с одной скоростью — как бревно рукой.");
        add("E27", Rarity.EPIC, "РОССИЯ МАТУШКА", "Во всём мире постоянно идёт снег.");
        add("E28", Rarity.EPIC, "УЧЕБКА ЗАКРЫТА", "Жители и пиглины перестают торговать с вами.");
        add("E29", Rarity.EPIC, "АГЕНТ 47", "Параллельно глобальному заданию вам необходимо убить всех, кто находился в радиусе 15 блоков.");
        add("E30", Rarity.EPIC, "КОД ГИАС", "При нажатии ПКМ по мобу вы начинаете управлять его телом. При нажатии Shift вы выходите из режима управления (кроме боссов).");
        add("E31", Rarity.EPIC, "MONEYPHOBIA", "Драгоценные руды, начиная с золота, выпадают у вас из рук. Железо, редстоун, медь, лазурит и уголь не затрагиваются.");
        add("E32", Rarity.EPIC, "НАКОНЕЦ-ТО", "Летучие мыши дропают ценные предметы, но с шансом 2% можно получить коронавирус.");
        add("E33", Rarity.EPIC, "42", "Рыба фугу становится сильнее зачарованного золотого яблока: все эффекты усиливаются на 2 уровня.");
        add("E34", Rarity.EPIC, "АФГАН", "Каждые 5 минут нужно использовать мак прямо в руке, получая тошноту и иссушение. При этом его можно продавать жителям за 4–8 алмазов.");

        // ---- LEGENDARY ----
        add("L1", Rarity.LEGENDARY, "ЦИФРЫ УДАРИЛИ В ГОЛОВУ", "Вы получаете способности творческого режима на 5 секунд с перезарядкой 3 минуты.");
        add("L2", Rarity.LEGENDARY, "ШЛЯПА", "Появляется блок в виде шляпы, над которым каждые 15–30 секунд появляется абсолютно случайный предмет, даже из творческого режима.");
        add("L3", Rarity.LEGENDARY, "МАГАЗИНЧИК", "В мире появляется структура магазина с одним жителем, который продаёт практически все предметы в игре.");
        add("L4", Rarity.LEGENDARY, "КАК РЫБА В ВОДЕ", "Вы должны постоянно находиться под водой, иначе начинаете задыхаться. Альтернатива — бутылки с водой.");
        add("L5", Rarity.LEGENDARY, "ГДЕ Я?", "Каждые 5 минут вас отправляет в другое измерение.");
        add("L6", Rarity.LEGENDARY, "БЕГ В GTA IV...", "Бег продолжается бесконечно. Остановить вас может только стена из нехрупкого материала. Листва и стекло ломаются от вашего напора.");
        add("L7", Rarity.LEGENDARY, "Я НА СТРИМЕ!", "Появляется счётчик зрителей, а каждые 30 секунд прилетают донаты со случайными предметами: от гнилой плоти до незеритовых слитков и заряженных криперов.");
        add("L8", Rarity.LEGENDARY, "СИНИЙ ЭКРАН", "Раз в минуту игра зависает на 5 секунд с экраном BSOD, после чего все мобы в поле зрения превращаются в случайных других мобов.");
        add("L9", Rarity.LEGENDARY, "ДЖЕКПОТ", "Руды заменены на блоки из соответствующей руды.");
        add("L10", Rarity.LEGENDARY, "КАЗУАЛЬНАЯ ИГРА", "Любой урон для вас почти смертелен: даже падение с 4 блоков или укол об ягоды. Ваш собственный урон увеличен в 10 раз.");
        add("L11", Rarity.LEGENDARY, "WILDCARD PREMIUM", "Чтобы использовать верстак, печь или кровать, вы каждый раз должны иметь хотя бы один изумруд, который сгорает при использовании.");
        add("L12", Rarity.LEGENDARY, "TIKTOKER", "Вы получаете «Скорость III» и «Спешку V», но не можете находиться более 5 секунд в одном чанке, иначе получаете «Тошноту XX».");
        add("L13", Rarity.LEGENDARY, "ДЕМЕНЦИЯ", "Каждую минуту из инвентаря пропадает один случайный предмет.");

        // ---- ARCANA ----
        add("A1", Rarity.ARCANA, "VIBECODER", "Под вами периодически пропадают блоки, вы иногда застреваете в блоках, случайно телепортируетесь в радиусе 5 блоков, а предметы могут дюпаться.");
        add("A2", Rarity.ARCANA, "БЕГУЩИЙ ПО ЛЕЗВИЮ", "Каждый новый чанк — это новый блок.");
        add("A3", Rarity.ARCANA, "ОСАДКИ В ВИДЕ... МОБОВ?", "Во время дождя и грозы на вас падают случайные мобы (кроме боссов).");
        add("A4", Rarity.ARCANA, "КРЕМАЦИЯ", "За вами постоянно появляется огонь, вода превращается в спирт, урон от огня увеличен в 2 раза. Шкалы голода больше нет, еда сразу восстанавливает здоровье.");
        add("A5", Rarity.ARCANA, "ОТКРЫВАЕМ МАЙНКРАФТ ПО-НОВОМУ", "Каждое перемещение между измерениями полностью генерирует новый мир.");
        add("A6", Rarity.ARCANA, "НЬЮ-ЙОРК", "Все мобы в мире превращаются в башни из множества случайных мобов (кроме боссов).");
        add("A7", Rarity.ARCANA, "DELETE MOD", "Каждые 30 секунд появляется баннер «DELETE MOD» примерно на 5 секунд, и на время его отображения игра замораживается.");

        List<Card> all = List.copyOf(BY_ID.values());
        ALL = Collections.unmodifiableList(all);

        registerEnglishNames();
        for (Card card : ALL) {
            index(card.id(), card);
            index(card.name(), card);
            String english = ENGLISH_NAMES.get(card.id());
            if (english != null) {
                index(english, card);
            }
        }
    }

    private Cards() {
    }

    private static void add(String id, Rarity rarity, String name, String description) {
        Card card = new Card(id, rarity, name, description);
        BY_ID.put(id, card);
        BY_RARITY.get(rarity).add(card);
    }

    public static Card byId(String id) {
        return BY_ID.get(id);
    }

    public static List<Card> all() {
        return ALL;
    }

    public static List<Card> byRarity(Rarity rarity) {
        return Collections.unmodifiableList(BY_RARITY.get(rarity));
    }

    public static int count() {
        return ALL.size();
    }

    /** English alias for a card id, or {@code null} if none is registered. */
    public static String englishName(String id) {
        return ENGLISH_NAMES.get(id);
    }

    /** All English aliases, in registration order (for command suggestions). */
    public static List<String> englishNames() {
        return List.copyOf(ENGLISH_NAMES.values());
    }

    /**
     * Resolves a user-typed card reference: an exact id ({@code S2}), an English
     * alias ({@code Golden_Rain_FM}) or the card name in any language, ignoring
     * case, spaces and punctuation.
     */
    public static Card resolve(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        Card exact = BY_ID.get(input.trim().toUpperCase(Locale.ROOT));
        if (exact != null) {
            return exact;
        }
        return BY_KEY.get(normalize(input));
    }

    private static void index(String key, Card card) {
        String normalized = normalize(key);
        if (!normalized.isEmpty()) {
            BY_KEY.putIfAbsent(normalized, card);
        }
    }

    private static String normalize(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (Character.isLetterOrDigit(character)) {
                result.append(Character.toLowerCase(character));
            }
        }
        return result.toString();
    }

    private static void putEnglish(String id, String name) {
        ENGLISH_NAMES.put(id, name);
    }

    private static void registerEnglishNames() {
        // ---- SIMPLE ----
        putEnglish("S1", "Audiophile");
        putEnglish("S2", "Golden_Rain_FM");
        putEnglish("S3", "Mom_Go_Away_Plz");
        putEnglish("S4", "LSD");
        putEnglish("S5", "Depression");
        putEnglish("S6", "I_Actually_Believed_It");
        putEnglish("S7", "Dyslexia");
        putEnglish("S8", "Burgers");
        putEnglish("S9", "So_What");
        putEnglish("S10", "You_Freak");
        putEnglish("S11", "Whaaat");
        putEnglish("S12", "Not_An_Office_Worker");
        putEnglish("S13", "Flashing_Lights");
        putEnglish("S14", "Diet");
        putEnglish("S15", "Two_Plus_Two_Is_Eight");

        // ---- RARE ----
        putEnglish("R1", "Drowning_Help_Service");
        putEnglish("R2", "Uncle_Gimme_A_Light");
        putEnglish("R3", "Claustrophobia");
        putEnglish("R4", "Sub_3");
        putEnglish("R5", "My_Little_Goat");
        putEnglish("R6", "Captcha");
        putEnglish("R7", "Train_Surfer");
        putEnglish("R8", "Perpetual_Motion");
        putEnglish("R9", "Barrel");
        putEnglish("R10", "Blogger");
        putEnglish("R11", "Tunnel_Vision");
        putEnglish("R12", "Cataract");
        putEnglish("R13", "Rub_Your_Eyes");
        putEnglish("R14", "Need_Glasses");
        putEnglish("R15", "Back_To_The_Past");
        putEnglish("R16", "This_Is_Sparta");
        putEnglish("R17", "GTA_6");
        putEnglish("R18", "Booster");
        putEnglish("R19", "Jesus");
        putEnglish("R20", "Mother_Teresa");
        putEnglish("R21", "Pig_Rider");
        putEnglish("R22", "Dota_2_Patch");
        putEnglish("R23", "Energizer");
        putEnglish("R24", "Giant");
        putEnglish("R25", "Dwarf");
        putEnglish("R26", "Fatty");
        putEnglish("R27", "Skinny");
        putEnglish("R28", "Mathematician");
        putEnglish("R29", "True_Adam");
        putEnglish("R30", "Kup_Kupchik");
        putEnglish("R31", "Grass_Man");
        putEnglish("R32", "Collab_Of_The_Year");
        putEnglish("R33", "Little_Tasty_Baby");
        putEnglish("R34", "Amputee");
        putEnglish("R35", "Prank");
        putEnglish("R36", "Blogger_Streamer_Actor");

        // ---- EPIC ----
        putEnglish("E1", "I_Am_A_Fool");
        putEnglish("E2", "Kaboom");
        putEnglish("E3", "Pokemon_Catch");
        putEnglish("E4", "Manhunt");
        putEnglish("E5", "Stasher");
        putEnglish("E6", "P2P_Arbitrage");
        putEnglish("E7", "The_Ask_Machine");
        putEnglish("E8", "Vampire");
        putEnglish("E9", "Young_Blessing");
        putEnglish("E10", "Steampunk");
        putEnglish("E11", "Boss_Signature");
        putEnglish("E12", "Midas_Hand");
        putEnglish("E13", "Guys_Im_Not_Local");
        putEnglish("E14", "Andrey_Burim_Flow");
        putEnglish("E15", "Imbalance");
        putEnglish("E16", "Ozempic_Ass");
        putEnglish("E17", "Rrage_Bite");
        putEnglish("E18", "Domestic_Invalid");
        putEnglish("E19", "September_1st");
        putEnglish("E20", "Diabetic");
        putEnglish("E21", "Whats_Up_Buddy");
        putEnglish("E22", "A4_Paper");
        putEnglish("E23", "Manipulator");
        putEnglish("E24", "Falcon_Eye");
        putEnglish("E25", "Xray");
        putEnglish("E26", "Average_Value");
        putEnglish("E27", "Mother_Russia");
        putEnglish("E28", "Training_Closed");
        putEnglish("E29", "Agent_47");
        putEnglish("E30", "Cheat_Code");
        putEnglish("E31", "Moneyphobia");
        putEnglish("E32", "Finally");
        putEnglish("E33", "Forty_Two");
        putEnglish("E34", "Afghan");

        // ---- LEGENDARY ----
        putEnglish("L1", "Numbers_Hit_My_Head");
        putEnglish("L2", "Hat");
        putEnglish("L3", "Little_Shop");
        putEnglish("L4", "Like_A_Fish_In_Water");
        putEnglish("L5", "Where_Am_I");
        putEnglish("L6", "GTA4_Run");
        putEnglish("L7", "Im_Live");
        putEnglish("L8", "Blue_Screen");
        putEnglish("L9", "Jackpot");
        putEnglish("L10", "Casual_Game");
        putEnglish("L11", "Wildcard_Premium");
        putEnglish("L12", "Tiktoker");
        putEnglish("L13", "Dementia");

        // ---- ARCANA ----
        putEnglish("A1", "Vibecoder");
        putEnglish("A2", "Blade_Runner");
        putEnglish("A3", "Mob_Rain");
        putEnglish("A4", "Cremation");
        putEnglish("A5", "New_Minecraft");
        putEnglish("A6", "New_York");
        putEnglish("A7", "Delete_Mod");
    }
}
