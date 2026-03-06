package Generator;

import org.w3c.dom.*;                               //Для создания xml
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.*;                                   //Для ввода-вывода и сети
import java.net.*;
import java.time.*;                                 //Для работы с датой и временем
import java.util.*;                                 //Random, List
import java.util.concurrent.atomic.AtomicInteger;

public class TransactionGenerator {

    private static final Random random = new Random();                                //Генератор случайных чисел
    private static final AtomicInteger counter = new AtomicInteger(0);      //Счетчик (номер запроса к ID)
    private static final String SERVER_URL = "http://localhost:8080";                 //Адрес севера

    //Ограничения при проверке по правилам
    private static final int MIN_AMOUNT = 100;
    private static final int MAX_AMOUNT = 150000;

    //Списки для генерации ФИО клиента
    private static final List<String> FIRSTNAMES = Arrays.asList("Иван", "Петр", "Сергей", "Алексей", "Дмитрий", "Михаил", "Андрей");
    private static final List<String> LASTNAMES = Arrays.asList("Иванов", "Петров", "Сидоров", "Смирнов", "Кузнецов", "Васильев");
    private static final List<String> PATRONYMICS = Arrays.asList("Иванович", "Петрович", "Сергеевич", "Алексеевич", "Дмитриевич");


    //Страны с их валютами
    // Разрешенные и поддерживаемые
    private static final Map<String, Integer> ALLOWED_COUNTRIES = new HashMap<>() {{
        put("RU", 643);  // Россия
        put("BY", 933);  // Беларусь
        put("DE", 978);  // Германия
        put("FR", 978);  // Франция
        put("CN", 156);  // Китай
        put("KZ", 398);  // Казахстан
        put("AE", 784);  // ОАЭ
    }};

    //Заблокированные и неподдерживаемые
    private static final Map<String, Integer> BLOCKED_COUNTRIES = new HashMap<>() {{
        put("IR", 364);  // Иран
        put("JP", 392);  // Япония
        put("CA", 124);  // Канада
        put("CU", 192);  // Куба
        put("IT", 978);  // Италия
        put("GB", 826);  // Великобритания
        put("SD", 938);  // Судан
        put("MM", 104);  // Мьянма
        put("VE", 928);  // Венесуэла
        put("YE", 886);  // Йемен
    }};

    //Данные из стоп-листов для генерации транзакций, которые не проходят по правилам
    private static final List<String> BLOCKED_CLIENTS = Arrays.asList("C99999", "C77777", "C55555", "BANNED001", "FRAUD002");
    private static final List<String> BLOCKED_PASSPORTS = Arrays.asList("4015-123456", "5678-123456", "9012-345678", "7018-901234");
    private static final List<Integer> BLOCKED_BINS = Arrays.asList(340000, 370000, 352800, 340001, 370001);

    //Неподдерживаемые валюты
    private static final List<Integer> UNSUPPORTED_CURRENCIES = Arrays.asList(356, 986, 710, 484, 364, 392, 124, 192, 826, 704);


    //ГЕНЕРАЦИЯ PAN
    //Генерация Pan, который проходит проверку по алгоритму Луна
    private static String generateValidPan() {
        int length = 16;    //Длина Pan
        StringBuilder pan = new StringBuilder();    //Для построения строки

        //Генерация первых 15 цифр
        for (int i = 0; i < length - 1; i++) {
            pan.append(random.nextInt(10));
        }

        //Если первая цифра 0, замена её на цифру 1-9
        if (pan.charAt(0) == '0') {
            int randomDigit = 1 + random.nextInt(9);                //Генерация числа (1 + от 0 до 8)
            char firstChar = Character.forDigit(randomDigit, 10);    //Число в символ
            pan.setCharAt(0, firstChar);                            //Добавление на первую позицию в Pan
        }

        //Вычисление последней (контрольной) цифры
        int checkDigit = luhnCheckDigit(pan.toString());
        pan.append(checkDigit);
        return pan.toString();
    }

    //Вычисление контрольной цифры Pan карты
    private static int luhnCheckDigit(String number) {
        int sum = 0;
        boolean alternate = true;

        //C последней цифры (14) до первой (0)
        for (int i = number.length() - 1; i >= 0; i--) {
            int digit = Character.getNumericValue(number.charAt(i));    //Символ из строки превращаем в число
            if (alternate) {
                digit *= 2;
                if (digit > 9) digit = digit % 10 + 1;
            }
            sum += digit;
            alternate = !alternate;
        }
        //Контрольная цифра
        return (10 - (sum % 10)) % 10;
    }

