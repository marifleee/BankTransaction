package Model;

import java.time.LocalDate;

public class Card {
    private String pan;
    private String cvv;
    private LocalDate validDate;

    // Конструктор
    public Card() {}

    public Card(String pan, String cvv, LocalDate validDate) {
        this.pan = pan;                 //поле класса - присваиваемое значение
        this.cvv = cvv;
        this.validDate = validDate;
    }

    //Методы доступа к полям класса
    public String getPan() { return pan; }
    public void setPan(String pan) { this.pan = pan; }

    public String getCvv() { return cvv; }
    public void setCvv(String cvv) { this.cvv = cvv; }

    public LocalDate getValidDate() { return validDate; }
    public void setValidDate(LocalDate validDate) { this.validDate = validDate; }

    //Проверка корректность всех полей к
    public boolean isValidCard() {
        return algorithmLuhn()
                && pan.charAt(0) != '0'
                && pan.length() >= 13
                && pan.length() <= 19
                && isValidCvv() && isValidDate();
    }

    // Проверка номера карты по алгоритму Луна
    private boolean algorithmLuhn() {
        //Если строка содержит пустое значение, или строка пустая, или содержит не только цифры
        if (pan == null || pan.isEmpty() || !pan.matches("\\d+")) {
            return false;
        }

        int sum = 0;
        boolean alternate = false; //переключатель для проверки цифр

        for (int i = pan.length() - 1; i >= 0; i--) {
            int digit = Character.getNumericValue(pan.charAt(i)); //символ в позиции i, преобразует символ в число

            //Удвоение каждой второй цифры (alternate = true)
            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    digit = digit % 10 + 1;
                }
            }

            sum += digit; //накопление суммы
            alternate = !alternate;
        }

        return sum % 10 == 0;   //сумма всех цифр должна делиться на 10 без остатка
    }

    //Проверка на истечение срока действия карты
    public boolean isValidDate() {
        return validDate.isAfter(LocalDate.now());
    }

    //Проверка корректности CVV-кода (состоит из 3х-цифр)
    public boolean isValidCvv() {
        return cvv != null && cvv.matches("\\d{3}");
    }

}
