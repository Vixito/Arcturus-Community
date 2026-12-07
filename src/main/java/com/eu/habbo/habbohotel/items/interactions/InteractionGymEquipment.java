package com.eu.habbo.habbohotel.items.interactions;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.achievements.AchievementManager;
import com.eu.habbo.habbohotel.bots.Bot;
import com.eu.habbo.habbohotel.items.ICycleable;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.*;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.users.HabboGender;
import com.eu.habbo.messages.outgoing.rooms.users.RoomUserStatusComposer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;

public class InteractionGymEquipment extends InteractionEffectTile implements ICycleable {
    private static final Logger LOGGER = LoggerFactory.getLogger(InteractionGymEquipment.class);
    private static final ConcurrentHashMap<Integer, Long> RP_GYM_LAST_TICK = new ConcurrentHashMap<>();
    private static final long RP_GYM_COOLDOWN_MS = 18000L;
    private static final int RP_GYM_ENERGY_COST = 6;

    private int startTime = 0;
    private int rpLastTrainTime = 0;
    private int roomUnitId = -1;

    public InteractionGymEquipment(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public InteractionGymEquipment(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    private boolean isOccupantStillPresent(Room room) {
        if (this.roomUnitId == -1 || room == null) return false;
        RoomUnit occupant = this.getCurrentRoomUnit(room);
        if (occupant == null || occupant.getCurrentLocation() == null) return false;
        return occupant.getX() == this.getX() && occupant.getY() == this.getY();
    }

    @Override
    public boolean canWalkOn(RoomUnit roomUnit, Room room, Object[] objects) {
        if (this.roomUnitId != -1 && this.roomUnitId != roomUnit.getId() && !this.isOccupantStillPresent(room)) {
            this.reset(room);
        }
        return (this.roomUnitId == -1 || this.roomUnitId == roomUnit.getId())
            && super.canWalkOn(roomUnit, room, objects)
            && (roomUnit.getRoomUnitType().equals(RoomUnitType.USER) || roomUnit.getRoomUnitType().equals(RoomUnitType.BOT));
    }

    @Override
    public boolean isWalkable() {
        if (this.roomUnitId == -1) return true;
        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
        if (room != null && !this.isOccupantStillPresent(room)) {
            this.roomUnitId = -1;
            return true;
        }
        return false;
    }

    @Override
    public void onWalkOn(RoomUnit roomUnit, Room room, Object[] objects) throws Exception {
        super.onWalkOn(roomUnit, room, objects);

        if (this.forceRotation()) {
            roomUnit.setRotation(RoomUserRotation.fromValue(this.getRotation()));
            roomUnit.canRotate = false;
            room.sendComposer(new RoomUserStatusComposer(roomUnit).compose());
        }
        this.roomUnitId = roomUnit.getId();

        // Activar estado animado del furni de inmediato
        this.setExtradata("1");
        room.updateItemState(this);

        if (roomUnit.getRoomUnitType() == RoomUnitType.USER) {
            Habbo habbo = room.getHabbo(roomUnit);

            if (habbo != null) {
                int now = Emulator.getIntUnixTimestamp();
                this.startTime = now;
                this.rpLastTrainTime = now;

                // Garantizar aplicación inmediata del efecto visual del equipo de gimnasio
                int fxId = habbo.getHabboInfo().getGender().equals(HabboGender.M)
                    ? this.getBaseItem().getEffectM()
                    : this.getBaseItem().getEffectF();
                if (fxId > 0) {
                    room.giveEffect(habbo, fxId, -1);
                }

                // En modo RP aplicar entrenamiento real al personaje al subir a la máquina
                if (habbo.isRoleplaySession()) {
                    this.applyRpGymWorkout(habbo, fxId);
                }
            }
        }
    }

    @Override
    public void onWalkOff(RoomUnit roomUnit, Room room, Object[] objects) throws Exception {
        super.onWalkOff(roomUnit, room, objects);
        room.giveEffect(roomUnit, 0, -1);

        if (this.forceRotation()) {
            roomUnit.canRotate = true;
        }

        this.reset(room);
    }

    public String achievementName() {
        return Emulator.getConfig().getValue("hotel.furni.gym.achievement." + this.getBaseItem().getName(), "");
    }

    public boolean forceRotation() {
        return Emulator.getConfig().getBoolean("hotel.furni.gym.forcerot." + this.getBaseItem().getName(), true);
    }

    @Override
    public void cycle(Room room) {
        if (this.roomUnitId != -1) {
            if (!this.isOccupantStillPresent(room)) {
                this.reset(room);
                return;
            }

            Habbo habbo = room.getHabboByRoomUnitId(this.roomUnitId);

            if (habbo != null) {
                int timestamp = Emulator.getIntUnixTimestamp();
                if (timestamp - this.startTime >= 120) {
                    String achievement = this.achievementName();

                    if (!achievement.isEmpty()) {
                        AchievementManager.progressAchievement(habbo.getHabboInfo().getId(), Emulator.getGameEnvironment().getAchievementManager().getAchievement(achievement));
                    }

                    this.startTime = timestamp;
                }

                if (habbo.isRoleplaySession() && timestamp - this.rpLastTrainTime >= 25) {
                    this.rpLastTrainTime = timestamp;
                    int fxId = habbo.getHabboInfo().getGender().equals(HabboGender.M)
                        ? this.getBaseItem().getEffectM()
                        : this.getBaseItem().getEffectF();
                    this.applyRpGymWorkout(habbo, fxId);
                }
            }
        }
    }

    private void applyRpGymWorkout(final Habbo habbo, final int effectId) {
        if (habbo == null || !habbo.isRoleplaySession()) return;
        final int userId = habbo.getHabboInfo().getId();
        final long nowMs = System.currentTimeMillis();
        Long lastTick = RP_GYM_LAST_TICK.get(userId);
        if (lastTick != null && (nowMs - lastTick) < RP_GYM_COOLDOWN_MS) {
            return;
        }
        RP_GYM_LAST_TICK.put(userId, nowMs);

        final boolean isStrengthMachine = (effectId == 114 || effectId == 195);
        final String furniLabel = (this.getBaseItem() != null && this.getBaseItem().getFullName() != null && !this.getBaseItem().getFullName().isEmpty())
            ? this.getBaseItem().getFullName()
            : "equipo de gimnasio";

        Emulator.getThreading().run(() -> {
            try (Connection conn = Emulator.getDatabase().getDataSource().getConnection()) {
                int energy = 0;
                int strength = 10;
                int maxHp = 100;
                try (PreparedStatement sel = conn.prepareStatement("SELECT energy, strength, max_hp FROM rp_characters WHERE user_id = ? LIMIT 1")) {
                    sel.setInt(1, userId);
                    try (ResultSet rs = sel.executeQuery()) {
                        if (!rs.next()) return;
                        energy = rs.getInt("energy");
                        strength = rs.getInt("strength");
                        maxHp = rs.getInt("max_hp");
                    }
                }

                if (energy < RP_GYM_ENERGY_COST) {
                    habbo.talk("*está sin energía suficiente para entrenar en " + furniLabel + "*", RoomChatMessageBubbles.getBubble(33));
                    return;
                }

                if (isStrengthMachine) {
                    int gain = strength < 100 ? 1 : 0;
                    try (PreparedStatement upd = conn.prepareStatement(
                        "UPDATE rp_characters SET energy = GREATEST(0, energy - ?), hunger = GREATEST(0, hunger - ?), strength = LEAST(100, strength + ?) WHERE user_id = ?"
                    )) {
                        upd.setInt(1, RP_GYM_ENERGY_COST);
                        upd.setInt(2, RP_GYM_ENERGY_COST);
                        upd.setInt(3, gain);
                        upd.setInt(4, userId);
                        upd.executeUpdate();
                    }
                    String gainText = gain > 0 ? "+1 Fuerza, -" + RP_GYM_ENERGY_COST + " Energía" : "-" + RP_GYM_ENERGY_COST + " Energía";
                    habbo.talk("*entrena fuerza en " + furniLabel + " (" + gainText + ")*", RoomChatMessageBubbles.getBubble(33));
                } else {
                    int gain = maxHp < 160 ? 2 : 0;
                    try (PreparedStatement upd = conn.prepareStatement(
                        "UPDATE rp_characters SET energy = GREATEST(0, energy - ?), hunger = GREATEST(0, hunger - ?), max_hp = LEAST(160, max_hp + ?), hp = LEAST(LEAST(160, max_hp + ?), hp + ?) WHERE user_id = ?"
                    )) {
                        upd.setInt(1, RP_GYM_ENERGY_COST);
                        upd.setInt(2, RP_GYM_ENERGY_COST);
                        upd.setInt(3, gain);
                        upd.setInt(4, gain);
                        upd.setInt(5, gain);
                        upd.setInt(6, userId);
                        upd.executeUpdate();
                    }
                    String gainText = gain > 0 ? "+2 Vida Máx, -" + RP_GYM_ENERGY_COST + " Energía" : "-" + RP_GYM_ENERGY_COST + " Energía";
                    habbo.talk("*entrena cardio en " + furniLabel + " (" + gainText + ")*", RoomChatMessageBubbles.getBubble(33));
                }
            } catch (Exception e) {
                LOGGER.warn("RP gym workout tick failed for user {}", userId, e);
            }
        });
    }

    @Override
    public void setRotation(int rotation) {
        super.setRotation(rotation);

        if (this.forceRotation() && this.roomUnitId != -1) {
            Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
            if (room != null) {
                RoomUnit roomUnit = this.getCurrentRoomUnit(room);

                if (roomUnit != null) {
                    roomUnit.setRotation(RoomUserRotation.fromValue(rotation));
                    room.updateRoomUnit(roomUnit);
                }
            }
        }
    }

    @Override
    public void onPickUp(Room room) {
        super.onPickUp(room);

        if (this.roomUnitId != -1) {
            this.setEffect(room, 0);
        }

        this.reset(room);
    }

    @Override
    public void onMove(Room room, RoomTile oldLocation, RoomTile newLocation) {
        super.onMove(room, oldLocation, newLocation);
        if (!oldLocation.equals(newLocation)) {
            this.setEffect(room, 0);
            this.reset(room);
        }
    }

    private void setEffect(Room room, int effectId) {
        if (this.roomUnitId == -1) return;

        room.giveEffect(this.getCurrentRoomUnit(room), effectId, -1);
    }

    private void reset(Room room) {
        this.roomUnitId = -1;
        this.startTime = 0;
        this.rpLastTrainTime = 0;
        this.setExtradata("0");
        if (room != null) {
            room.updateItem(this);
        }
    }

    private RoomUnit getCurrentRoomUnit(Room room) {
        Habbo habbo = room.getHabboByRoomUnitId(this.roomUnitId);
        if (habbo != null) {
            return habbo.getRoomUnit();
        } else {
            Bot bot = room.getBotByRoomUnitId(this.roomUnitId);
            if (bot != null) {
                return bot.getRoomUnit();
            }
        }

        return null;
    }
}
