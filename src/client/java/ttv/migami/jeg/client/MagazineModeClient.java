package ttv.migami.jeg.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import ttv.migami.jeg.Config;
import ttv.migami.jeg.network.MagazineModeAckPayload;
import ttv.migami.jeg.network.MagazineModePayload;

/**
 * Shows the server ammunition rules once per rules revision.
 * <p>
 * Other mods can open their own screen over the pop-up, return to an old copy of it, or reopen their screen whenever it
 * is replaced. The pop-up therefore always closes when it is confirmed, and once another screen has replaced it, it waits
 * until no screen is open instead of taking the screen back every tick. With the client option
 * {@code ammunitionRulesPopup} turned off, the rules are acknowledged and shown in chat instead.
 */
public final class MagazineModeClient {
    private static MagazineModePayload pending;
    private static Object connection;
    /** Another screen replaced the pop-up before it was confirmed. */
    private static boolean displaced;

    private MagazineModeClient() {}

    public static void handle(MagazineModePayload payload) {
        pending = payload;
        connection = Minecraft.getInstance().getConnection();
        displaced = false;
    }

    public static void tick() {
        MagazineModePayload payload = pending;
        if (payload == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (connection != minecraft.getConnection()) {
            pending = null;
            connection = null;
            displaced = false;
            return;
        }
        if (minecraft.player == null || minecraft.level == null) return;
        Screen current = minecraft.screen;
        if (!Config.ammunitionRulesPopup()) {
            acknowledge(payload);
            minecraft.player.displayClientMessage(chatSummary(payload), false);
            if (current instanceof RulesScreen popup) popup.close();
            return;
        }
        if (current instanceof RulesScreen popup) {
            if (popup.payload != payload) popup.replace(payload);
            return;
        }
        if (current != null && (displaced || isBusy(current))) return;
        displaced = false;
        minecraft.setScreen(new RulesScreen(payload, current));
    }

    /** Screens the pop-up must not cover: level loading, death and other forced screens, and open containers. */
    private static boolean isBusy(Screen screen) {
        return screen instanceof ReceivingLevelScreen || screen instanceof LevelLoadingScreen || screen instanceof AbstractContainerScreen<?> || !screen.shouldCloseOnEsc();
    }

    private static void acknowledge(MagazineModePayload payload) {
        if (pending != payload) return;
        boolean sameConnection = connection == Minecraft.getInstance().getConnection();
        pending = null;
        connection = null;
        displaced = false;
        if (sameConnection) {
            ttv.migami.jeg.network.ClientNetworkHandler.sendMagazineModeAck(new MagazineModeAckPayload(payload.revision()));
        }
    }

    private static String modeKey(MagazineModePayload payload) {
        return payload.magazineFeed() ? "gui.jeg.magazine_mode.magazine" : "gui.jeg.magazine_mode.direct";
    }

    private static Component body(MagazineModePayload payload) {
        return Component.translatable(payload.changed() ? "gui.jeg.magazine_mode.changed" : "gui.jeg.magazine_mode.first")
                .append("\n\n").append(Component.translatable(modeKey(payload)))
                .append("\n\n").append(Component.translatable("gui.jeg.magazine_mode.special"));
    }

    private static Component chatSummary(MagazineModePayload payload) {
        return Component.translatable("gui.jeg.magazine_mode.title").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(": "))
                .append(Component.translatable(modeKey(payload)).withStyle(ChatFormatting.GRAY));
    }

    private static final class RulesScreen extends AlertScreen {
        private final MagazineModePayload payload;
        private final Screen parent;
        private boolean closing;

        private RulesScreen(MagazineModePayload payload, Screen parent) {
            this(payload, parent, new Confirm());
        }

        private RulesScreen(MagazineModePayload payload, Screen parent, Confirm confirm) {
            super(confirm, Component.translatable("gui.jeg.magazine_mode.title"), body(payload),
                    Component.translatable("gui.jeg.magazine_mode.confirm"), true);
            this.payload = payload;
            this.parent = parent;
            confirm.screen = this;
        }

        /** "Got it" and Escape: acknowledge if these are still the current rules, and always close. */
        private void confirm() {
            acknowledge(payload);
            close();
        }

        private void close() {
            closing = true;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen == this) minecraft.setScreen(parent);
        }

        private void replace(MagazineModePayload newer) {
            closing = true;
            Minecraft.getInstance().setScreen(new RulesScreen(newer, parent));
        }

        @Override
        public void onClose() {
            confirm();
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void removed() {
            if (!closing && pending == payload) displaced = true;
            super.removed();
        }
    }

    private static final class Confirm implements Runnable {
        private RulesScreen screen;

        @Override
        public void run() {
            screen.confirm();
        }
    }
}
