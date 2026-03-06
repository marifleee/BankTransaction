package Model;

public class Terminal {
    private String terminalId;
    private String country;
    private int ccy;       // код валюты
    private int balance;

    //Конструкторы
    public Terminal() {}

    public Terminal(String terminalId, String country, int ccy, int balance) {
        this.terminalId = terminalId;
        this.country = country;
        this.ccy = ccy;
        this.balance = balance;
    }

    //Геттеры и сеттеры
    public String getTerminalId() { return terminalId; }
    public void setTerminalId(String terminalId) { this.terminalId = terminalId; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public int getCcy() { return ccy; }
    public void setCcy(int ccy) { this.ccy = ccy; }

    public int getBalance() { return balance; }
    public void setBalance(int balance) { this.balance = balance; }


    //Проверка наличия достаточной суммы
    public boolean enoughFunds(int amount) {
        return balance >= amount;
    }

    //Снятие денег
    public void withdraw(int amount) {
        if (enoughFunds(amount)) {
            balance -= amount;
        } else {
            throw new RuntimeException("Недостаточно средств на терминале");
        }
    }

    //Внесение
    public void deposit(int amount) {
        balance += amount;
    }
}
