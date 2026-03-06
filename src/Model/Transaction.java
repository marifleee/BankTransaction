package Model;

import java.time.LocalDateTime;

public class Transaction {
    private String id;
    private LocalDateTime registered;
    private Client client;
    private Terminal terminal;
    private Cash cash;
    private String status;
    private int fraud;
    private String comment;

    // Конструкторы
    public Transaction() {}

    public Transaction(String id, LocalDateTime registered, Client client, Terminal terminal, Cash cash) {
        this.id = id;
        this.registered = registered;
        this.client = client;
        this.terminal = terminal;
        this.cash = cash;
    }

    //Геттеры и сеттеры
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public LocalDateTime getRegistered() { return registered; }
    public void setRegistered(LocalDateTime registered) { this.registered = registered; }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public Terminal getTerminal() { return terminal; }
    public void setTerminal(Terminal terminal) { this.terminal = terminal; }

    public Cash getCash() {return cash;}
    public void setCash(Cash cash) {this.cash = cash;}

    public String getStatus() {return status;}
    public void setStatus(String status) {this.status = status;}

    public int getFraud() {return fraud;}
    public void setFraud(int fraud) {this.fraud = fraud;}

    public String getComment() {return comment;}
    public void setComment(String comment) {this.comment = comment;}

    //Проверка, является ли транзакция международной
    public boolean isCrossBorder() {
        return client != null && terminal != null &&
                !client.getCountry().equalsIgnoreCase(terminal.getCountry());
    }

}
