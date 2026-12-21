package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredChestManager;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.habbohotel.wired.WiredTriggerType;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCancelTransaction extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CANCEL_TRANSACTION;

    public WiredEffectCancelTransaction(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredEffectCancelTransaction(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }

    @Override protected String getCineAction() { return "cancel_tx"; }
    @Override public WiredEffectType getType() { return type; }
    @Override public boolean requiresTriggeringUser() { return true; }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (roomUnit == null || room == null) return false;
        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null) return false;
        WiredChestManager.endTransaction(room.getId(), habbo.getHabboInfo().getId());
        WiredHandler.handle(WiredTriggerType.TRANSACTION_FAIL, roomUnit, room, new Object[]{ "cancelled" });
        return true;
    }
}
