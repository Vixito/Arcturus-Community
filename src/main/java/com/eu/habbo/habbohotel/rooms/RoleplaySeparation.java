package com.eu.habbo.habbohotel.rooms;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.users.Habbo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Aislamiento total entre el hotel clásico (/client) y Habbten RP (/rp_client),
 * junto con utilidades compartidas de estado físico del personaje RP (energía, descanso, arresto).
 */
public final class RoleplaySeparation {
    private static final Logger LOGGER = LoggerFactory.getLogger(RoleplaySeparation.class);
    private static final long RP_ROOM_CACHE_MILLIS = 30_000L;
    private static final Object RP_ROOM_CACHE_LOCK = new Object();
    private static volatile Set<Integer> rpCityRoomIds = Collections.emptySet();
    private static volatile Map<String, Integer> rpCitySlugToRoom = Collections.emptyMap();
    private static volatile long rpRoomCacheLoadedAt;

    private static final ConcurrentHashMap<Integer, Long> RP_REST_LAST_TICK = new ConcurrentHashMap<>();
    private static final long REST_LAY_INTERVAL_MS = 6_000L;
    private static final long REST_SIT_INTERVAL_MS = 8_000L;

    public static final String TICKET_PREFIX = "rp-";

    public static final class RpCharState {
        public final int energy;
        public final int maxEnergy;
        public final int hp;
        public final int maxHp;
        public final String activeVehicle;
        public final long jailedUntil;
        public final long hospitalizedUntil;
        public final int cuffedBy;
        public final int homeRoomId;

        public RpCharState(int energy, int maxEnergy, int hp, int maxHp, String activeVehicle,
                           long jailedUntil, long hospitalizedUntil, int cuffedBy, int homeRoomId) {
            this.energy = energy;
            this.maxEnergy = Math.max(1, maxEnergy);
            this.hp = hp;
            this.maxHp = Math.max(1, maxHp);
            this.activeVehicle = activeVehicle != null ? activeVehicle.trim() : "";
            this.jailedUntil = jailedUntil;
            this.hospitalizedUntil = hospitalizedUntil;
            this.cuffedBy = cuffedBy;
            this.homeRoomId = homeRoomId;
        }

        public boolean isJailed() {
            return this.jailedUntil > (System.currentTimeMillis() / 1000L);
        }

        public boolean isHospitalized() {
            return this.hospitalizedUntil > (System.currentTimeMillis() / 1000L);
        }

        public boolean isCuffed() {
            return this.cuffedBy > 0;
        }

        public boolean hasVehicle() {
            return !this.activeVehicle.isEmpty();
        }
    }

    private RoleplaySeparation() {
    }

    public static int roomCategoryId() {
        return Emulator.getConfig().getInt("rp.room.category", 14);
    }

    public static boolean isRpTicket(String sso) {
        return sso != null && sso.startsWith(TICKET_PREFIX);
    }

    public static boolean isRpSession(Habbo habbo) {
        return habbo != null && habbo.isRoleplaySession();
    }

    public static boolean isRpCategory(int categoryId) {
        return categoryId == roomCategoryId();
    }

    public static boolean isRpRoom(Room room) {
        return room != null && (isRpCategory(room.getCategory()) || getRpCityRoomIds().contains(room.getId()));
    }

    public static int getCityRoomId(String slug) {
        getRpCityRoomIds();
        Integer rid = rpCitySlugToRoom.get(slug);
        return rid != null ? rid : 0;
    }

    private static Set<Integer> getRpCityRoomIds() {
        long now = System.currentTimeMillis();
        if (now - rpRoomCacheLoadedAt >= RP_ROOM_CACHE_MILLIS) {
            synchronized (RP_ROOM_CACHE_LOCK) {
                if (now - rpRoomCacheLoadedAt >= RP_ROOM_CACHE_MILLIS) {
                    Set<Integer> roomIds = new HashSet<>();
                    Map<String, Integer> slugMap = new HashMap<>();
                    try (Connection connection = Emulator.getDatabase().getDataSource().getConnection();
                         Statement statement = connection.createStatement();
                         ResultSet results = statement.executeQuery("SELECT slug, room_id FROM rp_city_locations WHERE room_id > 0")) {
                        while (results.next()) {
                            int rid = results.getInt("room_id");
                            String slug = results.getString("slug");
                            roomIds.add(rid);
                            if (slug != null && !slug.isEmpty()) {
                                slugMap.put(slug, rid);
                            }
                        }
                        rpCityRoomIds = Collections.unmodifiableSet(roomIds);
                        rpCitySlugToRoom = Collections.unmodifiableMap(slugMap);
                    } catch (SQLException e) {
                        LOGGER.warn("Could not refresh Habbten RP room IDs; retaining the last known set", e);
                    }
                    rpRoomCacheLoadedAt = now;
                }
            }
        }

        return rpCityRoomIds;
    }

