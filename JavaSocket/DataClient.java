// Imports input and output stream classes
import java.io.*;
// Imports networking classes for sockets
import java.net.*;
// Imports Scanner for reading user input from console and Vector for lists
import java.util.Scanner;
// Imports Vector collection for storing parameters and lines
import java.util.Vector;

// Defines the client class to send measurements and request reports from DataServer
public class DataClient {

    // Stores the server hostname or IP address
    private final String host;
    // Stores the server port number
    private final int port;

    // Constructor to initialize the client with server host and port
    public DataClient(String host, int port) {
        // Assigns the server host to the instance field
        this.host = host;
        // Assigns the server port to the instance field
        this.port = port;
    }

    // Sends a raw protocol message to the server and prints the full response
    private String sendRequest(String header, Vector < String > payloadLines) {
        // Opens a new Socket connection to the server using try-with-resources
        try (Socket socket = new Socket(host, port);
            // Creates a PrintWriter with auto-flush to send lines to the server
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            // Creates a BufferedReader to read response lines from the server
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            // Sends the protocol header line (METHOD|COUNT|ROOM)
            out.println(header);

            // Loops through all payload lines to send them to the server
            for (int i = 0; i < payloadLines.size(); i++) {
                // Sends each payload line sequentially
                out.println(payloadLines.get(i));
            }

            // Creates a StringBuilder to collect all response lines from the server
            StringBuilder response = new StringBuilder();
            // Reads the first response line from the server
            String line = in.readLine();
            // Loops until the server closes the stream and no more lines are available
            while (line != null) {
                // Appends a newline if this is not the first line read
                if (response.length() > 0) {
                    // Adds line separator between multiple response lines
                    response.append("\n");
                }
                // Appends the current line to the response buffer
                response.append(line);
                // Reads the next line from the server
                line = in.readLine();
            }

            // Returns the complete response string
            return response.toString();

            // Catches I/O or connection errors when communicating with the server
        } catch (IOException e) {
            // Returns a formatted local error message if the server cannot be reached
            return "CLIENT_ERROR|" + e.getMessage();
        }
    }

    // Sends one or more measurements for a specific room using the PUT method
    public String sendPut(String roomName, Vector < String > paramValueLines) {
        // Builds the PUT header with the number of lines and the target room name
        String header = "PUT|" + paramValueLines.size() + "|" + roomName;
        // Sends the PUT request and returns the server response
        return sendRequest(header, paramValueLines);
    }

    // Requests the latest values of ALL parameters for ALL rooms
    public String getAllRoomsAllParams() {
        // Creates an empty payload vector since 0 parameters are filtered
        Vector < String > emptyPayload = new Vector < > ();
        // Builds the GET header targeting ALL rooms and 0 specific parameters
        String header = "GET|0|ALL";
        // Sends the GET request and returns the server response
        return sendRequest(header, emptyPayload);
    }

    // Requests the latest values of SPECIFIC parameters for ALL rooms
    public String getAllRoomsSpecificParams(Vector < String > parameters) {
        // Builds the GET header targeting ALL rooms and the requested parameter count
        String header = "GET|" + parameters.size() + "|ALL";
        // Sends the GET request with parameter names and returns the response
        return sendRequest(header, parameters);
    }

    // Requests the latest values of ALL parameters for a SINGLE room
    public String getRoomAllParams(String roomName) {
        // Creates an empty payload vector since 0 parameters are filtered
        Vector < String > emptyPayload = new Vector < > ();
        // Builds the GET header targeting the specific room and 0 parameters
        String header = "GET|0|" + roomName;
        // Sends the GET request and returns the server response
        return sendRequest(header, emptyPayload);
    }

    // Requests the latest values of SPECIFIC parameters for a SINGLE room
    public String getRoomSpecificParams(String roomName, Vector < String > parameters) {
        // Builds the GET header targeting the specific room and parameter count
        String header = "GET|" + parameters.size() + "|" + roomName;
        // Sends the GET request with parameter names and returns the response
        return sendRequest(header, parameters);
    }

