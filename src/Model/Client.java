package Model;

public class Client {
    private String clientId;
    private String name;
    private String country;
    private String passportRid;
    private Card card;

    //Конструкторы
    public Client() {}

    public Client(String clientId, String name, String country, String passportRid, Card card) {
        this.clientId = clientId;
        this.name = name;
        this.country = country;
        this.passportRid = passportRid;
        this.card = card;
    }

    //Геттеры и сеттеры
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getPassportRid() { return passportRid; }
    public void setPassportRid(String passportRid) { this.passportRid = passportRid; }

    public Card getCard() { return card; }
    public void setCard(Card card) { this.card = card; }


    //Наличие паспортных данных в корректном виде
    public boolean hasValidPassport() {
        // Данные паспорта не null и не пустые
        if (passportRid == null || passportRid.isEmpty()) {
            return false;
        }
        String regex = "^\\d{4}-\\d{6}$";
        return passportRid.matches(regex);
    }

    //Проверка имени
    public boolean isValidFullName() {
        // Проверяем, что имя не null и не пустое
        if (name == null || name.isEmpty()) {
            return false;
        }

        //Только буквы (русские и английские)
        //Три части, разделенные пробелами
        //Каждая часть начинается с заглавной буквы
        String regex = "^[А-ЯA-Z][а-яa-z]+\\s[А-ЯA-Z][а-яa-z]+\\s[А-ЯA-Z][а-яa-z]+$";

        return name.matches(regex);
    }
}
