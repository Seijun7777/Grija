package grija.com.network;

import grija.com.service.GymService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {

    private static final int PORT = 8080;
    private final GymService service = GymService.getInstance();

    public void start() {
        System.out.println("server started on port " + PORT);
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("new client connected");
                // every client works in his own thread
                new Thread(() -> handleClient(client)).start();
            }
        } catch (IOException e) {
            System.out.println("server error: " + e.getMessage());
        }
    }

    private void handleClient(Socket socket) {
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {

            out.println("Connected to GymQueue server. Type HELP");

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                String answer = processCommand(line);
                // client reads only one line, so we change \n to " | "
                out.println(answer.replace("\n", " | "));
                if (line.equalsIgnoreCase("EXIT")) {
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("client error: " + e.getMessage());
        }
        System.out.println("client disconnected");
    }

    private String processCommand(String line) {
        if (line.isEmpty()) {
            return "ERROR: empty command";
        }
        String[] p = line.split("\\s+");
        String cmd = p[0].toUpperCase();

        try {
            switch (cmd) {
                case "HELP":
                    return "Commands: REGISTER <name> <email> <pass> | USERS | LIST | DETAILS <workoutId> | "
                            + "ENROLL <userId> <workoutId> | CANCEL <userId> <workoutId> | UNDO | EXIT";
                case "REGISTER":
                    if (p.length < 4) return "ERROR: REGISTER <name> <email> <pass>";
                    return service.registerUser(p[1], p[2], p[3]);
                case "USERS":
                    return service.listUsers();
                case "LIST":
                    return service.listWorkouts();
                case "DETAILS":
                    if (p.length < 2) return "ERROR: DETAILS <workoutId>";
                    return service.getWorkoutDetails(Long.parseLong(p[1]));
                case "ENROLL":
                    if (p.length < 3) return "ERROR: ENROLL <userId> <workoutId>";
                    return service.enroll(Long.parseLong(p[1]), Long.parseLong(p[2]));
                case "CANCEL":
                    if (p.length < 3) return "ERROR: CANCEL <userId> <workoutId>";
                    return service.cancel(Long.parseLong(p[1]), Long.parseLong(p[2]));
                case "UNDO":
                    return service.undoLastAction();
                case "EXIT":
                    return "BYE";
                default:
                    return "ERROR: unknown command, type HELP";
            }
        } catch (NumberFormatException e) {
            return "ERROR: id must be a number";
        }
    }

    public static void main(String[] args) {
        new Server().start();
    }
}