    // Populates the server with initial sample data upon client startup
    public void loadTestData() {
        // Prints a status message indicating test data upload
        System.out.println("--- Loading initial test data to server ---");

        // Creates a vector for Kitchen measurements
        Vector < String > kitchenData = new Vector < > ();
        // Adds temperature reading for Kitchen
        kitchenData.add("temperature|21.5");
        // Adds humidity reading for Kitchen
        kitchenData.add("humidity|48.0");
        // Sends Kitchen data and prints the server confirmation
        System.out.println("PUT Kitchen: " + sendPut("Kitchen", kitchenData));

        // Creates a vector for Bedroom measurements
        Vector < String > bedroomData = new Vector < > ();
        // Adds temperature reading for Bedroom
        bedroomData.add("temperature|19.2");
        // Adds humidity reading for Bedroom
        bedroomData.add("humidity|52.5");
        // Adds CO2 reading for Bedroom
        bedroomData.add("co2|410.0");
        // Sends Bedroom data and prints the server confirmation
        System.out.println("PUT Bedroom: " + sendPut("Bedroom", bedroomData));

        // Creates a second vector for Kitchen to test overwriting older values in GET
        Vector < String > kitchenUpdate = new Vector < > ();
        // Adds an updated temperature reading for Kitchen
        kitchenUpdate.add("temperature|22.8");
        // Sends updated Kitchen temperature and prints the server confirmation
        System.out.println("PUT Kitchen (update): " + sendPut("Kitchen", kitchenUpdate));

        // Prints a separator line after test data initialization
        System.out.println("-------------------------------------------\n");
    }

