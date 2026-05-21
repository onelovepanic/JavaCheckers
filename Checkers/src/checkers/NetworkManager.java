package checkers;

import java.io.*;
import java.net.*;
import java.util.function.Consumer;

public class NetworkManager {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean running = true;

    private Consumer<String> onMoveReceived;
    private Consumer<String> onGameEnd;
    private Runnable onDrawRequest, onDrawAccept, onDrawReject;
    private Runnable onRestartRequest, onRestartAccept;

    public NetworkManager(boolean isServer, String serverAddress, int port,
                          Consumer<String> onMoveReceived, Consumer<String> onGameEnd,
                          Runnable onDrawRequest, Runnable onDrawAccept, Runnable onDrawReject,
                          Runnable onRestartRequest, Runnable onRestartAccept) throws IOException {
        this.onMoveReceived = onMoveReceived;
        this.onGameEnd = onGameEnd;
        this.onDrawRequest = onDrawRequest;
        this.onDrawAccept = onDrawAccept;
        this.onDrawReject = onDrawReject;
        this.onRestartRequest = onRestartRequest;
        this.onRestartAccept = onRestartAccept;

        if (isServer) {
            ServerSocket serverSocket = new ServerSocket(port);
            socket = serverSocket.accept();
            serverSocket.close();
        } else {
            socket = new Socket(serverAddress, port);
        }
        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        startListening();
    }

    private void startListening() {
        new Thread(() -> {
            try {
                String line;
                while (running && (line = in.readLine()) != null) {
                    if (line.startsWith("MOVE:")) {
                        if (onMoveReceived != null) onMoveReceived.accept(line.substring(5));
                    } else if (line.startsWith("WIN:")) {
                        if (onGameEnd != null) onGameEnd.accept(line.substring(4));
                        break;
                    } else if (line.equals("DRAW:request")) {
                        if (onDrawRequest != null) onDrawRequest.run();
                    } else if (line.equals("DRAW:accept")) {
                        if (onDrawAccept != null) onDrawAccept.run();
                    } else if (line.equals("DRAW:reject")) {
                        if (onDrawReject != null) onDrawReject.run();
                    } else if (line.equals("RESTART:request")) {
                        // без запроса – сразу принимаем
                        if (onRestartAccept != null) onRestartAccept.run();
                    } else if (line.equals("RESTART:accept")) {
                        if (onRestartAccept != null) onRestartAccept.run();
                    }
                }
            } catch (IOException e) {
                if (running && onGameEnd != null) onGameEnd.accept("Потеря соединения");
            } finally {
                close();
            }
        }).start();
    }

    public void sendMove(int fromRow, int fromCol, int toRow, int toCol) {
        out.println("MOVE:" + fromRow + "," + fromCol + "," + toRow + "," + toCol);
    }

    public void sendWin(String winner) {
        out.println("WIN:" + winner);
    }

    public void sendDrawRequest() {
        out.println("DRAW:request");
    }

    public void sendDrawResponse(boolean accept) {
        out.println("DRAW:" + (accept ? "accept" : "reject"));
    }

    public void sendRestartRequest() {
        out.println("RESTART:request");
    }

    public void close() {
        running = false;
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
    }
}