package Server;

import Model.*;
import java.time.LocalDateTime;

public class Verifier {

    //Проверка полей Transaction
    public static boolean verifyTransaction(Transaction transaction) {
        Terminal terminal = transaction.getTerminal();
        Cash cash = transaction.getCash();

        if (transaction == null) {
            System.out.println("    Ошибка: Транзакция не существует (null)");
            return false;
        }

        LocalDateTime now = LocalDateTime.now();

        //Проверка ID транзакции
        String transactionId = transaction.getId();
        if (isEmpty(transactionId)) {
            System.out.println("    Ошибка: ID транзакции не должен быть пустым");
            return false;
        }

        // Проверка даты регистрации
        LocalDateTime registered = transaction.getRegistered();
        if (registered == null) {
            System.out.println("    Ошибка: Дата регистрации не должна быть пустой");
            return false;
        }
        if (registered.isAfter(now)) {
            System.out.println("    Ошибка: Дата регистрации не должна быть в будущем");
            return false;
        }

        // Проверка клиента
        if (!verifyClient(transaction.getClient())) {
            System.out.println("    Ошибка: Данные клиента некорректны");
            return false;
        }

        // Проверка терминала
        if (!verifyTerminal(transaction.getTerminal())) {
            System.out.println("    Ошибка: Данные терминала некорректны");
            return false;
        }

        // Проверка Cash
        if (!verifyCash(transaction.getCash())) {
            System.out.println("    Ошибка: Данные Cash некорректны");
            return false;
        }

        // Проверка соответствия валюты терминала и валюты выдачи
        if (terminal.getCcy() != cash.getCcy()) {
            System.out.println("    Ошибка: Валюта терминала (" + terminal.getCcy() +
                    ") должна совпадать с валютой выдачи (" + cash.getCcy() + ")");
            return false;
        }

        // Проверка, что баланс терминала больше или равен сумме выдачи
        if (terminal.getBalance() < cash.getAmt()) {
            System.out.println("    Ошибка: Недостаточно средств в терминале. Баланс: " +
                    terminal.getBalance() + ", запрошено: " + cash.getAmt());
            return false;
        }

        // Все проверки пройдены успешно
        System.out.println("    Транзакция успешно прошла проверку");
        return true;
    }

    //-------------------------------------------------------------------------------------------------------------------------------------
    //Проверка полей Client: true если клиент корректен, иначе false
    public static boolean verifyClient(Client client) {
        //Метод возвращает false, если:
        //клиента "не существует"
        if (client == null) {
            System.out.println("    Ошибка: Клиент не существует (null)");
            return false;
        }

        //карты "не существует"
        Card card = client.getCard();
        if (card == null) {
            System.out.println("    Ошибка: Карта клиента не существует (null)");
            return false;
        }

        //поле ClientId некорректно
        String clientId = client.getClientId();
        if (isEmpty(clientId)) {
            System.out.println("    Ошибка: ClientId не должен быть пустым");
            return false;
        }
        if (!clientId.matches("^[A-Z0-9]+$")) {
            System.out.println("    Ошибка: ClientId должен состоять только из заглавных букв и цифр. Текущее значение: " + clientId);
            return false;
        }

        //имя клиента некорректно
        if (!client.isValidFullName()) {
            System.out.println("    Ошибка: Имя клиента должно состоять из 3-х буквенных частей (ФИО), начинающихся с заглавной буквы");
            return false;
        }

        //поле Country некорректно
        String country = client.getCountry();
        if (isEmpty(country)) {
            System.out.println("    Ошибка: Поле Country не должно быть пустым");
            return false;
        }
        if (!country.matches("^[A-Z]{2}$")) {
            System.out.println("    Ошибка: Поле Country должно состоять из 2-х заглавных букв. Текущее значение: " + country);
            return false;
        }

        //паспортные данные некорректны
        if (!client.hasValidPassport()) {
            System.out.println("    Ошибка: Паспортные данные клиента некорректны");
            return false;
        }

        //проверка карты через клиента
        if (!card.isValidCard()) {
            System.out.println("    Ошибка: Данные карты некорректны");
            return false;
        }

        System.out.println("    Поля клиента и карты прошли проверку");
        return true;
    }

    //---------------------------------------------------------------------------------------------------------------------------------------
    //Проверка полей Terminal: true если терминал корректен, иначе false
    public static boolean verifyTerminal(Terminal terminal) {
        //Метод возвращает false, если:
        //терминала "не существует"
        if (terminal == null) {
            System.out.println("    Ошибка: Терминал не существует (null)");
            return false;
        }

        //поле TerminalId пустое или состоит не только из букв и цифр
        String terminalId = terminal.getTerminalId();
        if (isEmpty(terminalId)) {
            System.out.println("    Ошибка: TerminalId не должен быть пустым");
            return false;
        }
        if (!terminalId.matches("^[A-Z0-9]+$")) {
            System.out.println("    Ошибка: TerminalId должен состоять только из заглавных букв и цифр. Текущее значение: " + terminalId);
            return false;
        }

        //поле Country пустое или состоит не из 2-х заглавных букв
        String country = terminal.getCountry();
        if (isEmpty(country)) {
            System.out.println("    Ошибка: Поле Country терминала не должно быть пустым");
            return false;
        }
        if (!country.matches("^[A-Z]{2}$")) {
            System.out.println("    Ошибка: Поле Country терминала должно состоять из 2-х заглавных букв. Текущее значение: " + country);
            return false;
        }

        //код валюты не трехзначное число
        int ccy = terminal.getCcy();
        if (ccy < 100 || ccy > 999) {
            System.out.println("    Ошибка: Код валюты терминала должен быть трехзначным числом. Текущее значение: " + ccy);
            return false;
        }

        // Баланс не должен быть отрицательным
        if (terminal.getBalance() < 0) {
            System.out.println("    Ошибка: Баланс терминала не может быть отрицательным. Текущий баланс: " + terminal.getBalance());
            return false;
        }

        System.out.println("    Поля терминала прошли проверку");
        return true;
    }

    //-----------------------------------------------------------------------------------------------------------------------------------------
    //Проверка полей Cash: возвращает true если Cash корректен, иначе false
    public static boolean verifyCash(Cash cash) {
        //Метод возвращает false, если:
        //cash "не существует"
        if (cash == null) {
            System.out.println("    Ошибка: Cash не существует (null)");
            return false;
        }

        //код валюты не трехзначное число
        int ccy = cash.getCcy();
        if (ccy < 100 || ccy > 999) {
            System.out.println("    Ошибка: Код валюты cash должен быть трехзначным числом. Текущее значение: " + ccy);
            return false;
        }

        //сумма не может быть отрицательной
        int amt = cash.getAmt();
        if (amt < 0) {
            System.out.println("    Ошибка: Сумма cash не может быть отрицательной. Текущая сумма: " + amt);
            return false;
        }

        // Все проверки пройдены успешно
        System.out.println("    Поля Cash прошли проверку");
        return true;
    }

    //Проверка, что строка пуста (null, пустая или состоит только из пробелов)
    public static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}