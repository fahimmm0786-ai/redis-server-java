import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
    public static void main(String[] args) {
        System.out.println("Logs from your program will appear here!");

        ServerSocket serverSocket = null;
        Socket clientSocket = null;
        int port = 6379;

        try {
            // Bind the server to Redis's default port
            serverSocket = new ServerSocket(port);

            // Setting SO_REUSEADDR prevents 'Address already in use' errors
            // during Codecrafters' automated testing restarts
            serverSocket.setReuseAddress(true);
            System.out.println("Server is listening on port " + port);

            // Accept the first incoming connection
            clientSocket = serverSocket.accept();
            System.out.println("Client connected!");

        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        } finally {
            try {
                if (clientSocket != null) {
                    clientSocket.close();
                }
                if (serverSocket != null) {
                    serverSocket.close();
                }
            } catch (IOException e) {
                System.out.println("IOException: " + e.getMessage());
            }
        }
    }
}