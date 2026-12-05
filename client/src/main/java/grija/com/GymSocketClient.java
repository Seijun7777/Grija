package grija.com;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

// client side: send one command, get one line answer
public class GymSocketClient {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public synchronized void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);
        in.readLine(); // skip hello message from server
    }

    // synchronized so two threads dont mix their answers
    public synchronized String sendCommand(String command) {
        if (socket == null || socket.isClosed()) {
            return "ERROR: not connected to server";
        }
        try {
            out.println(command);
            String answer = in.readLine();
            if (answer == null) return "ERROR: server closed connection";
            return answer;
        } catch (IOException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    public synchronized void close() {
        try {
            if (socket != null && !socket.isClosed()) {
                out.println("EXIT");
                socket.close();
            }
        } catch (IOException e) {
            // closing anyway, nothing to do
        }
    }
}