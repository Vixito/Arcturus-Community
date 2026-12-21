package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.rooms.variables.RoomVariable;
import com.eu.habbo.habbohotel.rooms.variables.VariableScope;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;
import com.eu.habbo.messages.outgoing.generic.alerts.BubbleAlertComposer;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class AbstractWiredCineEffect extends InteractionWiredEffect {
    protected int param1 = 0;
    protected int param2 = 0;
    protected int param3 = 0;
    protected String textData = "";

    public AbstractWiredCineEffect(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public AbstractWiredCineEffect(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    protected abstract String getCineAction();

    protected void sendCineEvent(Room room, Habbo target, THashMap<String, String> params) {
        params.put("action", getCineAction());
        params.put("roomId", String.valueOf(room.getId()));
        if (target != null && target.getClient() != null) {
            target.getClient().sendResponse(new BubbleAlertComposer("wired.cine.event", params));
        } else {
            for (Habbo h : room.getHabbos()) {
                if (h != null && h.getClient() != null) {
                    h.getClient().sendResponse(new BubbleAlertComposer("wired.cine.event", params));
                }
            }
        }
    }

    protected void sendCineEvent(Room room, RoomUnit roomUnit, THashMap<String, String> params) {
        Habbo target = roomUnit != null ? room.getHabbo(roomUnit) : null;
        sendCineEvent(room, target, params);
    }

    protected String interpolateText(String raw, Room room, Habbo habbo) {
        if (raw == null || raw.isEmpty()) return "";
        String out = raw;
        String username = habbo != null ? habbo.getHabboInfo().getUsername() : "Usuario";
        out = out.replace("%user%", username).replace("%username%", username)
                .replace("%roomname%", room != null ? room.getName() : "");
        if (out.contains("$(") && room != null && room.getVariableManager() != null) {
            Pattern p = Pattern.compile("\\$\\(([^)]+)\\)");
            Matcher m = p.matcher(out);
            StringBuffer sb = new StringBuffer();
            while (m.find()) {
                String varName = m.group(1).trim();
                RoomVariable v = null;
                if (habbo != null) {
                    v = room.getVariableManager().getRoomVariable(varName, habbo.getHabboInfo().getId(), VariableScope.USER);
                }
                if (v == null) {
                    v = room.getVariableManager().getRoomVariable(varName, room.getId(), VariableScope.ROOM);
                }
                String val = (v != null && v.hasValue()) ? String.valueOf(v.getValue()) : "0";
                m.appendReplacement(sb, Matcher.quoteReplacement(val));
            }
            m.appendTail(sb);
            out = sb.toString();
        }
        return out;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new CineJsonData(
                this.param1, this.param2, this.param3, this.textData, this.getDelay()
        ));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.param1 = 0;
        this.param2 = 0;
        this.param3 = 0;
        this.textData = "";
        this.setDelay(0);
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            CineJsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, CineJsonData.class);
            if (data != null) {
                this.param1 = data.p1;
                this.param2 = data.p2;
                this.param3 = data.p3;
                this.textData = data.text != null ? data.text : "";
                this.setDelay(data.delay);
            }
        }
    }

    @Override
    public void onPickUp() {
        this.param1 = 0;
        this.param2 = 0;
        this.param3 = 0;
        this.textData = "";
        this.setDelay(0);
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        message.appendBoolean(false);
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString(this.textData != null ? this.textData : "");
        message.appendInt(3);
        message.appendInt(this.param1);
        message.appendInt(this.param2);
        message.appendInt(this.param3);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        int p1 = intCount >= 1 ? packet.readInt() : 0;
        int p2 = intCount >= 2 ? packet.readInt() : 0;
        int p3 = intCount >= 3 ? packet.readInt() : 0;
        for (int i = 3; i < intCount; i++) packet.readInt();

        String txt = packet.readString();
        if (txt != null && txt.length() > 300) txt = txt.substring(0, 300);

        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }

        this.param1 = p1;
        this.param2 = p2;
        this.param3 = p3;
        this.textData = txt != null ? txt : "";
        this.setDelay(delay);
        return true;
    }

    @Override
    public boolean requiresTriggeringUser() {
        return false;
    }

    public static class CineJsonData {
        int p1;
        int p2;
        int p3;
        String text;
        int delay;

        public CineJsonData(int p1, int p2, int p3, String text, int delay) {
            this.p1 = p1;
            this.p2 = p2;
            this.p3 = p3;
            this.text = text;
            this.delay = delay;
        }
    }
}