    public static RpCharState getCharacterState(int userId) {
        if (userId <= 0) return null;
        try (Connection conn = Emulator.getDatabase().getDataSource().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT energy, max_energy, hp, max_hp, active_vehicle, jailed_until, hospitalized_until, cuffed_by, home_room_id FROM rp_characters WHERE user_id = ? LIMIT 1"
             )) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                return new RpCharState(
                    rs.getInt("energy"),
                    rs.getInt("max_energy"),
                    rs.getInt("hp"),
                    rs.getInt("max_hp"),
                    rs.getString("active_vehicle"),
                    rs.getLong("jailed_until"),
                    rs.getLong("hospitalized_until"),
                    rs.getInt("cuffed_by"),
                    rs.getInt("home_room_id")
                );
            }
        } catch (SQLException e) {
            LOGGER.warn("Failed to fetch RP character state for user {}", userId, e);
            return null;
        }
    }

    /**
     * Recuperación realista de energía/vida al descansar acostado en una cama (LAY) o sentado en una silla/sofá (SIT).
     */
    public static void processRestTick(final Habbo habbo, final boolean isLaying) {
        if (habbo == null || !habbo.isRoleplaySession() || !habbo.isOnline()) return;
        final int userId = habbo.getHabboInfo().getId();
        final long nowMs = System.currentTimeMillis();
        final long interval = isLaying ? REST_LAY_INTERVAL_MS : REST_SIT_INTERVAL_MS;
        Long prev = RP_REST_LAST_TICK.get(userId);
        if (prev != null && (nowMs - prev) < interval) {
            return;
        }
        RP_REST_LAST_TICK.put(userId, nowMs);

        Emulator.getThreading().run(() -> {
            if (!habbo.isOnline() || habbo.getRoomUnit() == null || habbo.getRoomUnit().isWalking()) return;
            if (isLaying && !habbo.getRoomUnit().hasStatus(RoomUnitStatus.LAY)) return;
            if (!isLaying && !habbo.getRoomUnit().hasStatus(RoomUnitStatus.SIT)) return;

            RpCharState st = getCharacterState(userId);
            if (st == null || st.isCuffed()) return;

            boolean needsEnergy = st.energy < st.maxEnergy;
            boolean needsHp = isLaying && st.hp < st.maxHp;
            if (!needsEnergy && !needsHp) return;

            int energyGain = needsEnergy ? Math.min(isLaying ? 8 : 4, st.maxEnergy - st.energy) : 0;
            int hpGain = needsHp ? Math.min(4, st.maxHp - st.hp) : 0;
            if (energyGain <= 0 && hpGain <= 0) return;

            try (Connection conn = Emulator.getDatabase().getDataSource().getConnection();
                 PreparedStatement upd = conn.prepareStatement(
                     "UPDATE rp_characters SET energy = LEAST(max_energy, energy + ?), hunger = LEAST(100, hunger + ?), hp = LEAST(max_hp, hp + ?) WHERE user_id = ?"
                 )) {
                upd.setInt(1, energyGain);
                upd.setInt(2, energyGain);
                upd.setInt(3, hpGain);
                upd.setInt(4, userId);
                upd.executeUpdate();
            } catch (SQLException e) {
                LOGGER.warn("Failed to apply RP rest tick for user {}", userId, e);
                return;
            }

            if (habbo.isOnline()) {
                int newEnergy = st.energy + energyGain;
                int newHp = st.hp + hpGain;
                if (newEnergy >= st.maxEnergy && (!isLaying || newHp >= st.maxHp)) {
                    habbo.whisper(isLaying ? "Has recuperado toda tu energía y salud descansando." : "Has recuperado toda tu energía descansando.", RoomChatMessageBubbles.getBubble(33));
                } else {
                    StringBuilder gainText = new StringBuilder();
                    if (energyGain > 0) gainText.append("+").append(energyGain).append(" Energía");
                    if (hpGain > 0) {
                        if (gainText.length() > 0) gainText.append(", ");
                        gainText.append("+").append(hpGain).append(" Vida");
                    }
                    habbo.whisper((isLaying ? "Descansando en la cama (" : "Descansando sentado (") + gainText + ").", RoomChatMessageBubbles.getBubble(33));
                }
            }
        });
    }

    /** true si el cliente de `habbo` puede ver/entrar a `room`. */
    public static boolean canAccess(Habbo habbo, Room room) {
        if (habbo == null || room == null) return true;
        return isRpSession(habbo) == isRpRoom(room);
    }

    public static String deniedMessage(Habbo habbo) {
        return isRpSession(habbo)
                ? "Esa sala pertenece al hotel clásico de Habbten. Entra desde el cliente original para visitarla."
                : "Esa sala pertenece a Habbten RP. Solo se puede visitar desde el cliente RP.";
    }
}
