package com.eu.habbo.habbohotel.rooms;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.users.Habbo;

/**
 * Aislamiento total entre el hotel clásico (/client) y Habbten RP (/rp_client).
 *
 * - Una sesión es RP cuando su ticket SSO lleva el prefijo "rp-" (lo emite el CMS al abrir /rp_client).
 * - Una sala es RP cuando pertenece a la categoría "RolePlaying" (config `rp.room.category`, por defecto 14).
 * - Cada cliente solo ve y solo puede entrar a las salas de su propio mundo.
 * - Las sesiones RP no suman progreso al pase de batalla ni a los logros del hotel clásico.
 */
public final class RoleplaySeparation {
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
        return room != null && isRpCategory(room.getCategory());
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