    // Starts the interactive command-line interface for the user
    public void startCli() {
        // Creates a Scanner object to read user choices from standard input
        Scanner scanner = new Scanner(System.in);
        // Controls the main CLI loop execution
        boolean running = true;

        // Loops until the user chooses to exit the program
        while (running) {
            // Displays the available operations menu
            System.out.println("=== DATA CLIENT MENU ===");
            // Option 1: Insert new measurements
            System.out.println("1. PUT - Send new measures for a room");
            // Option 2: Get latest measures of all parameters for all rooms
            System.out.println("2. GET - Latest data (ALL parameters) of ALL rooms");
            // Option 3: Get latest measures of specific parameters for all rooms
            System.out.println("3. GET - Latest data (SPECIFIC parameters) of ALL rooms");
            // Option 4: Get latest measures of all parameters for one room
            System.out.println("4. GET - Latest data (ALL parameters) of ONE room");
            // Option 5: Get latest measures of specific parameters for one room
            System.out.println("5. GET - Latest data (SPECIFIC parameters) of ONE room");
            // Option 0: Exit application
            System.out.println("0. Exit");
            // Prompts the user to enter a choice
            System.out.print("Choose an option: ");

            // Reads the user menu selection
            String choice = scanner.nextLine().trim();

            // Evaluates the user choice using a switch statement
            switch (choice) {
                // Case 1: Handle PUT operation
                case "1":
                    // Prompts for the room name
                    System.out.print("Enter room name: ");
                    // Reads the room name from console
                    String putRoom = scanner.nextLine().trim();
                    // Prompts for the number of measures to insert
                    System.out.print("How many measures do you want to send? ");
                    // Tries to parse the count entered by the user
                    try {
                        // Converts the input string into an integer
                        int count = Integer.parseInt(scanner.nextLine().trim());
                        // Creates a Vector to store parameter|value lines
                        Vector < String > measures = new Vector < > ();
                        // Loops to read each parameter name and value
                        for (int i = 0; i < count; i++) {
                            // Prompts for the parameter name
                            System.out.print("Parameter #" + (i + 1) + " name (e.g. temperature): ");
                            // Reads the parameter name
                            String param = scanner.nextLine().trim();
                            // Prompts for the numeric value
                            System.out.print("Parameter #" + (i + 1) + " value (e.g. 23.5): ");
                            // Reads the parameter value
                            String val = scanner.nextLine().trim();
                            // Adds the formatted line to the vector
                            measures.add(param + "|" + val);
                        }
                        // Calls sendPut and prints the server response
                        System.out.println("\nServer Response:\n" + sendPut(putRoom, measures) + "\n");
                        // Catches invalid number input from the user
                    } catch (NumberFormatException e) {
                        // Prints an error message for invalid numeric count
                        System.out.println("\nInvalid number entered.\n");
                    }
                    // Exits case 1
                    break;
                
                // Case 2: GET all parameters for all rooms
                case "2":
                    // Calls the dedicated method and prints the server response
                    System.out.println("\nServer Response:\n" + getAllRoomsAllParams() + "\n");
                    // Exits case 2
                    break;
                
                // Case 3: GET specific parameters for all rooms
                case "3":
                    // Reads the list of parameters from the user using helper method
                    Vector allRoomsParams = readParametersFromCli(scanner);
                    // Calls the dedicated method and prints the server response
                    System.out.println("\nServer Response:\n" + getAllRoomsSpecificParams(allRoomsParams) + "\n");
                    // Exits case 3
                    break;
                
                // Case 4: GET all parameters for a single room
                case "4":
                    // Prompts for the target room name
                    System.out.print("Enter room name: ");
                    // Reads the room name from console
                    String getRoom = scanner.nextLine().trim();
                    // Calls the dedicated method and prints the server response
                    System.out.println("\nServer Response:\n" + getRoomAllParams(getRoom) + "\n");
                    // Exits case 4
                    break;
                
                // Case 5: GET specific parameters for a single room
                case "5":
                    // Prompts for the target room name
                    System.out.print("Enter room name: ");
                    // Reads the room name from console
                    String specificRoom = scanner.nextLine().trim();
                    // Reads the list of parameters from the user using helper method
                    Vector roomParams = readParametersFromCli(scanner);
                    // Calls the dedicated method and prints the server response
                    System.out.println("\nServer Response:\n" + getRoomSpecificParams(specificRoom, roomParams) + "\n");
                    // Exits case 5
                    break;
                
                // Case 0: Exit the client application
                case "0":
                    // Sets running flag to false to terminate the loop
                    running = false;
                    // Prints a goodbye message
                    System.out.println("Exiting client...");
                    // Exits case 0
                    break;
                
                // Default case for unrecognized menu options
                default:
                    // Informs the user that the option is invalid
                    System.out.println("\nInvalid option. Please try again.\n");
                    // Exits default case
                    break;
            }
        }
        // Closes the scanner resource before exiting
        scanner.close();
    }
    // Helper method to ask the user for a comma-separated list of parameters
    private Vector readParametersFromCli(Scanner scanner) {
        // Creates a Vector to store the parsed parameter names
        Vector params = new Vector < > ();
        // Prompts the user to enter parameter names separated by commas
        System.out.print("Enter parameters separated by comma (e.g. temperature, humidity): ");
        // Reads the full line from console
        String input = scanner.nextLine().trim();
        // Checks that the user entered at least one character
        if (!input.isEmpty()) {
            // Splits the input string by comma
            String[] parts = input.split(",");
            // Loops through each split parameter name
            for (int i = 0; i < parts.length; i++) {
                // Trims whitespace and adds the parameter name to the vector
                params.add(parts[i].trim());
            }
        }
        // Returns the populated vector of parameters
        return params;
    }
    // Entry point of the client application
    public static void main(String[] args) {
        // Creates a DataClient instance pointing to localhost on port 4444
        DataClient client = new DataClient("127.0.0.1", 4444);
        // Sends initial test data to the server as soon as the client starts
        client.loadTestData();
        // Launches the interactive command-line menu
        client.startCli();
    }
}