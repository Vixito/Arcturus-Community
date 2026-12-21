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

public class WiredEffectInitTransaction extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.INIT_TRANSACTION;

    public WiredEffectInitTransaction(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredEffectInitTransaction(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }

    @Override protected String getCineAction() { return "init_tx"; }
    @Override public WiredEffectType getType() { return type; }
    @Override public boolean requiresTriggeringUser() { return true; }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (roomUnit == null || room == null) return false;
        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null) return false;
        WiredChestManager.beginTransaction(room.getId(), habbo.getHabboInfo().getId());
        WiredHandler.handle(WiredTriggerType.TRANSACTION_COMPLETE, roomUnit, room, new Object[]{ "init" });
        return true;
    }
}
