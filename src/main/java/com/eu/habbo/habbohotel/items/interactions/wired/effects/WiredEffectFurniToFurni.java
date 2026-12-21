package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.items.interactions.wired.extra.WiredExtraMoveNoAnimation;
import com.eu.habbo.habbohotel.rooms.FurnitureMovementError;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomTile;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;
import com.eu.habbo.messages.outgoing.rooms.items.FloorItemOnRollerComposer;
import gnu.trove.set.hash.THashSet;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class WiredEffectFurniToFurni extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.FURNI_TO_FURNI;

    private final THashSet<HabboItem> items = new THashSet<>();

    public WiredEffectFurniToFurni(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectFurniToFurni(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null || room.getLayout() == null || this.items.isEmpty()) {
            return false;
        }

        List<HabboItem> valid = new ArrayList<>();
        for (HabboItem item : this.items) {
            if (item != null && room.getHabboItem(item.getId()) != null) {
                valid.add(item);
            }
        }
        this.items.retainAll(valid);
        if (valid.isEmpty()) {
            return false;
        }

        HabboItem sourceItem = null;
        if (stuff != null && stuff.length > 0 && stuff[0] instanceof HabboItem) {
            sourceItem = (HabboItem) stuff[0];
        } else if (valid.size() >= 2) {
            sourceItem = valid.get(0);
        }

        if (sourceItem == null || room.getHabboItem(sourceItem.getId()) == null) {
            return false;
        }

        HabboItem destItem = valid.get(Emulator.getRandom().nextInt(valid.size()));
        if (destItem.getId() == sourceItem.getId() && valid.size() > 1) {
            for (HabboItem candidate : valid) {
                if (candidate.getId() != sourceItem.getId()) {
                    destItem = candidate;
                    break;
                }
            }
        }

        RoomTile oldTile = room.getLayout().getTile(sourceItem.getX(), sourceItem.getY());
        RoomTile destTile = room.getLayout().getTile(destItem.getX(), destItem.getY());
        if (oldTile == null || destTile == null || oldTile == destTile) {
            return false;
        }

        double oldZ = sourceItem.getZ();
        boolean noAnim = room.getRoomSpecialTypes().hasExtraType(this.getX(), this.getY(), WiredExtraMoveNoAnimation.class);
        if (room.moveFurniTo(sourceItem, destTile, sourceItem.getRotation(), null, noAnim) == FurnitureMovementError.NONE) {
            if (!noAnim) {
                room.sendComposer(new FloorItemOnRollerComposer(sourceItem, null, oldTile, oldZ, destTile, sourceItem.getZ(), 0, room).compose());
            }
            return true;
        }

        return false;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(
                this.getDelay(),
                this.items.stream().map(HabboItem::getId).collect(Collectors.toList())
        ));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.items.clear();
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                this.setDelay(data.delay);
                if (data.itemIds != null) {
                    for (Integer id : data.itemIds) {
                        HabboItem item = room.getHabboItem(id);
                        if (item != null) {
                            this.items.add(item);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void onPickUp() {
        this.items.clear();
        this.setDelay(0);
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        this.items.removeIf(item -> item.getRoomId() != this.getRoomId() || room.getHabboItem(item.getId()) == null);
        message.appendBoolean(false);
        message.appendInt(WiredHandler.MAXIMUM_FURNI_SELECTION);
        message.appendInt(this.items.size());
        for (HabboItem item : this.items) {
            message.appendInt(item.getId());
        }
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
        for (int i = 0; i < intCount; i++) {
            packet.readInt();
        }
        packet.readString();

        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
        if (room == null) {
            return false;
        }

        int furniCount = packet.readInt();
        if (furniCount > Emulator.getConfig().getInt("hotel.wired.furni.selection.count", 5)) {
            throw new WiredSaveException("Too many furni selected");
        }

        this.items.clear();
        for (int i = 0; i < furniCount; i++) {
            HabboItem item = room.getHabboItem(packet.readInt());
            if (item != null) {
                this.items.add(item);
            }
        }

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        int delay;
        List<Integer> itemIds;

        JsonData(int delay, List<Integer> itemIds) {
            this.delay = delay;
            this.itemIds = itemIds;
        }
    }
}
