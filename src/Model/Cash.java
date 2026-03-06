package Model;

public class Cash {
    private int ccy;
    private int amt;

    // Конструктор по умолчанию
    public Cash() {
    }

    // Конструктор с параметрами
    public Cash(int ccy, int amt) {
        this.ccy = ccy;
        this.amt = amt;
    }

    public int getCcy() {return ccy;}
    public void setCcy(int ccy) {this.ccy = ccy;}

    public int getAmt() {return amt;}
    public void setAmt(int amt) {this.amt = amt;}
}
