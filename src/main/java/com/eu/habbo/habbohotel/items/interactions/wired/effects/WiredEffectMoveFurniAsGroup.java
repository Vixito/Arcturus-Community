package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.items.interactions.wired.extra.WiredExtraMoveCarryUsers;
import com.eu.habbo.habbohotel.items.interactions.wired.extra.WiredExtraMoveNoAnimation;
import com.eu.habbo.habbohotel.rooms.FurnitureMovementError;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomTile;
import com.eu.habbo.habbohotel.rooms.RoomTileState;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;
import com.eu.habbo.messages.outgoing.rooms.items.FloorItemOnRollerComposer;
import com.eu.habbo.messages.outgoing.rooms.users.RoomUnitOnRollerComposer;
import gnu.trove.set.hash.THashSet;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class WiredEffectMoveFurniAsGroup extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.MOVE_FURNI_AS_GROUP;

    private final THashSet<HabboItem> items = new THashSet<>();
    private int direction = 0; // 0=random, 1=N(0,-1), 2=E(1,0), 3=S(0,1), 4=W(-1,0)

    public WiredEffectMoveFurniAsGroup(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectMoveFurniAsGroup(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    private int[] resolveDelta() {
        int dir = this.direction;
        if (dir == 0) {
            dir = 1 + Emulator.getRandom().nextInt(4);
        }
        switch (dir) {
            case 1: return new int[]{0, -1};
            case 2: return new int[]{1, 0};
            case 3: return new int[]{0, 1};
            case 4: return new int[]{-1, 0};
            default: return new int[]{0, 0};
        }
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

        int[] delta = resolveDelta();
        int dx = delta[0];
        int dy = delta[1];
        if (dx == 0 && dy == 0) {
            return false;
        }

        Map<Integer, RoomTile> oldTiles = new HashMap<>();
        Map<Integer, RoomTile> newTiles = new HashMap<>();
        Set<Integer> groupIds = valid.stream().map(HabboItem::getId).collect(Collectors.toSet());

        for (HabboItem item : valid) {
            RoomTile oldTile = room.getLayout().getTile(item.getX(), item.getY());
            RoomTile newTile = room.getLayout().getTile((short) (item.getX() + dx), (short) (item.getY() + dy));
            if (oldTile == null || newTile == null || newTile.state == RoomTileState.INVALID) {
                return false;
            }
            FurnitureMovementError err = room.furnitureFitsAt(newTile, item, item.getRotation(), true);
            if (err != FurnitureMovementError.NONE && err != FurnitureMovementError.TILE_HAS_HABBOS && err != FurnitureMovementError.TILE_HAS_BOTS && err != FurnitureMovementError.TILE_HAS_PETS) {
                HabboItem top = room.getTopItemAt(newTile.x, newTile.y);
                if (top == null || !groupIds.contains(top.getId())) {
                    return false;
                }
            }
            oldTiles.put(item.getId(), oldTile);
            newTiles.put(item.getId(), newTile);
        }

        boolean noAnim = room.getRoomSpecialTypes().hasExtraType(this.getX(), this.getY(), WiredExtraMoveNoAnimation.class);
        boolean carryUsers = room.getRoomSpecialTypes().hasExtraType(this.getX(), this.getY(), WiredExtraMoveCarryUsers.class);

        Map<Integer, Double> oldZs = new HashMap<>();
        List<RoomUnit> unitsToCarry = new ArrayList<>();
        Map<Integer, RoomTile> unitTargets = new HashMap<>();

        if (carryUsers) {
            for (HabboItem item : valid) {
                RoomTile oldTile = oldTiles.get(item.getId());
                RoomTile newTile = newTiles.get(item.getId());
                Collection<RoomUnit> units = room.getRoomUnitsAt(oldTile);
                if (units != null) {
                    for (RoomUnit u : units) {
                        if (!unitsToCarry.contains(u)) {
                            unitsToCarry.add(u);
                            unitTargets.put(u.getId(), newTile);
                        }
                    }
                }
            }
        }

        THashSet<RoomTile> refreshTiles = new THashSet<>();
        for (HabboItem item : valid) {
            oldZs.put(item.getId(), item.getZ());
            RoomTile oldTile = oldTiles.get(item.getId());
            RoomTile newTile = newTiles.get(item.getId());
            refreshTiles.addAll(room.getLayout().getTilesAt(oldTile, item.getBaseItem().getWidth(), item.getBaseItem().getLength(), item.getRotation()));
            item.setX(newTile.x);
            item.setY(newTile.y);
            item.needsUpdate(true);
            refreshTiles.addAll(room.getLayout().getTilesAt(newTile, item.getBaseItem().getWidth(), item.getBaseItem().getLength(), item.getRotation()));
        }

        room.updateTiles(refreshTiles);

        for (HabboItem item : valid) {
            RoomTile oldTile = oldTiles.get(item.getId());
            RoomTile newTile = newTiles.get(item.getId());
            double oldZ = oldZs.get(item.getId());
            if (!noAnim) {
                room.sendComposer(new FloorItemOnRollerComposer(item, null, oldTile, oldZ, newTile, item.getZ(), 0, room).compose());
            } else {
                room.updateItem(item);
            }
        }

        if (carryUsers) {
            for (RoomUnit u : unitsToCarry) {
                RoomTile target = unitTargets.get(u.getId());
                if (target != null && target.state != RoomTileState.INVALID && target.state != RoomTileState.BLOCKED) {
                    double prevZ = u.getZ();
                    double nextZ = target.getStackHeight();
                    if (noAnim) {
                        u.setLocation(target);
                        u.setZ(nextZ);
                        u.statusUpdate(true);
                    } else {
                        room.sendComposer(new RoomUnitOnRollerComposer(u, target, room).compose());
                    }
                }
            }
        }

        return true;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(
                this.direction,
                this.getDelay(),
                this.items.stream().map(HabboItem::getId).collect(Collectors.toList())
        ));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.items.clear();
        this.direction = 0;
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                this.direction = Math.max(0, Math.min(4, data.direction));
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
        this.direction = 0;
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
        message.appendInt(1);
        message.appendInt(this.direction);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        int newDir = intCount >= 1 ? Math.max(0, Math.min(4, packet.readInt())) : 0;
        for (int i = 1; i < intCount; i++) {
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
        this.direction = newDir;
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        int direction;
        int delay;
        List<Integer> itemIds;

        JsonData(int direction, int delay, List<Integer> itemIds) {
            this.direction = direction;
            this.delay = delay;
            this.itemIds = itemIds;
        }
    }
}
