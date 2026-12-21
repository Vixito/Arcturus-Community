package com.eu.habbo.habbohotel.items.interactions.wired.extra;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredExtra;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.messages.ServerMessage;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredExtraExecutionLimit extends InteractionWiredExtra {
    private static final long DEFAULT_WINDOW_MS = 1000L;
    private long lastExecutionMillis = 0L;

    public WiredExtraExecutionLimit(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredExtraExecutionLimit(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    public synchronized boolean allowExecution(long now) {
        long window = DEFAULT_WINDOW_MS;
        String extra = this.getExtradata();
        if (extra != null && !extra.isEmpty()) {
            try {
                long parsed = Long.parseLong(extra.trim());
                if (parsed >= 100L && parsed <= 60000L) {
                    window = parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        if (now - this.lastExecutionMillis < window) {
            return false;
        }
        this.lastExecutionMillis = now;
        return true;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        return true;
    }

    @Override
    public String getWiredData() {
        return null;
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
    }

    @Override
    public void onPickUp() {
        this.lastExecutionMillis = 0L;
    }

    @Override
    public void onWalk(RoomUnit roomUnit, Room room, Object[] objects) throws Exception {
    }
}
