package net.m1dLL3.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;

/** Bridges the widget rendering API used by Minecraft 26.2 and 26.3. */
final class GuiRenderCompat {
    private GuiRenderCompat() {}

    static void renderChild(AbstractWidget child, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        child.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    abstract static class Widget extends AbstractWidget {
        Widget(int x, int y, int width, int height, Component message) {
            super(x, y, width, height, message);
        }

        @Override
        protected final void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            extractCompatibleRenderState(graphics, mouseX, mouseY, partialTick);
        }

        protected abstract void extractCompatibleRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick);
    }

    abstract static class TextWidget extends StringWidget {
        TextWidget(Component message, Font font) {
            super(message, font);
        }

        @Override
        public final void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            beforeExtractRenderState();
            super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
        }

        protected abstract void beforeExtractRenderState();
    }
}
