// Imports LocalDateTime to store the creation timestamp of the measure
import java.time.LocalDateTime;

// Defines the Measure class to represent a sensor reading with timestamp
public class Measure {
    // Stores the name or identifier of the room
    private final String room;
    // Stores the type of measured parameter
    private final String parameter;
    // Stores the numerical value of the measurement
    private final double value;
    // Stores the exact date and time when the measurement was recorded
    private final LocalDateTime timestamp;

    // Constructor to initialize attributes and automatically set the current timestamp
    public Measure(String room, String parameter, double value) {
        // Assigns the room parameter to the instance field
        this.room = room;
        // Assigns the parameter name to the instance field
        this.parameter = parameter;
        // Assigns the numerical value to the instance field
        this.value = value;
        // Captures the current system date and time
        this.timestamp = LocalDateTime.now();
    }

    // Getter method to retrieve the room name
    public String getRoom() {
        // Returns the stored room name
        return room;
    }

    // Getter method to retrieve the measured parameter
    public String getParameter() {
        // Returns the stored parameter name
        return parameter;
    }

    // Getter method to retrieve the measurement value
    public double getValue() {
        // Returns the stored numerical value
        return value;
    }

    // Getter method to retrieve the measurement timestamp
    public LocalDateTime getTimestamp() {
        // Returns the stored timestamp
        return timestamp;
    }
}
