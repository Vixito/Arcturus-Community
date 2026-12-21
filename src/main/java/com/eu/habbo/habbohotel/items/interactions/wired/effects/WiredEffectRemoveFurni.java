package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;
import gnu.trove.set.hash.THashSet;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class WiredEffectRemoveFurni extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.REMOVE_FURNI;

    private final THashSet<HabboItem> items = new THashSet<>();

    public WiredEffectRemoveFurni(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredEffectRemoveFurni(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        List<HabboItem> toRemove = new ArrayList<>();
        for (HabboItem item : this.items) {
            if (item != null && room.getHabboItem(item.getId()) != null) {
                toRemove.add(item);
            }
        }
        boolean removedAny = false;
        for (HabboItem item : toRemove) {
            Habbo owner = Emulator.getGameEnvironment().getHabboManager().getHabbo(item.getUserId());
            if (owner != null) {
                room.pickUpItem(item, owner);
                removedAny = true;
            }
        }
        return removedAny;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(
                this.getDelay(), this.items.stream().map(HabboItem::getId).collect(Collectors.toList())
        ));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.items.clear();
        String wd = set.getString("wired_data");
        if (wd != null && wd.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wd, JsonData.class);
            if (data != null) {
                this.setDelay(data.delay);
                if (data.itemIds != null) {
                    for (Integer id : data.itemIds) {
                        HabboItem it = room.getHabboItem(id);
                        if (it != null) this.items.add(it);
                    }
                }
            }
        }
    }

    @Override public void onPickUp() { this.items.clear(); this.setDelay(0); }
    @Override public WiredEffectType getType() { return type; }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        this.items.removeIf(i -> i == null || room.getHabboItem(i.getId()) == null);
        message.appendBoolean(false);
        message.appendInt(WiredHandler.MAXIMUM_FURNI_SELECTION);
        message.appendInt(this.items.size());
        for (HabboItem i : this.items) message.appendInt(i.getId());
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString("");
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        for (int i = 0; i < intCount; i++) packet.readInt();
        packet.readString();

        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
        if (room == null) return false;
        int furniCount = packet.readInt();
        if (furniCount > Emulator.getConfig().getInt("hotel.wired.furni.selection.count", 5)) {
            throw new WiredSaveException("Too many furni selected");
        }
        this.items.clear();
        for (int i = 0; i < furniCount; i++) {
            HabboItem it = room.getHabboItem(packet.readInt());
            if (it != null) this.items.add(it);
        }
        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) throw new WiredSaveException("Delay too long");
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        int delay;
        List<Integer> itemIds;
        JsonData(int delay, List<Integer> itemIds) { this.delay = delay; this.itemIds = itemIds; }
    }
}
