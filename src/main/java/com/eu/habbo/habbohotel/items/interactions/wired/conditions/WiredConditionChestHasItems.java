package com.eu.habbo.habbohotel.items.interactions.wired.conditions;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredCondition;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredStorage;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredChestManager;
import com.eu.habbo.habbohotel.wired.WiredConditionType;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredConditionChestHasItems extends InteractionWiredCondition {
    public static final WiredConditionType type = WiredConditionType.CHEST_HAS_ITEMS;

    public WiredConditionChestHasItems(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredConditionChestHasItems(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        for (HabboItem item : room.getFloorItems()) {
            if (item instanceof InteractionWiredStorage) {
                if (WiredChestManager.getCoins(item) > 0 || WiredChestManager.getStoredCount(item) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override public String getWiredData() { return ""; }
    @Override public void loadWiredData(ResultSet set, Room room) throws SQLException {}
    @Override public void onPickUp() {}
    @Override public WiredConditionType getType() { return type; }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        message.appendBoolean(false);
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString("");
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(0);
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet) {
        int intCount = packet.readInt();
        for (int i = 0; i < intCount; i++) packet.readInt();
        packet.readString();
        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();
        return true;
    }
}
