package cn.yuang2714.simple_text_chat.client;

import cn.yuang2714.simple_text_chat.NoUnusedWarning;

/**
 * Loader independent client bootstrap state.
 *
 * <p>Loader specific entrypoints (Forge events, Fabric callbacks) set the version helper and
 * call {@link #onInitializeClient()} before driving {@link #isDisabled}.</p>
 */
public class SimpleTextChatCommon {
    public static boolean isDisabled = false;

    @NoUnusedWarning
    public static void onInitializeClient() {
        System.setProperty("jna.encoding", "UTF-8");
    }
}
