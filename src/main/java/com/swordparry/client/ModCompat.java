package com.swordparry.client;

import net.minecraftforge.fml.ModList;

/** Deteccion de mods compatibles (se resuelve una sola vez). */
public final class ModCompat {
    private static Boolean firstPersonModel;

    private ModCompat() {}

    /** First Person Model (tr7zw) dibuja el cuerpo completo en primera persona. */
    public static boolean firstPersonModel() {
        if (firstPersonModel == null) {
            ModList list = ModList.get();
            firstPersonModel = list != null && (list.isLoaded("firstperson") || list.isLoaded("firstpersonmodel"));
        }
        return firstPersonModel;
    }
}
