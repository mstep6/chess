package webSocket;

import io.javalin.websocket.*;
import org.jetbrains.annotations.NotNull;

public class webSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler{

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        System.out.println("Websocket Closed");

    }

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        System.out.println("Websocket Connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext ctx) throws Exception {
        System.out.println(ctx.message());
    }
}
