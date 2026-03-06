package Parser;

public class ParserException extends Exception {
    private final String errorType;
    private final String details;

    public ParserException(String errorType, String details) {
        super(errorType + ": " + details);
        this.errorType = errorType;
        this.details = details;
    }

    public String getErrorType() {return errorType;}
    public String getDetails() {return details;}

}
