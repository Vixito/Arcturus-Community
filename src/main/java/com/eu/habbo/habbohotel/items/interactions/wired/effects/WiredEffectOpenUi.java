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
import com.eu.habbo.habbohotel.wired.WiredUiStateManager;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;
import com.eu.habbo.messages.outgoing.generic.alerts.BubbleAlertComposer;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WiredEffectOpenUi extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.OPEN_UI;

    private final List<HabboItem> items = new ArrayList<>();
    private int closeExisting = 1; // 1 = close existing window in same group
    private int scope = 0;         // 0 = triggering user, 1 = whole room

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

    private String extractGroupId(String payload) {
        if (payload == null) return "default";
        Matcher m = Pattern.compile("\"groupId\"\\s*:\\s*\"([^\"]*)\"").matcher(payload);
        return m.find() ? m.group(1) : "default";
    }

    private void sendUiToHabbo(Room room, Habbo target, WiredEffectUiDefinition def, Object[] stuff) {
        if (target == null || target.getClient() == null || def == null) return;
        String payload = interpolate(def.getConfigJson(), room, target.getRoomUnit(), target, stuff);
        String groupId = extractGroupId(payload);
        WiredUiStateManager.markOpen(room.getId(), target.getHabboInfo().getId(), def.getId(), groupId, this.closeExisting == 1);

        THashMap<String, String> params = new THashMap<>();
        params.put("roomId", String.valueOf(room.getId()));
        params.put("uiItemId", String.valueOf(def.getId()));
        params.put("closeExisting", this.closeExisting == 1 ? "1" : "0");
        params.put("payload", payload);
        target.getClient().sendResponse(new BubbleAlertComposer("wired.ui.open", params));
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        this.items.removeIf(i -> i == null || i.getRoomId() != this.getRoomId() || room.getHabboItem(i.getId()) == null);
        if (this.items.isEmpty()) return false;

        List<WiredEffectUiDefinition> defs = new ArrayList<>();
        for (HabboItem it : this.items) {
            if (it instanceof WiredEffectUiDefinition) defs.add((WiredEffectUiDefinition) it);
        }
        if (defs.isEmpty()) return false;

        if (this.scope == 1 || roomUnit == null) {
            for (Habbo target : room.getHabbos()) {
                for (WiredEffectUiDefinition def : defs) {
                    sendUiToHabbo(room, target, def, stuff);
                }
            }
            return true;
        }

        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null) return false;
        for (WiredEffectUiDefinition def : defs) {
            sendUiToHabbo(room, habbo, def, stuff);
        }
        return true;
    }

    @Override
    public String getWiredData() {
        List<Integer> ids = new ArrayList<>();
        for (HabboItem it : this.items) {
            if (it != null && it.getRoomId() != 0) ids.add(it.getId());
        }
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(ids, this.closeExisting, this.scope, this.getDelay()));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.items.clear();
        this.closeExisting = 1;
        this.scope = 0;
        this.setDelay(0);
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                this.closeExisting = data.closeExisting;
                this.scope = data.scope;
                this.setDelay(data.delay);
                if (data.itemIds != null && room != null) {
                    for (Integer id : data.itemIds) {
                        HabboItem item = room.getHabboItem(id);
                        if (item != null) this.items.add(item);
                    }
                }
            }
        }
    }

    @Override
    public void onPickUp() {
        this.items.clear();
        this.closeExisting = 1;
        this.scope = 0;
        this.setDelay(0);
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        this.items.removeIf(i -> i == null || i.getRoomId() != this.getRoomId() || room.getHabboItem(i.getId()) == null);
        message.appendBoolean(false);
        message.appendInt(WiredHandler.MAXIMUM_FURNI_SELECTION);
        message.appendInt(this.items.size());
        for (HabboItem it : this.items) message.appendInt(it.getId());

        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString("");
        message.appendInt(2);
        message.appendInt(this.closeExisting);
        message.appendInt(this.scope);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        int newClose = 1;
        int newScope = 0;
        for (int i = 0; i < intCount; i++) {
            int val = packet.readInt();
            if (i == 0) newClose = (val == 1) ? 1 : 0;
            if (i == 1) newScope = (val == 1) ? 1 : 0;
        }

        packet.readString();

        int itemCount = packet.readInt();
        if (itemCount > Emulator.getConfig().getInt("hotel.wired.furni.selection.count", 20)) {
            throw new WiredSaveException("Too many furni selected");
        }
        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
        List<HabboItem> newItems = new ArrayList<>();
        for (int i = 0; i < itemCount; i++) {
            int itemId = packet.readInt();
            HabboItem it = room != null ? room.getHabboItem(itemId) : null;
            if (it != null) newItems.add(it);
        }

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }

        this.items.clear();
        this.items.addAll(newItems);
        this.closeExisting = newClose;
        this.scope = newScope;
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        List<Integer> itemIds;
        int closeExisting;
        int scope;
        int delay;

        public JsonData(List<Integer> itemIds, int closeExisting, int scope, int delay) {
            this.itemIds = itemIds;
            this.closeExisting = closeExisting;
            this.scope = scope;
            this.delay = delay;
        }
    }
}
