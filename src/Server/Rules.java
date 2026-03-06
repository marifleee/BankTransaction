package Server;

import Model.*;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;

/*Проверка по:
    1. Список заблокированных клиентов;
    2. Список поддерживаемых валют;
    3. Стоп-список стран;
    4. Неподдерживаемые BIN-номера карт платёжных систем;
    5. Ограничения по сумме транзакции;
    6. Стоп-список паспортов.
 */

public class Rules {
    //Списки для хранения правил
    private static final Map<String, String[]> blockedClients = new HashMap<>();    //ключ - ID клиента (строка), значение - массив строк с данными
    private static final Set<String> blockedCountries = new HashSet<>();            //для хранения стран из стоп-листа
    private static final Set<Integer> allowedCurrencies = new HashSet<>();          //для поддерживаемых валют
    private static final Set<Integer> blockedBins = new HashSet<>();                //для заблокированных BIN-номеров платежных систем
    private static final Set<String> blockedPassports = new HashSet<>();            //для заблокированных паспортов

    //Флаг успешной загрузки всех правил
    private static boolean rulesLoaded = false;

    //Лимиты сумм
    public static final int MAX_AMOUNT = 150000;
    public static final int MIN_AMOUNT = 100;

    //Инициализация - загрузка правил при запуске
    static {
        loadAllRules();
    }

    //Метод загрузки всех правил из файлов
    private static void loadAllRules() {
        try {

            loadBlockedClients();    //Загрузка заблокированных клиентов
            loadBlockedCountries();  //Загрузка списка заблокированных стран
            loadAllowedCurrencies(); //Загрузка списка разрешенных валют
            loadBlockedBins();       //Загрузка списка запрещенных BIN-номеров
            loadBlockedPassports();  //Загрузка списка заблокированных паспортов

            rulesLoaded = true;

        } catch (Exception e) {
            rulesLoaded = false;
        }
    }

