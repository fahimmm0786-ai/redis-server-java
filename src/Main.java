import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class Main {
    private static class ValueEntry {
        final String value;
        final Long expiryTimeMs;

        ValueEntry(String value, Long expiryTimeMs) {
            this.value = value;
            this.expiryTimeMs = expiryTimeMs;
        }

        boolean isExpired() {
            return expiryTimeMs != null && System.currentTimeMillis() > expiryTimeMs;
        }
    }

    private static final ConcurrentHashMap<String, ValueEntry> store = new ConcurrentHashMap<>();
    private static String dir = "/tmp";
    private static String dbfilename = "dump.rdb";

    public static void main(String[] args) {
        for (int i = 0; i < args.length; i++) {
            if (args[i].equalsIgnoreCase("--dir") && i + 1 < args.length) {
                dir = args[++i];
            } else if (args[i].equalsIgnoreCase("--dbfilename") && i + 1 < args.length) {
                dbfilename = args[++i];
            }
        }

        int port = 6379;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            serverSocket.setReuseAddress(true);
            System.out.println("Redis server running on port " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(() -> handleClient(clientSocket)).start();
            }
        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    private static void handleClient(Socket socket) {
        try (
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                OutputStream out = socket.getOutputStream()
        ) {
            while (true) {
                String line = reader.readLine();
                if (line == null) break;

                List<String> commandTokens = new ArrayList<>();

                if (line.startsWith("*")) {
                    int elements = Integer.parseInt(line.substring(1));
                    for (int i = 0; i < elements; i++) {
                        reader.readLine();
                        commandTokens.add(reader.readLine());
                    }
                } else {
                    commandTokens.addAll(Arrays.asList(line.trim().split("\\s+")));
                }

                if (commandTokens.isEmpty()) continue;

                String command = commandTokens.get(0).toUpperCase();

                if (command.equals("PING")) {
                    out.write("+PONG\r\n".getBytes());
                    out.flush();
                } else if (command.equals("ECHO") && commandTokens.size() > 1) {
                    String argument = commandTokens.get(1);
                    String response = "$" + argument.length() + "\r\n" + argument + "\r\n";
                    out.write(response.getBytes());
                    out.flush();
                } else if (command.equals("SET") && commandTokens.size() >= 3) {
                    String key = commandTokens.get(1);
                    String value = commandTokens.get(2);
                    Long expiryTime = null;

                    for (int i = 3; i < commandTokens.size(); i++) {
                        if (commandTokens.get(i).equalsIgnoreCase("PX") && i + 1 < commandTokens.size()) {
                            long px = Long.parseLong(commandTokens.get(i + 1));
                            expiryTime = System.currentTimeMillis() + px;
                            break;
                        }
                    }

                    store.put(key, new ValueEntry(value, expiryTime));
                    out.write("+OK\r\n".getBytes());
                    out.flush();
                } else if (command.equals("GET") && commandTokens.size() >= 2) {
                    String key = commandTokens.get(1);
                    ValueEntry entry = store.get(key);

                    if (entry == null || entry.isExpired()) {
                        if (entry != null && entry.isExpired()) {
                            store.remove(key);
                        }
                        out.write("$-1\r\n".getBytes());
                    } else {
                        String response = "$" + entry.value.length() + "\r\n" + entry.value + "\r\n";
                        out.write(response.getBytes());
                    }
                    out.flush();
                } else if (command.equals("CONFIG") && commandTokens.size() >= 3 && commandTokens.get(1).equalsIgnoreCase("GET")) {
                    String param = commandTokens.get(2).toLowerCase();
                    String val = param.equals("dir") ? dir : (param.equals("dbfilename") ? dbfilename : "");

                    String resp = "*2\r\n" +
                            "$" + param.length() + "\r\n" + param + "\r\n" +
                            "$" + val.length() + "\r\n" + val + "\r\n";
                    out.write(resp.getBytes());
                    out.flush();
                } else if (command.equals("KEYS")) {
                    // Filter unexpired keys
                    List<String> validKeys = new ArrayList<>();
                    for (String k : store.keySet()) {
                        ValueEntry entry = store.get(k);
                        if (entry != null && !entry.isExpired()) {
                            validKeys.add(k);
                        }
                    }

                    // Build RESP Array of Bulk Strings
                    StringBuilder resp = new StringBuilder("*" + validKeys.size() + "\r\n");
                    for (String k : validKeys) {
                        resp.append("$").append(k.length()).append("\r\n").append(k).append("\r\n");
                    }
                    out.write(resp.toString().getBytes());
                    out.flush();
                }
            }
        } catch (IOException e) {
            System.out.println("Client disconnected.");
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }
}