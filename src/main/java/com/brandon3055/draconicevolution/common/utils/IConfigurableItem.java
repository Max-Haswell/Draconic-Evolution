package com.brandon3055.draconicevolution.common.utils;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * Created by Brandon on 29/12/2014.
 */
public interface IConfigurableItem {

    List<ItemConfigField> getFields(ItemStack stack, int slot);

    boolean hasProfiles();

    class ProfileHelper {

        public static NBTTagCompound getProfileCompound(ItemStack stack) {
            int profile = ItemNBTHelper.getInteger(stack, "ConfigProfile", 0);
            NBTTagCompound stackCompound = ItemNBTHelper.getCompound(stack);
            NBTTagList profileList = stackCompound.getTagList("ConfigProfiles", 10);
            int listType = profileList.func_150303_d();
            if (listType != 0 && listType != 10) profileList = new NBTTagList();
            while (profileList.tagCount() < 5) profileList.appendTag(new NBTTagCompound());
            stackCompound.setTag("ConfigProfiles", profileList);

            if (profile < 0 || profile >= profileList.tagCount()) {
                profile = 0;
                ItemNBTHelper.setInteger(stack, "ConfigProfile", profile);
            }
            return profileList.getCompoundTagAt(profile);
        }

        public static void setBoolean(ItemStack stack, String tag, boolean b) {
            getProfileCompound(stack).setBoolean(tag, b);
        }

        public static void setShort(ItemStack stack, String tag, short s) {
            getProfileCompound(stack).setShort(tag, s);
        }

        public static void setInteger(ItemStack stack, String tag, int i) {
            getProfileCompound(stack).setInteger(tag, i);
        }

        public static void setFloat(ItemStack stack, String tag, float f) {
            getProfileCompound(stack).setFloat(tag, f);
        }

        public static void setString(ItemStack stack, String tag, String s) {
            getProfileCompound(stack).setString(tag, s == null ? "" : s);
        }

        public static boolean getBoolean(ItemStack stack, String tag, boolean defaultExpected) {
            return getProfileCompound(stack).hasKey(tag) ? getProfileCompound(stack).getBoolean(tag) : defaultExpected;
        }

        public static short getShort(ItemStack stack, String tag, short defaultExpected) {
            return getProfileCompound(stack).hasKey(tag) ? getProfileCompound(stack).getShort(tag) : defaultExpected;
        }

        public static int getInteger(ItemStack stack, String tag, int defaultExpected) {
            return getProfileCompound(stack).hasKey(tag) ? getProfileCompound(stack).getInteger(tag) : defaultExpected;
        }

        public static float getFloat(ItemStack stack, String tag, float defaultExpected) {
            return getProfileCompound(stack).hasKey(tag) ? getProfileCompound(stack).getFloat(tag) : defaultExpected;
        }

        public static double getDouble(ItemStack stack, String tag, double defaultExpected) {
            return getProfileCompound(stack).hasKey(tag) ? getProfileCompound(stack).getDouble(tag) : defaultExpected;
        }

        public static String getString(ItemStack stack, String tag, String defaultExpected) {
            return getProfileCompound(stack).hasKey(tag) ? getProfileCompound(stack).getString(tag) : defaultExpected;
        }
    }
}
