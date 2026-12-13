// Imports input and output stream classes
import java.io.*;
// Imports networking classes for sockets
import java.net.*;
// Imports utility collections including Vector, LinkedHashMap, Set, and HashSet
import java.util.*;

// Defines the main server class to handle room temperature and humidity data
public class DataServer {

    // Defines the configurable maximum number of measures stored in memory
    private static final int MAX_MEASURES = 1000;

    // Stores all received measures in a thread-safe Vector
    public Vector<Measure> measures = new Vector<>();

    // Entry point of the server application
    public static void main(String[] args) {
        // Creates an instance of DataServer to avoid static context issues
        DataServer dataServer = new DataServer();
        // Starts the server on port 4444
        dataServer.start(4444);
    }

    // Starts listening for incoming client connections on the specified port
    public void start(int port) {
        // Opens a ServerSocket wrapped in a try-with-resources block (automatically handles closes)
        try (ServerSocket server = new ServerSocket(port)) {
            
            // Prints a status message indicating the server is listening
            System.out.println("DataServer listening on port " + port);

            // Loops infinitely to accept incoming client connections
            while (true) {
                // Tries to accept and initialize a client connection
                try {
                    // Waits and accepts a new client connection
                    Socket client = server.accept();
                    // Sets a read timeout of 1000 milliseconds on the client socket
                    client.setSoTimeout(1000);
                    // Creates a BufferedReader to read text lines from the client
                    BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
                    // Creates a PrintWriter with auto-flush enabled to send responses
                    PrintWriter out = new PrintWriter(client.getOutputStream(), true);
                    // Starts a new thread to handle the client request concurrently
                    new Thread(() -> handleRequest(client, in, out)).start();
                // Catches I/O errors occurring during client connection setup
                } catch (IOException e) {
                    // Logs the I/O exception message to the console
                    System.out.println("[SERVER][IOEXCEPTION] " + e.getMessage());
                }
            }
        // Catches general server startup or runtime exceptions
        } catch (Exception e) {
            // Logs the general exception message to the console
            System.out.println("[SERVER][EXCEPTION] " + e.getMessage());
        }
    }

    // Processes an individual client request in a dedicated thread
    public void handleRequest(Socket client, BufferedReader in, PrintWriter out) {
        // Outer try block to catch RequestException and send formatted error responses
        try {
            // Inner try block to catch low-level socket and I/O exceptions
            try {
                // Reads the first header line from the client input stream
                String line = in.readLine();
                // Checks if the client disconnected immediately without sending data
                if (line == null) {
                    // Throws a malformed request exception if header is missing
                    throw new RequestException("002", "Malformed request");
                }

                // Splits the header line into 3 parts using the pipe delimiter
                String[] fields = line.split("\\|", 3);
                // Validates that the header contains exactly 3 fields
                if (fields.length != 3) {
                    // Throws a malformed request exception if fields count is wrong
                    throw new RequestException("002", "Malformed request");
                }

                // Extracts the request method (PUT or GET) from the first field
                String method = fields[0];
                // Extracts the room name (or ALL) from the third field
                String roomName = fields[2];
                // Declares the variable to hold the number of payload lines to read
                int linesToRead = 0;
                // Declares the array to store the payload lines
                String[] requestLines;

                // Tries to parse the number of expected lines from the second field
                try {
                    // Converts the string count into an integer
                    linesToRead = Integer.parseInt(fields[1]);
                    // Validates that the line count is not negative
                    if (linesToRead < 0) {
                        // Throws an exception for negative line counts
                        throw new RequestException("003", "Invalid lines number");
                    }
                    // Initializes the array to hold the exact number of payload lines
                    requestLines = new String[linesToRead];
                // Catches parsing errors if the second field is not a valid integer
                } catch (NumberFormatException e) {
                    // Throws a custom exception indicating an invalid line count
                    throw new RequestException("003", "Invalid lines number");
                }

                // Loops until all expected payload lines are read from the client
                for (int i = 0; i < linesToRead; i++) {
                    // Reads the next line from the input stream
                    String payloadLine = in.readLine();
                    // Checks if the stream ended prematurely before reading all lines
                    if (payloadLine == null) {
                        // Throws a malformed request exception for incomplete payload
                        throw new RequestException("002", "Incomplete request payload");
                    }
                    // Stores the valid line into the requestLines array
                    requestLines[i] = payloadLine;
                }

                // Initializes the response string variable
                String response = "";

                // Checks if the requested method is PUT
                if ("PUT".equals(method)) {
                    // Delegates processing to the handlePut method
                    response = handlePut(roomName, requestLines);
                // Checks if the requested method is GET
                } else if ("GET".equals(method)) {
                    // Delegates processing to the handleGet method
                    response = handleGet(roomName, requestLines);
                // Handles any unsupported request method
                } else {
                    // Throws an exception for unsupported methods
                    throw new RequestException("004", "Unsupported request method");
                }

                // Sends the generated response back to the client
                out.println(response);

            // Catches socket read timeouts when the client takes too long to send data
            } catch (SocketTimeoutException e) {
                // Converts the timeout into a custom RequestException
                throw new RequestException("001", "Timeout reached");
            // Catches general I/O errors during communication
            } catch (IOException e) {
                // Converts the I/O error into a custom RequestException
                throw new RequestException("005", "Communication error");
            }
        // Catches any RequestException thrown during request parsing or execution
        } catch (RequestException e) {
            // Sends the standardized KO error response to the client
            out.println("KO|" + e.getCode() + "|" + e.getMessage());
        // Ensures resources are always cleaned up at the end of the request
        } finally {
            // Tries to close the client socket safely
            try {
                // Closes the client socket connection
                client.close();
            // Ignores any exception thrown while closing the socket
            } catch (Exception ignored) {
                // Does nothing on close failure
            }
        }
    }

