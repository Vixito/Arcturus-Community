package com.eu.habbo.habbohotel.wired;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredExtra;
import com.eu.habbo.habbohotel.items.interactions.wired.extra.WiredExtraLinkMeta;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;

import java.util.List;

public final class WiredLinkBus {
    private static final int MAX_DEPTH = 5;
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private WiredLinkBus() {
    }

    public static void publish(int ownerId, String channel, String payload, boolean isDataframe, Room sourceRoom, RoomUnit actor) {
        if (sourceRoom == null || channel == null || channel.trim().isEmpty()) {
            return;
        }
        int currentDepth = DEPTH.get();
        if (currentDepth >= MAX_DEPTH) {
            return;
        }

        String normalizedChannel = channel.trim().toLowerCase();
        DEPTH.set(currentDepth + 1);
        try {
            List<Room> activeRooms = Emulator.getGameEnvironment().getRoomManager().getActiveRooms();
            WiredTriggerType triggerType = isDataframe ? WiredTriggerType.RECEIVE_DATAFRAME : WiredTriggerType.RECEIVE_MESSAGE;
            for (Room targetRoom : activeRooms) {
                if (targetRoom == null || !targetRoom.isLoaded() || targetRoom.getRoomSpecialTypes() == null) {
                    continue;
                }
                boolean allowed = (targetRoom.getOwnerId() == ownerId);
                if (!allowed) {
                    for (InteractionWiredExtra extra : targetRoom.getRoomSpecialTypes().getExtras()) {
                        if (extra instanceof WiredExtraLinkMeta) {
                            String extraData = extra.getExtradata() != null ? extra.getExtradata().trim().toLowerCase() : "";
                            if (extraData.equals(normalizedChannel)) {
                                allowed = true;
                                break;
                            }
                        }
                    }
                }
                if (!allowed) {
                    continue;
                }
                WiredHandler.handle(triggerType, actor, targetRoom, new Object[]{ channel.trim(), payload != null ? payload : "", sourceRoom.getId() });
            }
        } finally {
            DEPTH.set(currentDepth);
        }
    }
}
