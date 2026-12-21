package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.achievements.Achievement;
import com.eu.habbo.habbohotel.achievements.AchievementManager;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.wired.extra.WiredExtraAchievementEnabler;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredEffectType;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectProgressAch extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.PROGRESS_ACH;

    public WiredEffectProgressAch(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredEffectProgressAch(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }

    @Override protected String getCineAction() { return "progress_ach"; }
    @Override public WiredEffectType getType() { return type; }
    @Override public boolean requiresTriggeringUser() { return true; }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (roomUnit == null || room == null) return false;
        String achName = this.textData != null ? this.textData.trim() : "";
        if (achName.isEmpty()) return false;

        boolean hasEnabler = room.getRoomSpecialTypes().hasExtraType(this.getX(), this.getY(), WiredExtraAchievementEnabler.class);
        Habbo owner = Emulator.getGameEnvironment().getHabboManager().getHabbo(room.getOwnerId());
        boolean ownerStaff = owner != null && owner.getHabboInfo().getRank().getId() >= 5;
        if (!hasEnabler && !ownerStaff) {
            return false;
        }

        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null) return false;

        Achievement ach = Emulator.getGameEnvironment().getAchievementManager().getAchievement(achName);
        if (ach == null) return false;

        AchievementManager.progressAchievement(habbo, ach, 1);
        return true;
    }
}
