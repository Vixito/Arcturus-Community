package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.rooms.variables.InternalVariableEvaluator;
import com.eu.habbo.habbohotel.rooms.variables.RoomVariable;
import com.eu.habbo.habbohotel.rooms.variables.VariableScope;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.users.HabboItem;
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

public class WiredEffectOpenUi extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.OPEN_UI;

    private String configJson = "{\"mode\":\"notification\",\"title\":\"Notificacion\",\"message\":\"\",\"btn1\":\"Aceptar\",\"btn2\":\"Cancelar\",\"keys\":\"up,down,left,right,space\",\"groupId\":\"default\",\"closeExisting\":true,\"wasdAsArrows\":true,\"repeatOnHold\":false}";
    private int scope = 0; // 0 = triggering user, 1 = whole room

    public WiredEffectOpenUi(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectOpenUi(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    private String interpolate(String raw, Room room, RoomUnit roomUnit, Habbo habbo, Object[] stuff) {
        if (raw == null || raw.isEmpty()) return "";
        String formatted = raw;
        String username = habbo != null ? habbo.getHabboInfo().getUsername() : "Usuario";
        formatted = formatted.replace("%user%", username)
            .replace("%username%", username)
            .replace("%roomname%", room != null ? room.getName() : "")
            .replace("%online_count%", String.valueOf(Emulator.getGameEnvironment().getHabboManager().getOnlineCount()));

        if (formatted.contains("$(") && room != null && room.getVariableManager() != null) {
            Pattern pattern = Pattern.compile("\\$\\(([^)]+)\\)");
            Matcher matcher = pattern.matcher(formatted);
            StringBuffer sb = new StringBuffer();
            while (matcher.find()) {
                String varName = matcher.group(1).trim();
                String val = null;
                if (varName.startsWith("@")) {
                    HabboItem furni = (stuff != null && stuff.length > 0 && stuff[0] instanceof HabboItem) ? (HabboItem) stuff[0] : null;
                    val = String.valueOf(InternalVariableEvaluator.get(varName, room, habbo, roomUnit, furni));
                } else {
                    RoomVariable v = room.getVariableManager().getRoomVariable(varName, 0, VariableScope.CONTEXT);
                    if (v == null && habbo != null) {
                        v = room.getVariableManager().getRoomVariable(varName, habbo.getHabboInfo().getId(), VariableScope.USER);
                    }
                    if (v == null) {
                        v = room.getVariableManager().getRoomVariable(varName, room.getId(), VariableScope.ROOM);
                    }
                    if (v != null && v.hasValue()) {
                        val = String.valueOf(v.getValue());
                    }
                }
                matcher.appendReplacement(sb, Matcher.quoteReplacement(val != null ? val : "0"));
            }
            matcher.appendTail(sb);
            formatted = sb.toString();
        }
        return formatted;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        String payload = this.configJson != null ? this.configJson : "{}";

        if (this.scope == 1 || roomUnit == null) {
            for (Habbo target : room.getHabbos()) {
                if (target == null || target.getClient() == null) continue;
                THashMap<String, String> params = new THashMap<>();
                params.put("roomId", String.valueOf(room.getId()));
                params.put("itemId", String.valueOf(this.getId()));
                params.put("payload", interpolate(payload, room, target.getRoomUnit(), target, stuff));
                target.getClient().sendResponse(new BubbleAlertComposer("wired.ui.open", params));
            }
            return true;
        }

        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null || habbo.getClient() == null) return false;

        THashMap<String, String> params = new THashMap<>();
        params.put("roomId", String.valueOf(room.getId()));
        params.put("itemId", String.valueOf(this.getId()));
        params.put("payload", interpolate(payload, room, roomUnit, habbo, stuff));
        habbo.getClient().sendResponse(new BubbleAlertComposer("wired.ui.open", params));
        return true;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.configJson, this.scope, this.getDelay()));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.scope = 0;
        this.setDelay(0);
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                if (data.configJson != null && !data.configJson.isEmpty()) this.configJson = data.configJson;
                this.scope = data.scope;
                this.setDelay(data.delay);
            }
        }
    }

    @Override
    public void onPickUp() {
        this.scope = 0;
        this.setDelay(0);
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        message.appendBoolean(false);
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString(this.configJson != null ? this.configJson : "");
        message.appendInt(1);
        message.appendInt(this.scope);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        int newScope = 0;
        for (int i = 0; i < intCount; i++) {
            int val = packet.readInt();
            if (i == 0) newScope = (val == 1) ? 1 : 0;
        }

        String raw = packet.readString();
        if (raw == null) raw = "{}";
        if (raw.length() > 1400) raw = raw.substring(0, 1400);

        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }

        this.scope = newScope;
        this.configJson = raw;
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        String configJson;
        int scope;
        int delay;

        public JsonData(String configJson, int scope, int delay) {
            this.configJson = configJson;
            this.scope = scope;
            this.delay = delay;
        }
    }
}
