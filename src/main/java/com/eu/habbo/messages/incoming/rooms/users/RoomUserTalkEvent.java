package com.eu.habbo.messages.incoming.rooms.users;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.modtool.ScripterManager;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomChatMessage;
import com.eu.habbo.habbohotel.rooms.RoomChatType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.habbohotel.wired.WiredTriggerType;
import com.eu.habbo.habbohotel.wired.WiredCinematicStateManager;
import com.eu.habbo.habbohotel.wired.WiredUiStateManager;
import com.eu.habbo.messages.incoming.MessageHandler;
import com.eu.habbo.plugin.events.users.UserTalkEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;

public class RoomUserTalkEvent extends MessageHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(RoomUserTalkEvent.class);
    private static final ConcurrentHashMap<Integer, Long> WIRED_UI_COOLDOWN = new ConcurrentHashMap<>();


    @Override
    public void handle() throws Exception {
        Room room = this.client.getHabbo().getHabboInfo().getCurrentRoom();
        if (room == null)
            return;

        RoomChatMessage message = new RoomChatMessage(this);

        if (message.getMessage() != null && message.getMessage().startsWith("__wui:")) {
            int uid = this.client.getHabbo().getHabboInfo().getId();
            long now = System.currentTimeMillis();
            Long last = WIRED_UI_COOLDOWN.get(uid);
            if (last != null && (now - last) < 100L) {
                return;
            }
            WIRED_UI_COOLDOWN.put(uid, now);

            String rawInput = message.getMessage().substring(6).trim();
            String sanitized = rawInput.replaceAll("[^a-zA-Z0-9_>:\\- ]", "");
            if (sanitized.length() > 80) sanitized = sanitized.substring(0, 80);
            if (!sanitized.isEmpty()) {
                if (sanitized.startsWith("ctx:")) {
                    String btnId = sanitized.substring(4).trim();
                    if (!btnId.isEmpty()) {
                        WiredHandler.handle(WiredTriggerType.CLICK_CONTEXT_MENU, this.client.getHabbo().getRoomUnit(), room, new Object[]{ btnId });
                        WiredHandler.handle(WiredTriggerType.UI_INPUT, this.client.getHabbo().getRoomUnit(), room, new Object[]{ btnId, 0 });
                    }
                } else if (sanitized.startsWith("closed:")) {
                    int uiItemId = 0;
                    try { uiItemId = Integer.parseInt(sanitized.substring(7).trim()); } catch (Exception ignored) {}
                    if (uiItemId > 0) {
                        WiredUiStateManager.markClosed(room.getId(), uid, uiItemId);
                    }
                    WiredHandler.handle(WiredTriggerType.UI_CLOSED, this.client.getHabbo().getRoomUnit(), room, new Object[]{ uiItemId });
                    WiredHandler.handle(WiredTriggerType.UI_INPUT, this.client.getHabbo().getRoomUnit(), room, new Object[]{ "ui > closed", uiItemId });
                } else if (sanitized.startsWith("cine_skip")) {
                    WiredCinematicStateManager.setControlled(room.getId(), uid, false);
                    WiredHandler.handle(WiredTriggerType.CINE_SKIP_CAMERA, this.client.getHabbo().getRoomUnit(), room, new Object[]{});
                } else if (sanitized.startsWith("in:")) {
                    // Format: in:<uiItemId>:<inputId>
                    String rest = sanitized.substring(3);
                    int colon = rest.indexOf(':');
                    int uiItemId = 0;
                    String inputId = rest;
                    if (colon > 0) {
                        try { uiItemId = Integer.parseInt(rest.substring(0, colon).trim()); } catch (Exception ignored) {}
                        inputId = rest.substring(colon + 1).trim();
                    }
                    if (!inputId.isEmpty()) {
                        WiredHandler.handle(WiredTriggerType.UI_INPUT, this.client.getHabbo().getRoomUnit(), room, new Object[]{ inputId, uiItemId });
                    }
                } else {
                    WiredHandler.handle(WiredTriggerType.UI_INPUT, this.client.getHabbo().getRoomUnit(), room, new Object[]{ sanitized, 0 });
                }
            }
            return;
        }

        if (!this.client.getHabbo().getHabboStats().allowTalk())
            return;

        if (message.getMessage().length() <= RoomChatMessage.MAXIMUM_LENGTH) {
            if (Emulator.getPluginManager().fireEvent(new UserTalkEvent(this.client.getHabbo(), message, RoomChatType.TALK)).isCancelled()) {
                return;
            }

            room.talk(this.client.getHabbo(), message, RoomChatType.TALK);

            if (!message.isCommand) {
                Emulator.getGameEnvironment().getBattlePassManager().progress(this.client.getHabbo(), "habbo_talk");
                if (message.getMessage().contains("o/") || message.getMessage().contains("♫") || message.getMessage().contains("♪")) {
                    Emulator.getGameEnvironment().getBattlePassManager().progress(this.client.getHabbo(), "habbo_sing");
                }
                if (RoomChatMessage.SAVE_ROOM_CHATS) {
                    Emulator.getThreading().run(message);
                }
            }
        } else {
            String reportMessage = Emulator.getTexts().getValue("scripter.warning.chat.length").replace("%username%", this.client.getHabbo().getHabboInfo().getUsername()).replace("%length%", message.getMessage().length() + "");
            ScripterManager.scripterDetected(this.client, reportMessage);
            LOGGER.info(reportMessage);
        }
    }
}
