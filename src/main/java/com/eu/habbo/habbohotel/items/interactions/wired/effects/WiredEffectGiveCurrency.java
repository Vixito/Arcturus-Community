package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredStorage;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredChestManager;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.habbohotel.wired.WiredTriggerType;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectGiveCurrency extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.GIVE_CURRENCY;

    public WiredEffectGiveCurrency(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredEffectGiveCurrency(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }

    @Override protected String getCineAction() { return "give_currency"; }
    @Override public WiredEffectType getType() { return type; }
    @Override public boolean requiresTriggeringUser() { return true; }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (roomUnit == null || room == null) return false;
        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null) return false;

        int amount = Math.max(1, Math.min(10000, this.param1 > 0 ? this.param1 : 1));
        HabboItem chest = null;
        for (HabboItem item : room.getRoomSpecialTypes().getTriggers()) {
            if (item instanceof InteractionWiredStorage && WiredChestManager.getCoins(item) >= amount) {
                chest = item;
                break;
            }
        }
        if (chest == null) {
            for (HabboItem item : room.getFloorItems()) {
                if (item instanceof InteractionWiredStorage && item.getUserId() == room.getOwnerId() && WiredChestManager.getCoins(item) >= amount) {
                    chest = item;
                    break;
                }
            }
        }

        if (chest == null || !WiredChestManager.takeCoins(chest, amount)) {
            WiredHandler.handle(WiredTriggerType.TRANSACTION_FAIL, roomUnit, room, new Object[]{ "insufficient_funds" });
            return false;
        }

        habbo.giveCredits(amount);
        WiredHandler.handle(WiredTriggerType.TRANSACTION_COMPLETE, roomUnit, room, new Object[]{ "credits", amount });
        return true;
    }
}