    //Загрузка заблокированных клиентов
    private static void loadBlockedClients() {
        blockedClients.clear();
        Path clientsPath = Paths.get("resources/clients_blacklist.txt");

        try (BufferedReader reader = Files.newBufferedReader(clientsPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split("\\|");
                if (parts.length >= 6) {
                    blockedClients.put(parts[0].trim(), parts);
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при загрузке черного списка: " + e.getMessage());
        }
    }

    //Загрузка списка заблокированных стран
    private static void loadBlockedCountries() {
        blockedCountries.clear();
        Path countriesPath = Paths.get("resources/countries_blacklist.txt");

        try (BufferedReader reader = Files.newBufferedReader(countriesPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String country = line.trim();
                if (!country.isEmpty()) {
                    blockedCountries.add(country.toUpperCase());
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при загрузке черного списка стран: " + e.getMessage());
        }
    }

    //Загрузка списка разрешенных валют
    private static void loadAllowedCurrencies() {
        allowedCurrencies.clear();
        Path currenciesPath = Paths.get("resources/currencies.txt");

        try (BufferedReader reader = Files.newBufferedReader(currenciesPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String currency = line.trim();
                if (currency.isEmpty()) continue;

                try {
                    int currencyCode = Integer.parseInt(currency);
                    allowedCurrencies.add(currencyCode);
                } catch (NumberFormatException e) {
                    System.err.println("Ошибка формата кода валюты '" + currency + "': " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при загрузке списка разрешенных валют: " + e.getMessage());
        }
    }

    //Загрузка списка запрещенных BIN-номеров
    private static void loadBlockedBins() {
        blockedBins.clear();
        Path binsPath = Paths.get("resources/bins_blacklist.txt");

        try (BufferedReader reader = Files.newBufferedReader(binsPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String bin = line.trim();
                if (bin.isEmpty()) continue;

                if (bin.length() >= 6) {
                    try {
                        int binValue = Integer.parseInt(bin.substring(0, 6));
                        blockedBins.add(binValue);
                    } catch (NumberFormatException e) {
                        System.err.println("Ошибка формата BIN-номера '" + bin + "': " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при загрузке списка запрещенных BIN-номеров: " + e.getMessage());
        }
    }

    // Загрузка заблокированных паспортов
    private static void loadBlockedPassports() {
        blockedPassports.clear();
        Path passportsPath = Paths.get("resources/passports_blacklist.txt");

        try (BufferedReader reader = Files.newBufferedReader(passportsPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String passport = line.trim();
                if (!passport.isEmpty()) {
                    blockedPassports.add(passport);
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при загрузке списка заблокированных паспортов: " + e.getMessage());
        }
    }

    //Главный метод проверки транзакции по всем правилам (со списком для сбора причин отказа)
    public static boolean checkTransaction(Transaction transaction, List<String> rejectionReasons) {
        if (!rulesLoaded) {
            throw new RuntimeException("    Правила проверки не загружены. Проверка транзакций невозможна");
        }

        if (transaction == null) {
            throw new RuntimeException("    Транзакция не может быть null");
        }

        boolean isAllowed = true;

        //1. Заблокирован ли клиент
        if (!checkClient(transaction.getClient(), rejectionReasons)) {
            isAllowed = false;
        }

        //2 Заблокирована ли страна терминала
        if (!checkTerminalCountry(transaction.getTerminal(), rejectionReasons)) {
            isAllowed = false;
        }

        //3. Разрешена ли валюта операции (cash)
        if (!checkOperationCurrency(transaction.getCash(), rejectionReasons)) {
            isAllowed = false;
        }

        //4. Разрешена ли валюта терминала
        if (!checkTerminalCurrency(transaction.getTerminal(), rejectionReasons)) {
            isAllowed = false;
        }

        //5. Проверка BIN карты (первые 6 цифр PAN)
        if (!checkBin(transaction.getClient().getCard().getPan(), rejectionReasons)) {
            isAllowed = false;
        }

        //6. Корректность суммы
        if (!checkAmount(transaction.getCash(), rejectionReasons)) {
            isAllowed = false;
        }

        //7. Паспорт в стоп-листе
        if (!checkClientPassport(transaction.getClient(), rejectionReasons)) {
            isAllowed = false;
        }

        System.out.println("РЕЗУЛЬТАТ ПРОВЕРКИ: " + (isAllowed ? "Транзакция РАЗРЕШЕНА" : "Транзакция ЗАПРЕЩЕНА"));
        if (!isAllowed) {
            System.out.println("ПРИЧИНЫ ЗАПРЕТА: " + String.join("; ", rejectionReasons));
        }
        return isAllowed;
    }

    //Проверка, не заблокирован ли клиент
    private static boolean checkClient(Client client, List<String> reasons) {
        if (client == null) {
            String reason = "Данные клиента отсутствуют";
            System.out.println("    ОШИБКА: " + reason);
            reasons.add(reason);
            return false;
        }

        String clientId = client.getClientId();
        if (isBlocked(clientId)) {
            String reason = "Клиент " + clientId + " заблокирован. Причина: " + getReason(clientId);
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        System.out.println("    Клиент " + clientId + " не заблокирован");
        return true;
    }

    //Проверка паспорта клиента по стоп-листу
    private static boolean checkClientPassport(Client client, List<String> reasons) {
        if (client == null) {
            String reason = "Клиент не указан";
            reasons.add(reason);
            return false;
        }

        // Паспортные данные из поля passportRid
        String passportRid = client.getPassportRid();
        if (passportRid == null) {
            String reason = "Паспортные данные клиента " + client.getClientId() + " отсутствуют";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        //Проверка находится ли паспорт в стоп-листе
        if (blockedPassports.contains(passportRid.trim())) {
            String reason = "Паспорт клиента " + client.getClientId() +
                    " (паспорт: " + passportRid + ") находится в стоп-листе";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        System.out.println("    Паспорт клиента " + client.getClientId() + " прошел проверку");
        return true;
    }

    // Проверка не входит ли страна терминала в черный список
    private static boolean checkTerminalCountry(Terminal terminal, List<String> reasons) {
        if (terminal == null) {
            String reason = "Терминал отсутствует";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        if (terminal.getCountry() == null) {
            String reason = "Страна терминала не указана (ID терминала: " + terminal.getTerminalId() + ")";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        String country = terminal.getCountry().toUpperCase();
        if (blockedCountries.contains(country)) {
            String reason = "Страна терминала " + country + " в черном списке";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        System.out.println("    Страна терминала " + country + " разрешена");
        return true;
    }

    //Проверка поддерживается ли валюта операции системой
    private static boolean checkOperationCurrency(Cash cash, List<String> reasons) {
        if (cash == null) {
            String reason = "Данные о наличных отсутствуют";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        int currency = cash.getCcy();
        if (!allowedCurrencies.contains(currency)) {
            String reason = "Валюта операции " + currency + " не поддерживается";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        System.out.println("    Валюта операции " + currency + " поддерживается");
        return true;
    }

    //Проверка поддерживается ли валюта терминала системой
    private static boolean checkTerminalCurrency(Terminal terminal, List<String> reasons) {
        if (terminal == null) {
            String reason = "Данные о терминале отсутствуют";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        int currency = terminal.getCcy();
        if (!allowedCurrencies.contains(currency)) {
            String reason = "Валюта терминала " + currency + " не поддерживается";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        System.out.println("    Валюта терминала " + currency + " поддерживается");
        return true;
    }

    //Проверка BIN карты (первые 6 цифр PAN)
    private static boolean checkBin(String pan, List<String> reasons) {
        if (pan == null || pan.trim().isEmpty()) {
            String reason = "PAN карты не указан";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        if (pan.length() < 6) {
            String reason = "PAN карты слишком короткий для определения BIN: " + pan;
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        //Первые 6 цифр (BIN)
        try {
            int bin = Integer.parseInt(pan.substring(0, 6));

            //Проверка, есть ли BIN в списке запрещенных
            if (blockedBins.contains(bin)) {
                String reason = "BIN карты " + bin + " (PAN: " + pan + ") находится в списке запрещенных";
                System.out.println("    Внимание! " + reason);
                reasons.add(reason);
                return false;
            }

            System.out.println("    BIN карты прошел проверку: " + bin);
            return true;

        } catch (NumberFormatException e) {
            String reason = "Некорректный формат PAN (первые 6 символов не являются цифрами): " + pan;
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }
    }

    //Проверка суммы транзакции (входит ли в допустимый диапазон)
    private static boolean checkAmount(Cash cash, List<String> reasons) {
        if (cash == null) {
            String reason = "Сумма транзакции не указана";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        int amount = cash.getAmt();
        if (amount < MIN_AMOUNT) {
            String reason = "Сумма " + amount + " меньше минимально допустимой (" + MIN_AMOUNT + ")";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        if (amount > MAX_AMOUNT) {
            String reason = "Сумма " + amount + " больше максимально допустимой (" + MAX_AMOUNT + ")";
            System.out.println("    Внимание! " + reason);
            reasons.add(reason);
            return false;
        }

        System.out.println("    Сумма " + amount + " в допустимых пределах");
        return true;
    }

    public static boolean isBlocked(String clientId) {
        return blockedClients.containsKey(clientId);
    }

    public static String getReason(String clientId) {
        String[] data = blockedClients.get(clientId);
        return (data != null && data.length > 4) ? data[4].trim() : "Неизвестно";
    }

    //Заблокирована ли страна
    public static boolean isCountryBlocked(String countryCode) {
        return blockedCountries.contains(countryCode.toUpperCase());
    }

    //Поддерживается ли валюта
    public static boolean isCurrencyAllowed(int currencyCode) {
        return allowedCurrencies.contains(currencyCode);
    }
}
