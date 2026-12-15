package net.m1dLL3.client;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

public class AutoConnectRetryWidget extends GuiRenderCompat.TextWidget {
    private Component displayedMessage;
    private final Runnable retryReady;

    public AutoConnectRetryWidget(Component message, Font font) {
        this(message, font, () -> {
        });
    }

    public AutoConnectRetryWidget(Component message, Font font, Runnable retryReady) {
        super(message, font);
        this.retryReady = retryReady;
        displayedMessage = message;
    }

    @Override
    protected void beforeExtractRenderState() {
        updateMessage();
    }

    public void refresh() {
        updateMessage();
    }

    private void updateMessage() {
        retryReady.run();
        Component message = AutoConnectState.disconnectedRetryMessage();
        if (!message.equals(displayedMessage)) {
            displayedMessage = message;
            setMessage(message);
        }
    }
}
