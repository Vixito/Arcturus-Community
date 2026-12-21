package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineSpeech extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_SPEECH;

    public WiredEffectCineSpeech(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineSpeech(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "speech";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        Habbo target = roomUnit != null ? room.getHabbo(roomUnit) : null;
        String raw = this.textData != null ? this.textData : "";
        String speaker = "";
        String text = raw;
        int sep = raw.indexOf('|');
        if (sep > 0) {
            speaker = raw.substring(0, sep).trim();
            text = raw.substring(sep + 1).trim();
        }
        int duration = this.param1 > 0 ? Math.min(30000, this.param1) : 5000;
        THashMap<String, String> params = new THashMap<>();
        params.put("speaker", interpolateText(speaker, room, target));
        params.put("text", interpolateText(text, room, target));
        params.put("durationMs", String.valueOf(duration));
        sendCineEvent(room, target, params);
        return true;
    }
}