    //Pan с заданным BIN (для карт из черного списка)
    private static String generatePanWithBin(int bin) {
        String binStr = String.valueOf(bin);            //Цифра в строку
        int remainingLength = 16 - binStr.length() - 1; //Вычисление оставшейся длины Pan

        //Создания оставшегося номера
        StringBuilder pan = new StringBuilder(binStr);
        for (int i = 0; i < remainingLength; i++) {
            pan.append(random.nextInt(10));
        }

        //Вычисление последней (контрольной) цифры
        int checkDigit = luhnCheckDigit(pan.toString());
        pan.append(checkDigit);
        return pan.toString();
    }


    //ГЕНЕРАТОРЫ СЛУЧАЙНЫХ ДАННЫХ
    //ID клиента
    private static String randomClientId() {
        return "C" + (10000 + random.nextInt(90000));
    }

    //Имя клиента
    private static String randomFullName() {
        return LASTNAMES.get(random.nextInt(LASTNAMES.size())) + " " +
                FIRSTNAMES.get(random.nextInt(FIRSTNAMES.size())) + " " +
                PATRONYMICS.get(random.nextInt(PATRONYMICS.size()));
    }

    //Случайная разрешенная страна
    private static String randomAllowedCountry() {
        List<String> countries = new ArrayList<>(ALLOWED_COUNTRIES.keySet());
        return countries.get(random.nextInt(countries.size()));
    }

    //Случайная заблокированная страна
    private static String randomBlockedCountry() {
        List<String> countries = new ArrayList<>(BLOCKED_COUNTRIES.keySet());
        return countries.get(random.nextInt(countries.size()));
    }

    //Получить валюту по стране из соответствующего словаря
    private static int getCurrencyForCountry(String country) {
        //Поиск в разрешенных странах
        if (ALLOWED_COUNTRIES.containsKey(country)) {
            return ALLOWED_COUNTRIES.get(country);
        }
        //Потом поиск в заблокированных
        if (BLOCKED_COUNTRIES.containsKey(country)) {
            return BLOCKED_COUNTRIES.get(country);
        }
        return 643; // По умолчанию
    }

    //Поиск страны по валюте
    private static String findCountryByCurrency(int currency) {
        //Проверка по каждому элементу
        for (Map.Entry<String, Integer> entry : ALLOWED_COUNTRIES.entrySet()) {

            //Проверка, совпадает ли валюта в паре с искомой
            if (entry.getValue().equals(currency)) {
                return entry.getKey();
            }
        }
        for (Map.Entry<String, Integer> entry : BLOCKED_COUNTRIES.entrySet()) {
            if (entry.getValue().equals(currency)) {
                return entry.getKey();
            }
        }
        return "RU"; //По умолчанию
    }

    //Номер паспорта клиента
    private static String randomPassport() {
        return String.format("%04d-%06d", 1000 + random.nextInt(9000), 100000 + random.nextInt(900000));
    }

    //Сумма (в допустимых пределах)
    private static int randomAmount() {
        return MIN_AMOUNT + random.nextInt(MAX_AMOUNT - MIN_AMOUNT + 1);
    }

    //Баланс
    private static int randomBalance(int amount) {
        return amount + 100000 + random.nextInt(500000);
    }

    private static String randomCvv() {
        return String.format("%03d", random.nextInt(900) + 100);
    }

    //Дата окончания срока действия карты
    //срок действия карты от 3 до 10 лет
    private static LocalDate randomValidDate() {
        return LocalDate.now().plusYears(3).plusMonths(random.nextInt(84));
    }

    private static String randomTerminalId() {
        return "T" + (10000 + random.nextInt(90000));
    }


    // ГЕНЕРАЦИЯ ТРАНЗАКЦИЙ
    // 1. Полностью правильная транзакция
    public static String generateValid() {
        String country = randomAllowedCountry();        //Только разрешенные страны
        int currency = getCurrencyForCountry(country);  //Валюта соответствует стране и разрешена
        int amount = randomAmount();
        int balance = randomBalance(amount);

        return generateXml(
                randomClientId(), randomFullName(), country, randomPassport(),
                generateValidPan(), randomCvv(), randomValidDate(),
                randomTerminalId(), country, currency, balance,
                currency, amount
        );
    }

