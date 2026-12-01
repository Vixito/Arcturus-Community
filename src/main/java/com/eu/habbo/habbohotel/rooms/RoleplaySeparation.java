package com.eu.habbo.habbohotel.rooms;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.users.Habbo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Aislamiento total entre el hotel clásico (/client) y Habbten RP (/rp_client).
 *
 * - Una sesión es RP cuando su ticket SSO lleva el prefijo "rp-" (lo emite el CMS al abrir /rp_client).
 * - Una sala es RP cuando pertenece a la categoría "RolePlaying" o está registrada en `rp_city_locations`.
 * - Cada cliente solo ve y solo puede entrar a las salas de su propio mundo.
 * - Las sesiones RP no suman progreso al pase de batalla ni a los logros del hotel clásico.
 */
public final class RoleplaySeparation {
    private static final Logger LOGGER = LoggerFactory.getLogger(RoleplaySeparation.class);
    private static final long RP_ROOM_CACHE_MILLIS = 30_000L;
    private static final Object RP_ROOM_CACHE_LOCK = new Object();
    private static volatile Set<Integer> rpCityRoomIds = Collections.emptySet();
    private static volatile long rpRoomCacheLoadedAt;

    public static final String TICKET_PREFIX = "rp-";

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

    private static Set<Integer> getRpCityRoomIds() {
        long now = System.currentTimeMillis();
        if (now - rpRoomCacheLoadedAt >= RP_ROOM_CACHE_MILLIS) {
            synchronized (RP_ROOM_CACHE_LOCK) {
                if (now - rpRoomCacheLoadedAt >= RP_ROOM_CACHE_MILLIS) {
                    Set<Integer> roomIds = new HashSet<>();
                    try (Connection connection = Emulator.getDatabase().getDataSource().getConnection();
                         Statement statement = connection.createStatement();
                         ResultSet results = statement.executeQuery("SELECT room_id FROM rp_city_locations WHERE room_id > 0")) {
                        while (results.next()) {
                            roomIds.add(results.getInt("room_id"));
                        }
                        rpCityRoomIds = Collections.unmodifiableSet(roomIds);
                    } catch (SQLException e) {
                        LOGGER.warn("Could not refresh Habbten RP room IDs; retaining the last known set", e);
                    }
                    rpRoomCacheLoadedAt = now;
                }
            }
        }

        return rpCityRoomIds;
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
