package cn.yuang2714.simple_text_chat.client.minecrafts;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.layouts.LayoutElement;

import java.util.function.Consumer;

/**
 * 1.20.1 does not have {@code net.minecraft.client.gui.layouts.SpacerElement}.
 * This is a minimal layout-only spacer with the same purpose.
 */
public class SpacerElement implements LayoutElement {
    private final int width;
    private final int height;
    private int x;
    private int y;
    
    public SpacerElement(int width, int height) {
        this.width = width;
        this.height = height;
    }
    
    @Override
    public void setX(int x) {
        this.x = x;
    }
    
    @Override
    public void setY(int y) {
        this.y = y;
    }
    
    @Override
    public int getX() {
        return x;
    }
    
    @Override
    public int getY() {
        return y;
    }
    
    @Override
    public int getWidth() {
        return width;
    }
    
    @Override
    public int getHeight() {
        return height;
    }
    
    @Override
    public void visitWidgets(Consumer<AbstractWidget> consumer) {
    }
}