    // 2. Ошибки верификации
    public static String generateBadVerification() {

        //8 разных ошибок верификации
        int type = random.nextInt(8);

        // Базовые данные (которые будут по-своему испорчены в каждом случае)
        String clientId = randomClientId();                 //ID клиента
        String fullName = randomFullName();                 //правильное ФИО
        String country = randomAllowedCountry();            //разрешенная страна
        String passport = randomPassport();                 //правильный паспорт
        String pan = generateValidPan();                    //карта проходит Луна
        String cvv = randomCvv();                           //правильный CVV
        LocalDate validDate = randomValidDate();            //действующая карта
        String terminalId = randomTerminalId();             //ID терминала
        String terminalCountry = randomAllowedCountry();    //страна терминала (разрешенная)
        int terminalCurrency = getCurrencyForCountry(terminalCountry); //валюта терминала соответствует стране
        int terminalBalance = randomBalance(100000); //баланс терминала
        int cashCurrency = terminalCurrency;                //валюта операции = валюте терминала
        int cashAmount = randomAmount();                    //сумма операции

        switch(type) {
            case 0: //ClientId со строчной буквы
                String badId = "c" + (10000 + random.nextInt(90000));

                return generateXml(
                        badId, fullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);

            case 1: //ClientId доп символами
                String[] symbols = {"@", "#", "$", "%", "&", "*", "!", "+", "="};
                String randomSymbol = symbols[random.nextInt(symbols.length)];
                String badClientId = "C" + (1000 + random.nextInt(9000)) + randomSymbol;

                return generateXml(
                        badClientId, fullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);

            case 2: //Имя из одного слова
                String badFullName = FIRSTNAMES.get(random.nextInt(FIRSTNAMES.size()));
                return generateXml(
                        clientId, badFullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);

            case 3: //Страна из 3 букв
                String badCountry = randomAllowedCountry() + "S";
                return generateXml(
                        clientId, fullName, badCountry, passport,
                        pan, cvv, validDate,
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);

            case 4: //Неправильный формат паспорта
                return generateXml(
                        clientId, fullName, country,
                        "1234567890", pan, cvv, validDate,
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);

            case 5: //Просроченная карта
                return generateXml(
                        clientId, fullName, country, passport,
                        pan, cvv, LocalDate.now().minusMonths(1),
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);

            case 6: //Неправильный CVV
                String badCvv = String.format("%02d", random.nextInt(100));
                return generateXml(
                        clientId, fullName, country, passport,
                        pan, badCvv, validDate,
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);

            default: //Карта не проходит
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 16; i++) {
                    sb.append(random.nextInt(10));
                }
                String badPan = sb.toString();

                return generateXml(
                        clientId, fullName, country, passport,
                        badPan, cvv, validDate,
                        terminalId, terminalCountry, terminalCurrency, terminalBalance,
                        cashCurrency, cashAmount);
        }
    }

    //3. Нарушение правил - транзакции ПРОХОДЯТ верификацию, но НЕ ПРОХОДЯТ проверку по правилам
    public static String generateBadRules() {
        int type = random.nextInt(7); // 7 разных нарушений правил

        // Базовые валидные данные для прохождения верификации
        String country = randomAllowedCountry();            //страна клиента (разрешенная)
        int currency = getCurrencyForCountry(country);      //единая валюта терминала и кэша соответствует стране
        int amount = randomAmount();                        //сумма в допустимых пределах
        int balance = randomBalance(amount);                //баланс больше суммы
        String clientId = randomClientId();                 //обычный клиент
        String fullName = randomFullName();                 //правильное ФИО
        String passport = randomPassport();                 //правильный паспорт
        String pan = generateValidPan();                    //правильная карта
        String cvv = randomCvv();                           //правильный CVV
        LocalDate validDate = randomValidDate();            //действующая карта
        String terminalId = randomTerminalId();             //ID терминала

        switch(type) {
            case 0: //Клиент из черного списка
                return generateXml(
                        BLOCKED_CLIENTS.get(random.nextInt(BLOCKED_CLIENTS.size())),
                        fullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, country, currency, balance,
                        currency, amount);

            case 1: //Страна терминала в черном списке
                String blockedCountry = randomBlockedCountry(); //Из заблокированных стран
                int blockedCurrency = getCurrencyForCountry(blockedCountry); //Валюта для заблокированной страны
                return generateXml(
                        clientId, fullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, blockedCountry, blockedCurrency, balance,
                        blockedCurrency, amount);

            case 2: //Сумма меньше минимальной
                int badSmallAmt = MIN_AMOUNT - 50;
                return generateXml(
                        clientId, fullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, country, currency, balance,
                        currency, badSmallAmt);

            case 3: //Сумма больше максимальной
                int badBigAmt = MAX_AMOUNT + 50000;

                return generateXml(
                        clientId, fullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, country, currency, badBigAmt + 10000,
                        currency, badBigAmt);

            case 4: //Паспорт в стоп-листе
                return generateXml(
                        clientId, fullName, country,
                        BLOCKED_PASSPORTS.get(random.nextInt(BLOCKED_PASSPORTS.size())),
                        pan, cvv, validDate,
                        terminalId, country, currency, balance,
                        currency, amount);

            case 5: //Заблокированный BIN карты
                int blockedBin = BLOCKED_BINS.get(random.nextInt(BLOCKED_BINS.size()));
                return generateXml(
                        clientId, fullName, country, passport,
                        generatePanWithBin(blockedBin), cvv, validDate,
                        terminalId, country, currency, balance,
                        currency, amount);

            default: //Неподдерживаемая валюта (не из списка разрешенных)
                int unsupportedCurrency = UNSUPPORTED_CURRENCIES.get(random.nextInt(UNSUPPORTED_CURRENCIES.size()));
                //Для неподдерживаемой валюты используем страну, которая с ней связана
                String countryForUnsupported = findCountryByCurrency(unsupportedCurrency);
                return generateXml(
                        clientId, fullName, country, passport,
                        pan, cvv, validDate,
                        terminalId, countryForUnsupported, unsupportedCurrency, balance,
                        unsupportedCurrency, amount);

        }
    }

    // 4. Неверный XML формат
    public static String generateBadXml() {
        int type = random.nextInt(3);
        switch(type) {
            case 0: return "Текст, а не XML";
            case 1: return "<?xml version=\"1.0\"?><Transaction><Client></Transaction>";    //незакрытый тег

            //Отсутствуют обязательные элементы
            default: return "<?xml version=\"1.0\"?><Transaction><Client><RId>" + randomClientId() + "</RId></Client></Transaction>";
        }
    }


    // СОЗДАНИЕ XML
    private static String generateXml(
            String clientId, String name, String country, String passport,
            String pan, String cvv, LocalDate validDate,
            String terminalId, String terminalCountry, int terminalCcy, int terminalBalance,
            int cashCcy, int cashAmt) {

        try {
            //Фабрика создает пустой DOM-документ
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();

            //Создание нового элемента (тега) Транзакция
            Element root = doc.createElement("Transaction");
            root.setAttribute("Id", "TRX-" + System.currentTimeMillis() + "-" + counter.incrementAndGet()); //Добавление атрибутов элементу
            root.setAttribute("Registered", LocalDateTime.now().toString().substring(0, 19)); //без наносекунд
            //Присоединение к документу в качестве корневого элемента
            doc.appendChild(root);

            //Создание элемента Клиент
            Element client = doc.createElement("Client");
            //Добавление элементов
            addElement(doc, client, "RId", clientId);
            addElement(doc, client, "Name", name);
            addElement(doc, client, "Country", country);
            addElement(doc, client, "PassportRid", passport);

            //Создание элемента Карта
            Element card = doc.createElement("Card");
            addElement(doc, card, "Pan", pan);
            addElement(doc, card, "CVV", cvv);
            addElement(doc, card, "ValidDate", validDate.toString());
            client.appendChild(card);   //Добавление элемента Карты в элемент Клиента
            root.appendChild(client);   //Добавление элемента Клиента к корневому элементу Транзакции

            //Создание элемента Терминал
            Element terminal = doc.createElement("Terminal");
            addElement(doc, terminal, "Rid", terminalId);
            addElement(doc, terminal, "Country", terminalCountry);
            addElement(doc, terminal, "Ccy", String.valueOf(terminalCcy));
            addElement(doc, terminal, "Balance", String.valueOf(terminalBalance));
            root.appendChild(terminal); //Добавление к корневому элементу

            //Создание элемента Кэш
            Element cash = doc.createElement("Cash");
            addElement(doc, cash, "Ccy", String.valueOf(cashCcy));
            addElement(doc, cash, "Amt", String.valueOf(cashAmt));
            root.appendChild(cash); //Добавление к корневому элементу

            //Преобразователь
            Transformer t = TransformerFactory.newInstance().newTransformer();
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");  //XML в кодировке UTF-8
            t.setOutputProperty(OutputKeys.INDENT, "yes");      //форматирование с отступами

            StringWriter sw = new StringWriter();
            t.transform(new DOMSource(doc), new StreamResult(sw));  //Чтение DOM-дерева и его преобразование в текст XML, записывает этот текст в sw
            return sw.toString();   //Возвращение xml в виде строки

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static void addElement(Document doc, Element parent, String name, String value) {
        Element e = doc.createElement(name);    //Создание нового элемента
        e.setTextContent(value);                //Текстовое содержимое элемента равно value
        parent.appendChild(e);                  //Присоединение элемента к родительскому
    }


    //ОТПРАВКА НА СЕРВЕР
    public static void send(String xml) {
        HttpURLConnection conn = null;

        try {
            //Создание соединения
            conn = (HttpURLConnection) new URL(SERVER_URL).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/xml");
            conn.setDoOutput(true);

            try (BufferedOutputStream bos = new BufferedOutputStream(conn.getOutputStream())) {
                byte[] xmlBytes = xml.getBytes("UTF-8");
                bos.write(xmlBytes);
                bos.flush();
            }

            //Получение ответа от сервера
            int responseCode = conn.getResponseCode();
            System.out.println("  Ответ сервера: " + responseCode + " " + conn.getResponseMessage());

        } catch (Exception e) {
            System.out.println("  Ошибка отправки: " + e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }


    public static void main(String[] args) throws Exception {
        System.out.println("ГЕНЕРАТОР ТРАНЗАКЦИЙ");
        System.out.println("Сервер: " + SERVER_URL);
        System.out.println("\n------------------------------------------");

        Scanner scanner = new Scanner(System.in);
        System.out.print("Количество отправляемых запросов: ");
        int totalRequests = scanner.nextInt();
        scanner.close();

        //Переменные для подсчета статистики отправленных запросов
        int validCount = 0;
        int badVerifCount = 0;
        int badRulesCount = 0;
        int badXmlCount = 0;

        //Генерация и отправка запросов
        for (int i = 1; i <= totalRequests; i++) {
            System.out.println("\n--- Запрос " + i + " ---");

            int r = random.nextInt(100);
            String xml;
            String type;

            if (r < 35) { // 35% - правильные
                xml = generateValid();
                type = "ПРАВИЛЬНАЯ";
                validCount++;
            } else if (r < 60) { // 25% - ошибки верификации
                xml = generateBadVerification();
                type = "ОШИБКА ВЕРИФИКАЦИИ (rejected)";
                badVerifCount++;
            } else if (r < 90) { // 30% - нарушение правил
                xml = generateBadRules();
                type = "НАРУШЕНИЕ ПРАВИЛ (blocked)";
                badRulesCount++;
            } else { // 10% - неправильный XML
                xml = generateBadXml();
                type = "НЕВАЛИДНЫЙ XML (ошибка парсинга)";
                badXmlCount++;
            }

            System.out.println("Тип: " + type);

            if (xml != null) {
                String preview = xml.length() > 150 ? xml.substring(0, 150) + "..." : xml;
                System.out.println("XML: " + preview);
                send(xml);
            }

            //Пауза между запросами (0.5 с)
            Thread.sleep(500);
        }

        System.out.println("\n------------------------------------------");
        System.out.println("СТАТИСТИКА:");
        System.out.println("  Правильных (approved): " + validCount);
        System.out.println("  Ошибок верификации (rejected): " + badVerifCount);
        System.out.println("  Нарушений правил (blocked): " + badRulesCount);
        System.out.println("  Невалидных XML (ошибка парсинга): " + badXmlCount);
    }
}