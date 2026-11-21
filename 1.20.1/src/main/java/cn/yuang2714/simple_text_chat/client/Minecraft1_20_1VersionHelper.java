package cn.yuang2714.simple_text_chat.client;

import java.util.function.Function;

import cn.yuang2714.simple_text_chat.client.mcver.IMinecraftVersionHelper;
import cn.yuang2714.simple_text_chat.client.minecrafts.KeyMappings;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.Util;

public class Minecraft1_20_1VersionHelper implements IMinecraftVersionHelper {
    @Override
    public void setScreen(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    @Override
    public KeyMapping getFeatureToggleKey() {
        return KeyMappings.featureToggleKey();
    }

    @Override
    public KeyMapping getSpeechDoneKey() {
        return KeyMappings.speechDoneKey();
    }

    @Override
    public KeyMapping getSpeechCancelKey() {
        return KeyMappings.speechCancelKey();
    }

    @Override
    public void openUri(String uri) {
        Util.getPlatform().openUri(uri);
    }

    @Override
    public HoverEvent getShowTextEvent(Component text) {
        return new HoverEvent(HoverEvent.Action.SHOW_TEXT, text);
    }

    @Override
    public <T> CycleButton.Builder<T> cycleButtonBuilder(Function<T, Component> onValueChange, T initialValue) {
        return CycleButton.builder(onValueChange).withInitialValue(initialValue);
    }

    @Override
    public void registerHud() {
        // The HUD overlay is registered by SimpleTextChat#onRegisterHUD on the mod event bus.
    }

    @Override
    public MultiLineEditBox createMultiLineEditBox(Font font, int x, int y, int width, int height) {
        return new MultiLineEditBox(
                font,
                x,
                y,
                width,
                height,
                Component.empty(),
                Component.empty()
        );
    }

    @Override
    public LinearLayout createVerticalLayout(int width, int height) {
        return new LinearLayout(width, height, LinearLayout.Orientation.VERTICAL);
    }

    @Override
    public LinearLayout createHorizontalLayout(int width, int height) {
        return new LinearLayout(width, height, LinearLayout.Orientation.HORIZONTAL);
    }

    @Override
    public LayoutSettings defaultLayoutSettings(LinearLayout layout) {
        return layout.defaultChildLayoutSetting();
    }

    @Override
    public LayoutSettings newLayoutSettings(LinearLayout layout) {
        return layout.newChildLayoutSettings();
    }
}
