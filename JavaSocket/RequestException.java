// Defines a custom exception class used to handle errors in requests
public class RequestException extends Exception {
    // Stores the custom error code
    private final String code;

    // Constructor that accepts both error code and message
    public RequestException(String code, String message) {
        // Passes the error message to the parent Exception class
        super(message);
        // Assigns the error code to the class field
        this.code = code;
    }

    // Getter method to retrieve the error code
    public String getCode() {
        // Returns the stored error code
        return code;
    }
}