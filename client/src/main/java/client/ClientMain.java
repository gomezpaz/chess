package client;

public class ClientMain {
    public static void main(String[] args) {
        ChessClient client = new ChessClient(8080);
        try {
            client.run();
        } finally {
            client.close();
        }
    }
}