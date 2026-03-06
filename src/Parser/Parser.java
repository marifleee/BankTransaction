package Parser;

import Model.*;
import org.w3c.dom.*;
import javax.xml.parsers.*;
import java.io.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;


public class Parser {
    public static Transaction parseTransaction(String xml) throws Exception {


        // Проверка, что это действительно XML (наличие открывающего тега)
        if (!xml.trim().startsWith("<?xml")) {
            throw new ParserException("NOT_XML_CONTENT", "Полученные данные не являются XML");
        }


        Document doc;
        try {
            //Cоздание парсера
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance(); // создание фабрики
            DocumentBuilder builder = factory.newDocumentBuilder(); //

            //Подготовка данных, загрузка XML
            byte[] bytes = xml.getBytes("UTF-8");               //преобразование XML-строки в массив байт
            ByteArrayInputStream input = new ByteArrayInputStream(bytes);  //поток (ввода) для чтения байт
            doc = builder.parse(input);                                    //парсер разбирает поток ввода и создает древовидную структуру Document

        } catch (Exception e) {
            String errorMessage = e.getMessage() != null ? e.getMessage() : "Неизвестная ошибка";

            if (errorMessage.contains("Content is not allowed in prolog")) {
                throw new ParserException("INVALID_XML_FORMAT",
                        "Некорректный формат XML " + errorMessage);
            } else {
                throw new ParserException("XML_PARSE_ERROR",
                        "Не удалось распарсить XML: " + errorMessage);
            }
        }


        //Получение корневого элемента
        Element root = doc.getDocumentElement();
        if (root == null) {
            throw new ParserException("NO_ROOT_ELEMENT", "Отсутствует корневой элемент");
        }

        // Проверка корневого элемента
        if (!"Transaction".equals(root.getNodeName())) {
            throw new ParserException("INVALID_ROOT_ELEMENT",
                    "Ожидался корневой элемент 'Transaction', получен: '" + root.getNodeName() + "'");
        }

        //Создание транзакции
        Transaction transaction = new Transaction();

        //Чтение атрибутов транзакции
        String id = root.getAttribute("Id");
        String registered = root.getAttribute("Registered");

        transaction.setId(id);
        transaction.setRegistered(LocalDateTime.parse(registered));

        //Парсинг вложенных элементов
        //Клиент
        NodeList clientNodes = doc.getElementsByTagName("Client"); //находит все элементы с именем Client, возвращает список узлов
        if (clientNodes.getLength() == 0) {
            throw new ParserException("MISSING_ELEMENT", "Не найден обязательный элемент 'Client'");
        }

        Element clientElem = (Element) clientNodes.item(0); //первый найденный элемент
        Client client = new Client();

        client.setClientId(getTextContent(clientElem, "RId"));
        client.setName(getTextContent(clientElem, "Name"));
        client.setCountry(getTextContent(clientElem, "Country"));
        client.setPassportRid(getTextContent(clientElem, "PassportRid"));

        //Карта
        NodeList cardNodes = clientElem.getElementsByTagName("Card");
        if (cardNodes.getLength() == 0) {
            throw new ParserException("MISSING_ELEMENT", "Не найден обязательный элемент 'Card' в Client");
        }

        Element cardElem = (Element) cardNodes.item(0);
        Card card = new Card();

        card.setPan(getTextContent(cardElem, "Pan"));
        card.setCvv(getTextContent(cardElem, "CVV"));

        //Проверка на ошибки при преобразовании типов
        String validDateStr = getTextContent(cardElem, "ValidDate");
        if (validDateStr != null && !validDateStr.isEmpty()) {
            try {
                card.setValidDate(LocalDate.parse(validDateStr));
            } catch (DateTimeParseException e) {
                throw new ParserException("INVALID_DATE_FORMAT",
                        "Неверный формат даты ValidDate. Ожидается: yyyy-MM-dd, получено: " + validDateStr);
            }
        }

        client.setCard(card);

        //Терминал
        NodeList terminalNodes = doc.getElementsByTagName("Terminal");
        if (terminalNodes.getLength() == 0) {
            throw new ParserException("MISSING_ELEMENT", "Не найден обязательный элемент 'Terminal'");
        }

        Element terminalElem = (Element) terminalNodes.item(0);

        Terminal terminal = new Terminal();
        terminal.setTerminalId(getTextContent(terminalElem, "Rid"));
        terminal.setCountry(getTextContent(terminalElem, "Country"));

        //Проверка на ошибки при преобразовании типов
        String ccyStr = getTextContent(terminalElem, "Ccy");
        if (ccyStr != null && !ccyStr.isEmpty()) {
            try {
                terminal.setCcy(Integer.parseInt(ccyStr));
            } catch (NumberFormatException e) {
                throw new ParserException("INVALID_NUMBER",
                        "Неверный формат числа Ccy: " + ccyStr);
            }
        }

        String balanceStr = getTextContent(terminalElem, "Balance");
        if (balanceStr != null && !balanceStr.isEmpty()) {
            try {
                terminal.setBalance(Integer.parseInt(balanceStr));
            } catch (NumberFormatException e) {
                throw new ParserException("INVALID_NUMBER",
                        "Неверный формат числа Balance: " + balanceStr);
            }
        }

        NodeList cashNodes = doc.getElementsByTagName("Cash");
        if (cashNodes.getLength() == 0) {
            throw new ParserException("MISSING_ELEMENT", "Не найден обязательный элемент 'Cash'");
        }

        Element cashElem = (Element) cashNodes.item(0);
        Cash cash = new Cash();

        //Кэш
        String cashCcyStr = getTextContent(cashElem, "Ccy");
        if (cashCcyStr != null && !cashCcyStr.isEmpty()) {
            try {
                cash.setCcy(Integer.parseInt(cashCcyStr));
            } catch (NumberFormatException e) {
                throw new ParserException("INVALID_NUMBER",
                        "Неверный формат числа Ccy в Cash: " + cashCcyStr);
            }
        }

        String amtStr = getTextContent(cashElem, "Amt");
        if (amtStr != null && !amtStr.isEmpty()) {
            try {
                cash.setAmt(Integer.parseInt(amtStr));
            } catch (NumberFormatException e) {
                throw new ParserException("INVALID_NUMBER",
                        "Неверный формат числа Amt: " + amtStr);
            }
        }

        //Окончательная сборка транзакции
        transaction.setClient(client);
        transaction.setTerminal(terminal);
        transaction.setCash(cash);

        return transaction;

    }

