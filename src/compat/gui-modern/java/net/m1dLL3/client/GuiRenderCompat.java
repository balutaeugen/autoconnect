package net.m1dLL3.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;

/** Bridges the widget rendering API introduced in Minecraft 26.4. */
final class GuiRenderCompat {
    private GuiRenderCompat() {}

    static void renderChild(AbstractWidget child, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        child.extractRenderState(graphics);
    }

    abstract static class Widget extends AbstractWidget {
        Widget(int x, int y, int width, int height, Component message) {
            super(x, y, width, height, message);
        }

        @Override
        protected final void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            extractCompatibleRenderState(graphics, 0, 0, 0.0F);
        }

        protected abstract void extractCompatibleRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick);
    }

    abstract static class TextWidget extends StringWidget {
        TextWidget(Component message, Font font) {
            super(message, font);
        }

        @Override
        public final void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            beforeExtractRenderState();
            super.extractWidgetRenderState(graphics);
        }

        protected abstract void beforeExtractRenderState();
    }
}
