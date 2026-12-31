package com.brandon3055.draconicevolution.common.utils;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Compatibility helpers for Minecraft 1.7.10 NBT compounds.
 */
public final class NBTTagCompoundHelper {

    private NBTTagCompoundHelper() {}

    /**
     * Returns the keys in a compound without relying on the newer getKeySet API.
     * The field names cover both the development and production mappings.
     */
    public static Iterable<?> getKeys(NBTTagCompound compound) {
        if (compound == null) return Collections.emptyList();
        try {
            Field field = ReflectionHelper.findField(NBTTagCompound.class, "tagMap", "field_74784_a");
            if (field == null) return Collections.emptyList();
            field.setAccessible(true);
            Object map = field.get(compound);
            if (map instanceof Map) return ((Map<?, ?>) map).keySet();
        } catch (Exception e) {
            LogHelper.warn("Unable to read NBT compound keys: " + e);
        }
        return Collections.emptyList();
    }
}
