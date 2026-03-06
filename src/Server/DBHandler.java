package Server;

import Model.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;


public class DBHandler implements AutoCloseable {

    private static final String URL = "jdbc:sqlite" +
            ":Transaction";
    private Connection connection;  //Объект представляющий соединение с БД


    // Формат даты
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    // Формат даты и времени
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    // Конструктор - установка соединения
    public DBHandler() {
        try {
            connection = DriverManager.getConnection(URL);  //Установка соединения с БД, используя переданный URL
            System.out.println("Подключение к БД установлено");
        } catch (SQLException e) {
            System.err.println("Ошибка подключения к БД: " + e.getMessage());
        }
    }

    //Закрытие соединения
    @Override
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Соединение с БД закрыто");
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при закрытии соединения: " + e.getMessage());
        }
    }

    // 1. СТРАНА
    //Сохранение страны в БД
    public void addCountry(String countryCode, int countryId) {
        if (!isCountryExists(countryCode)) {
            String sql = "INSERT INTO Country (Country_code, Country_id) VALUES (?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, countryCode);
                pstmt.setInt(2, countryId);
                pstmt.executeUpdate();
                System.out.println("Страна добавлена: " + countryCode);
            } catch (SQLException e) {
                System.err.println("Ошибка при добавлении страны " + countryCode + ": " + e.getMessage());
            }
        } else {
            System.out.println("Страна с кодом " + countryCode + " уже есть");
        }
    }

    //Проверка существования страны в БД
    private boolean isCountryExists(String countryCode) {
        String sql = "SELECT 1 FROM Country WHERE Country_code = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, countryCode);
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.err.println("Ошибка при проверке страны " + countryCode + ": " + e.getMessage());
            return false;
        }
    }

    // 2. КЛИЕНТ
    //Сохранение клиента в БД
    public void saveClient(Client client) throws SQLException {
        if (!isClientExists(client.getClientId())) {
            //Клиента нет - добавляем нового
            String sql = "INSERT INTO Client (Client_id, Name, Country_code, PassportRid) VALUES (?, ?, ?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, client.getClientId());
                pstmt.setString(2, client.getName());
                pstmt.setString(3, client.getCountry());
                pstmt.setString(4, client.getPassportRid());
                pstmt.executeUpdate();
                System.out.println("Клиент добавлен: " + client.getClientId());
            }
        } else {
            //Проверка, совпадения данных с данными из базы
            Client existingClient = getClientById(client.getClientId());

            if (existingClient != null) {
                if (existingClient.getName().equals(client.getName()) &&
                        existingClient.getCountry().equals(client.getCountry()) &&
                        existingClient.getPassportRid().equals(client.getPassportRid())) {

                    System.out.println("Клиент с ID " + client.getClientId() + " уже существует");
                } else {
                    throw new SQLException("Ошибка: клиент с ID " + client.getClientId() +
                            " уже существует, но данные не совпадают");
                }
            }
        }
    }

    //Проверка существование клиента в базе
    private boolean isClientExists(String clientId) {
        String sql = "SELECT 1 FROM Client WHERE Client_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, clientId);
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.err.println("Ошибка при проверке клиента " + clientId + ": " + e.getMessage());
            return false;
        }
    }

    //Получение клиента из базы по ID
    public Client getClientById(String clientId) {
        String sql = "SELECT * FROM Client WHERE Client_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, clientId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                Card card = getClientCard(clientId);

                return new Client(
                        rs.getString("Client_id"),
                        rs.getString("Name"),
                        rs.getString("Country_code"),
                        rs.getString("PassportRid"),
                        card
                );
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при получении клиента " + clientId + ": " + e.getMessage());
        }
        return null;
    }

    //Поиск клиентов по имени из базы
    public List<Client> getClientsByName(String name) {
        List<Client> clients = new ArrayList<>();
        String sql = "SELECT * FROM Client WHERE Name = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, name);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                String clientId = rs.getString("Client_id");
                Card card = getClientCard(clientId);

                Client client = new Client(
                        clientId,
                        rs.getString("Name"),
                        rs.getString("Country_code"),
                        rs.getString("PassportRid"),
                        card
                );
                clients.add(client);
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при получении клиентов по имени " + name + ": " + e.getMessage());
        }

        return clients;
    }

    //Получение карты по ID клиента
    private Card getClientCard(String clientId) {
        String sql = "SELECT * FROM Card WHERE Client_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, clientId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String validDateStr = rs.getString("ValidDate");
                LocalDate validDate = LocalDate.parse(validDateStr, DATE_FORMATTER);

                return new Card(
                        rs.getString("Pan"),
                        rs.getString("CVV"),
                        validDate
                );
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при получении карты клиента " + clientId + ": " + e.getMessage());
        }
        return null;
    }

    // 3. КАРТА
    //Сохранение карты в БД
    public void saveCard(Card card, String clientId) throws SQLException {
        if (!isCardExists(card.getPan(), clientId)) {
            // Карты нет - добавляем новую
            String sql = "INSERT INTO Card (Pan, ValidDate, CVV, Client_id) VALUES (?, ?, ?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, card.getPan());
                pstmt.setString(2, card.getValidDate().toString());
                pstmt.setString(3, card.getCvv());
                pstmt.setString(4, clientId);
                pstmt.executeUpdate();
                System.out.println("Карта добавлена: " + card.getPan());
            }
        } else {
            //Проверка совпадения данных
            Card existingCard = getCardByPan(card.getPan(), clientId);

            if (existingCard != null) {
                if (existingCard.getCvv().equals(card.getCvv()) &&
                        existingCard.getValidDate().equals(card.getValidDate())) {

                    System.out.println("Карта " + card.getPan() + " для клиента " + clientId + " уже существует");
                } else {
                    throw new SQLException("Ошибка: карта " + card.getPan() + " для клиента " + clientId +
                            " уже существует, но данные не совпадают");
                }
            }
        }
    }

    //Проверка существования карты в базе
    private boolean isCardExists(String pan, String clientId) {
        String sql = "SELECT 1 FROM Card WHERE Pan = ? AND Client_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, pan);
            pstmt.setString(2, clientId);
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.err.println("Ошибка при проверке карты " + pan + ": " + e.getMessage());
            return false;
        }
    }

    //Получение карты из БД по ID клиента и Pan карты
    public Card getCardByPan(String pan, String clientId) {
        String sql = "SELECT * FROM Card WHERE Pan = ? AND Client_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, pan);
            pstmt.setString(2, clientId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String validDateStr = rs.getString("ValidDate");
                LocalDate validDate = LocalDate.parse(validDateStr, DATE_FORMATTER);

                return new Card(
                        rs.getString("Pan"),
                        rs.getString("CVV"),
                        validDate
                );
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при получении карты " + pan + ": " + e.getMessage());
        }
        return null;
    }

    // 4. ТЕРМИНАЛ
    public void saveTerminal(Terminal terminal) throws SQLException {
        if (!isTerminalExists(terminal.getTerminalId())) {
            // Терминала нет - добавляем новый
            String sql = "INSERT INTO Terminal (Terminal_id, Country_code, Ccy, Balance) VALUES (?, ?, ?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, terminal.getTerminalId());
                pstmt.setString(2, terminal.getCountry());
                pstmt.setInt(3, terminal.getCcy());
                pstmt.setInt(4, terminal.getBalance());
                pstmt.executeUpdate();
                System.out.println("Терминал добавлен: " + terminal.getTerminalId());
            }
        } else {
            //Проверка совпадения данных
            Terminal existingTerminal = getTerminalById(terminal.getTerminalId());

            if (existingTerminal != null) {
                if (existingTerminal.getCountry().equals(terminal.getCountry()) &&
                        existingTerminal.getCcy() == terminal.getCcy() &&
                        existingTerminal.getBalance() == terminal.getBalance()) {

                    System.out.println("Терминал с ID " + terminal.getTerminalId() + " уже существует");
                } else {
                    throw new SQLException("Ошибка: терминал с ID " + terminal.getTerminalId() +
                            " уже существует, но данные не совпадают");
                }
            }
        }
    }

    private boolean isTerminalExists(String terminalId) {
        String sql = "SELECT 1 FROM Terminal WHERE Terminal_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, terminalId);
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.err.println("Ошибка при проверке терминала " + terminalId + ": " + e.getMessage());
            return false;
        }
    }

    public Terminal getTerminalById(String terminalId) {
        String sql = "SELECT * FROM Terminal WHERE Terminal_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, terminalId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return new Terminal(
                        rs.getString("Terminal_id"),
                        rs.getString("Country_code"),
                        rs.getInt("Ccy"),
                        rs.getInt("Balance")
                );
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при получении терминала " + terminalId + ": " + e.getMessage());
        }
        return null;
    }

    // 5. ТРАНЗАКЦИЯ
    public boolean saveFullTransaction(Transaction transaction) {
        if (connection == null) {
            System.err.println("Ошибка: Нет соединения с БД");
            return false;
        }

        boolean originalAutoCommit = true;

        try {
            originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            String sql = "INSERT INTO TransactionRecord (Id, Registered, Client_id, Terminal_id, Pan, Ccy, Amt, Status, Fraud, Comment) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, transaction.getId());
                pstmt.setString(2, transaction.getRegistered().toString());
                pstmt.setString(3, transaction.getClient().getClientId());
                pstmt.setString(4, transaction.getTerminal().getTerminalId());
                pstmt.setString(5, transaction.getClient().getCard().getPan());
                pstmt.setInt(6, transaction.getCash().getCcy());
                pstmt.setInt(7, transaction.getCash().getAmt());
                pstmt.setString(8, transaction.getStatus());
                pstmt.setInt(9, transaction.getFraud()); // Fraud по умолчанию 0
                pstmt.setString(10, transaction.getComment());

                pstmt.executeUpdate();
                System.out.println("Сохранение транзакции в базу: " + transaction.getId());
            }

            Client client = transaction.getClient();
            Terminal terminal = transaction.getTerminal();
            Card card = client.getCard();

            addCountry(terminal.getCountry(), terminal.getCcy());
            saveClient(client);
            saveCard(card, client.getClientId());
            saveTerminal(terminal);

            connection.commit();
            return true;

        } catch (SQLException e) {
            System.err.println("Ошибка! Откат транзакции...");
            System.err.println("Причина: " + e.getMessage());

            try {
                if (connection != null) {
                    connection.rollback();
                    System.out.println("Откат выполнен успешно");
                }
            } catch (SQLException ex) {
                System.err.println("Ошибка при откате: " + ex.getMessage());
            }

            return false;

        } finally {
            try {
                if (connection != null) {
                    connection.setAutoCommit(originalAutoCommit);
                }
            } catch (SQLException e) {
                System.err.println("Ошибка при восстановлении auto-commit: " + e.getMessage());
            }
        }
    }

    public Transaction getTransactionById(String transactionId) {
        String sql = "SELECT * FROM TransactionRecord WHERE Id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, transactionId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String clientId = rs.getString("Client_id");
                String terminalId = rs.getString("Terminal_id");
                String pan = rs.getString("Pan");

                Client client = getClientById(clientId);
                Terminal terminal = getTerminalById(terminalId);
                Cash cash = new Cash(
                        rs.getInt("Ccy"),
                        rs.getInt("Amt")
                );


                LocalDateTime registered = LocalDateTime.parse(rs.getString("Registered"), DATETIME_FORMATTER);

                Transaction transaction = new Transaction(
                        rs.getString("Id"),
                        registered,
                        client,
                        terminal,
                        cash
                );


                //Установка дополнительных поля
                transaction.setStatus(rs.getString("Status"));
                transaction.setComment(rs.getString("Comment"));

                return transaction;
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при получении транзакции " + transactionId + ": " + e.getMessage());
        }
        return null;
    }

    //Обновление транзакции по ID (поля Status, Fraud и Comment)
    public boolean updateTransaction(Transaction transaction) {
        if (connection == null) {
            System.err.println("Ошибка: Нет соединения с БД");
            return false;
        }

        if (transaction == null || transaction.getId() == null) {
            System.err.println("Ошибка: Транзакция или её ID не могут быть null");
            return false;
        }

        String sql = "UPDATE TransactionRecord SET Status = ?, Fraud = ?, Comment = ? WHERE Id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, transaction.getStatus());
            pstmt.setInt(2, transaction.getFraud());
            pstmt.setString(3, transaction.getComment());
            pstmt.setString(4, transaction.getId());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("Транзакция " + transaction.getId() + " обновлена");
                return true;
            } else {
                System.err.println("Транзакция " + transaction.getId() + " не найдена");
                return false;
            }

        } catch (SQLException e) {
            System.err.println("Ошибка обновления транзакции " + transaction.getId() + ": " + e.getMessage());
            return false;
        }
    }
}