    // Handles PUT requests by parsing and storing new room measurements
    private String handlePut(String roomName, String[] requestLines) throws RequestException {
        // Validates that a specific room name is provided and not the wildcard ALL
        if (roomName.trim().isEmpty() || "ALL".equalsIgnoreCase(roomName) || "*".equals(roomName)) {
            // Throws an exception if the target room name is invalid for PUT
            throw new RequestException("008", "Invalid room name for PUT");
        }

        // Iterates through each payload line containing parameter and value
        for (String line : requestLines) {
            // Splits the line into parameter name and value using the pipe delimiter
            String[] parts = line.split("\\|", 2);
            // Validates that the line contains both parameter and value
            if (parts.length != 2) {
                // Throws an exception if the data format is invalid
                throw new RequestException("006", "Malformed data line");
            }
            // Extracts and trims the parameter name
            String parameter = parts[0].trim();
            // Tries to parse the measurement value as a double
            try {
                // Converts the string value into a double
                double value = Double.parseDouble(parts[1].trim());
                // Creates a new Measure object and adds it respecting the max size limit
                addMeasure(new Measure(roomName.trim(), parameter, value));
                // Catches errors if the value cannot be parsed as a number
            } catch (NumberFormatException e) {
                // Throws an exception indicating an invalid numeric value
                throw new RequestException("007", "Invalid measure value");
            }
        }
        // Returns a positive confirmation response with the count of saved items
        return "OK|" + requestLines.length;
    }
    
        // Adds a new measure enforcing the maximum size limit by removing and shifting the oldest
    private void addMeasure(Measure measure) {
        // Loops while the vector has reached or exceeded the maximum capacity
        while (measures.size() >= MAX_MEASURES) {
            // Removes the oldest element at index 0, shifting all subsequent elements left
            measures.remove(0);
        }
        // Appends the new measure at the end of the vector
        measures.add(measure);
    }

    // Handles GET requests returning the latest measures using only Vector and loops
    private String handleGet(String roomName, String[] requestLines) {
        // Determines whether the client requested all rooms using ALL or *
        boolean allRooms = "ALL".equalsIgnoreCase(roomName.trim()) || "*".equals(roomName.trim());
        // Determines whether the client requested all parameters (0 lines in payload)
        boolean allParameters = (requestLines.length == 0);

        // Creates a Vector to store already processed Room|Parameter combinations
        Vector<String> seenKeys = new Vector<>();
        // Creates a Vector to store the resulting latest Measure objects
        Vector<Measure> latestMeasures = new Vector<>();

        // Loops backwards from the newest measure (end of Vector) to the oldest (index 0)
        for (int i = measures.size() - 1; i >= 0; i--) {
            // Retrieves the Measure object at the current index
            Measure m = measures.get(i);
            // Checks if the measure matches the room filter
            boolean roomMatches = allRooms || m.getRoom().equalsIgnoreCase(roomName.trim());

            // Initializes a flag to check if the parameter matches the requested list
            boolean paramMatches = allParameters;
            // Loops through requested parameters if the client specified a filter list
            for (int j = 0; j < requestLines.length; j++) {
                // Checks if the current measure parameter matches one of the requested ones
                if (m.getParameter().equalsIgnoreCase(requestLines[j].trim())) {
                    // Marks the parameter as matched
                    paramMatches = true;
                    // Exits the inner loop early once a match is found
                    break;
                }
            }

            // Proceeds only if both room and parameter match the client criteria
            if (roomMatches && paramMatches) {
                // Builds a unique lowercase key combining room and parameter names
                String key = m.getRoom().toLowerCase() + "|" + m.getParameter().toLowerCase();
                // Checks if we have not already collected a newer measure for this room and parameter
                if (!seenKeys.contains(key)) {
                    // Marks this room and parameter combination as already found
                    seenKeys.add(key);
                    // Adds this latest measure to the results vector
                    latestMeasures.add(m);
                }
            }
        }

        // Creates a StringBuilder to assemble the multi-line report response
        StringBuilder report = new StringBuilder();
        // Loops through the collected latest Measure objects
        for (int i = 0; i < latestMeasures.size(); i++) {
            // Retrieves the current Measure object from the results
            Measure m = latestMeasures.get(i);
            // Appends each measure formatted as ROOM|PARAMETER|VALUE|TIMESTAMP
            report.append("\n").append(m.getRoom()).append("|").append(m.getParameter()).append("|").append(m.getValue()).append("|").append(m.getTimestamp());
        }

        // Returns the OK header with the total count followed by the formatted report lines
        return "OK|" + latestMeasures.size() + report.toString();
    }

}