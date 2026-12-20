package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.pets.Pet;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomTile;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class WiredEffectPetMoveToFurni extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.PET_MOVE_TO_FURNI;

    private List<HabboItem> items;
    private String petName = "";

    public WiredEffectPetMoveToFurni(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
        this.items = new ArrayList<>();
    }

    public WiredEffectPetMoveToFurni(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
        this.items = new ArrayList<>();
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        this.items.removeIf(item -> item == null || item.getRoomId() != this.getRoomId() || room.getHabboItem(item.getId()) == null);

        message.appendBoolean(false);
        message.appendInt(WiredHandler.MAXIMUM_FURNI_SELECTION);
        message.appendInt(this.items.size());
        for (HabboItem item : this.items) {
            message.appendInt(item.getId());
        }

        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString(this.petName != null ? this.petName : "");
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

        String newPetName = packet.readString();
        if (newPetName == null) newPetName = "";
        if (newPetName.length() > 64) newPetName = newPetName.substring(0, 64);

        int itemsCount = packet.readInt();
        if (itemsCount > Emulator.getConfig().getInt("hotel.wired.furni.selection.count", 10)) {
            throw new WiredSaveException("Too many furni selected");
        }

        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
        List<HabboItem> newItems = new ArrayList<>();
        for (int i = 0; i < itemsCount; i++) {
            int itemId = packet.readInt();
            HabboItem it = room != null ? room.getHabboItem(itemId) : null;
            if (it == null) throw new WiredSaveException("Item " + itemId + " not found");
            newItems.add(it);
        }

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }

        this.items.clear();
        this.items.addAll(newItems);
        this.petName = newPetName.trim();
        this.setDelay(delay);
        return true;
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null || this.items.isEmpty() || room.getCurrentPets() == null || room.getCurrentPets().isEmpty()) {
            return false;
        }

        this.items.removeIf(item -> item == null || item.getRoomId() != this.getRoomId() || room.getHabboItem(item.getId()) == null);
        if (this.items.isEmpty()) return false;

        String filter = this.petName != null ? this.petName.trim() : "";
        boolean movedAny = false;

        for (Pet pet : room.getCurrentPets().valueCollection()) {
            if (pet == null || pet.getRoomUnit() == null) continue;
            if (!filter.isEmpty() && !pet.getName().equalsIgnoreCase(filter)) continue;

            HabboItem targetItem = this.items.get(Emulator.getRandom().nextInt(this.items.size()));
            if (targetItem != null && room.getLayout() != null) {
                RoomTile tile = room.getLayout().getTile(targetItem.getX(), targetItem.getY());
                if (tile != null) {
                    pet.getRoomUnit().setCanWalk(true);
                    pet.getRoomUnit().setGoalLocation(tile);
                    movedAny = true;
                }
            }
        }
        return movedAny;
    }

    @Override
    public String getWiredData() {
        ArrayList<Integer> itemIds = new ArrayList<>();
        if (this.items != null) {
            for (HabboItem item : this.items) {
                if (item != null && item.getRoomId() != 0) itemIds.add(item.getId());
            }
        }
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.petName, itemIds, this.getDelay()));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.items = new ArrayList<>();
        this.petName = "";
        this.setDelay(0);
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                this.setDelay(data.delay);
                this.petName = data.petName != null ? data.petName : "";
                if (data.items != null && room != null) {
                    for (int itemId : data.items) {
                        HabboItem item = room.getHabboItem(itemId);
                        if (item != null) this.items.add(item);
                    }
                }
            }
        }
    }

    @Override
    public void onPickUp() {
        this.items.clear();
        this.petName = "";
        this.setDelay(0);
    }

    static class JsonData {
        String petName;
        List<Integer> items;
        int delay;

        public JsonData(String petName, List<Integer> items, int delay) {
            this.petName = petName;
            this.items = items;
            this.delay = delay;
        }
    }
}