    // Метод для получения текста из тега
    private static String getTextContent(Element parent, String tagName) {
        //Поиск элементов с указанным тегом
        NodeList list = parent.getElementsByTagName(tagName);

        //Если элемент не найден, возвращает пустую строку
        if (list.getLength() == 0) return "";

        Element element = (Element) list.item(0);   //Берем первый найденный элемент
        Node textNode = element.getFirstChild();          //Первый дочерний узел (обычно текстовый)

        if (textNode != null) {
            return textNode.getNodeValue();  //Возвращаем текст из узла
        } else {
            return "";  //Возвращаем пустую строку
        }
    }

    // Метод для вывода информации о транзакции
    public static void printTransaction(Transaction transaction) {
        System.out.println("\nДанные о транзакции");
        System.out.println("Транзакция:");
        System.out.println("  ID: " + transaction.getId());
        System.out.println("  Дата регистрации: " + transaction.getRegistered());

        Client client = transaction.getClient();
        System.out.println("\nКлиент:");
        System.out.println("  ID: " + client.getClientId());
        System.out.println("  Имя: " + client.getName());
        System.out.println("  Страна: " + client.getCountry());
        System.out.println("  Паспорт: " + client.getPassportRid());

        Card card = client.getCard();
        System.out.println("\nКарта:");
        System.out.println("  Pan: " + card.getPan());
        System.out.println("  CVV: " + card.getCvv());
        System.out.println("  Срок действия: " + card.getValidDate());
        System.out.println("  Карта действительна: " + (card.isValidDate() ? "Да" : "Нет"));

        Terminal terminal = transaction.getTerminal();
        System.out.println("\nТерминал:");
        System.out.println("  ID: " + terminal.getTerminalId());
        System.out.println("  Страна: " + terminal.getCountry());
        System.out.println("  Валюта: " + terminal.getCcy());
        System.out.println("  Баланс: " + terminal.getBalance());

        Cash cash = transaction.getCash();
        System.out.println("\nНаличные:");
        System.out.println("  Валюта: " + cash.getCcy());
        System.out.println("  Сумма: " + cash.getAmt());
        System.out.println("================================\n");

    }

}
