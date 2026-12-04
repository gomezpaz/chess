package client;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.*;
import java.io.IOException;
import java.net.URI;

public class WebSocketCommunicator extends Endpoint {
    private final Gson serializer = new Gson();
    private final NotificationHandler notificationHandler;
    private final Session session;

    public WebSocketCommunicator(int port, NotificationHandler notificationHandler) {
        this.notificationHandler = notificationHandler;
        try {
            URI address = URI.create("ws://localhost:" + port + "/ws");
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            session = container.connectToServer(this, address);
        } catch (DeploymentException | IOException e) {
            throw new ResponseException("Unable to connect to the game server");
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig config) {
        session.addMessageHandler(new MessageHandler.Whole<String>() {
            @Override
            public void onMessage(String message) {
                receive(message);
            }
        });
    }

    private void receive(String json) {
        try {
            ServerMessage message = serializer.fromJson(json, ServerMessage.class);
            if (message.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME) {
                notificationHandler.notify(serializer.fromJson(json, LoadGameMessage.class));
            } else if (message.getServerMessageType() == ServerMessage.ServerMessageType.ERROR) {
                notificationHandler.notify(serializer.fromJson(json, ErrorMessage.class));
            } else if (message.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION) {
                notificationHandler.notify(serializer.fromJson(json, NotificationMessage.class));
            }
        } catch (RuntimeException e) {
            notificationHandler.notify(new ErrorMessage("Error: Unable to read server message"));
        }
    }

    public void send(UserGameCommand command) {
        if (!session.isOpen()) {
            throw new ResponseException("Connection closed. Leave and re-enter the game");
        }
        try {
            session.getBasicRemote().sendText(serializer.toJson(command));
        } catch (IOException | IllegalStateException e) {
            throw new ResponseException("Unable to send game command");
        }
    }

    @Override
    public void onError(Session session, Throwable error) {
        notificationHandler.notify(new ErrorMessage("Error: Gameplay connection lost"));
    }

    @Override
    public void onClose(Session session, CloseReason reason) {
        notificationHandler.notify(new ErrorMessage("Error: Connection closed. Leave and re-enter"));
    }

    public void close() {
        try {
            if (session.isOpen()) { session.close(); }
        } catch (IOException e) {
            notificationHandler.notify(new ErrorMessage("Error: Unable to close game connection"));
        }
    }
}