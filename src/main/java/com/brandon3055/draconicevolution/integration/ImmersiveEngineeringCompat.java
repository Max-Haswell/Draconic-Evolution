package com.brandon3055.draconicevolution.integration;

import java.lang.reflect.Method;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.oredict.OreDictionary;

import com.brandon3055.draconicevolution.common.ModItems;
import com.brandon3055.draconicevolution.common.utils.LogHelper;

import cpw.mods.fml.common.Loader;

/**
 * Optional Arc Furnace recipes for Draconic Evolution tools and armor.
 *
 * <p>
 * Immersive Engineering's automatic recycling profiler cannot follow every crafting chain, in particular chains which
 * consume another tool or armor piece. Explicit recipes provide a fallback without changing any of DE's crafting
 * recipes. Only metal ingredients used directly by a crafting recipe are returned; vanilla equipment and DE cores are
 * not duplicated.
 */
public final class ImmersiveEngineeringCompat {

    private static final String ARC_FURNACE_RECIPE_CLASS = "blusunrize.immersiveengineering.api.crafting.ArcFurnaceRecipe";
    private static final int RECYCLING_TIME = 100;
    private static final int RECYCLING_ENERGY = 512;

    private static boolean initialized;

    private ImmersiveEngineeringCompat() {}

    public static void init() {
        if (initialized || !Loader.isModLoaded("ImmersiveEngineering")) return;

        try {
            Class<?> recipeClass = Class.forName(ARC_FURNACE_RECIPE_CLASS);
            Method addRecipe = recipeClass.getMethod(
                    "addRecipe",
                    ItemStack.class,
                    Object.class,
                    ItemStack.class,
                    int.class,
                    int.class,
                    Object[].class);
            initialized = true;
            registerRecipes(addRecipe);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogHelper.error("Could not initialize Arc Furnace recycling integration: " + e);
        }
    }

    private static void registerRecipes(Method addRecipe) {
        registerWyvernTool(addRecipe, ModItems.wyvernPickaxe);
        registerWyvernTool(addRecipe, ModItems.wyvernShovel);
        registerWyvernTool(addRecipe, ModItems.wyvernSword);
        registerWyvernTool(addRecipe, ModItems.wyvernBow);

        registerWyvernArmor(addRecipe, ModItems.wyvernHelm);
        registerWyvernArmor(addRecipe, ModItems.wyvernChest);
        registerWyvernArmor(addRecipe, ModItems.wyvernLeggs);
        registerWyvernArmor(addRecipe, ModItems.wyvernBoots);

        registerDraconicTool(addRecipe, ModItems.draconicPickaxe);
        registerDraconicTool(addRecipe, ModItems.draconicShovel);
        registerDraconicTool(addRecipe, ModItems.draconicAxe);
        registerDraconicTool(addRecipe, ModItems.draconicHoe);
        registerDraconicTool(addRecipe, ModItems.draconicSword);
        registerDraconicTool(addRecipe, ModItems.draconicBow);

        registerDraconicArmor(addRecipe, ModItems.draconicHelm);
        registerDraconicArmor(addRecipe, ModItems.draconicChest);
        registerDraconicArmor(addRecipe, ModItems.draconicLeggs);
        registerDraconicArmor(addRecipe, ModItems.draconicBoots);

        // The staff recipe directly uses five awakened ingots.
        register(addRecipe, ModItems.draconicDestructionStaff, ModItems.draconicIngot, 5);
    }

    private static void registerWyvernTool(Method addRecipe, Item item) {
        // Two draconium ingots are used directly by each Wyvern tool/weapon recipe.
        register(addRecipe, item, ModItems.draconiumIngot, 2);
    }

    private static void registerWyvernArmor(Method addRecipe, Item item) {
        // Six draconium ingots are used directly by each Wyvern armor recipe.
        register(addRecipe, item, ModItems.draconiumIngot, 6);
    }

    private static void registerDraconicTool(Method addRecipe, Item item) {
        // Two awakened ingots are used directly by each Draconic tool/weapon recipe.
        register(addRecipe, item, ModItems.draconicIngot, 2);
    }

    private static void registerDraconicArmor(Method addRecipe, Item item) {
        // Six awakened ingots are used directly by each Draconic armor recipe.
        register(addRecipe, item, ModItems.draconicIngot, 6);
    }

    private static boolean hasCraftingRecipe(Item item) {
        for (Object recipeObject : CraftingManager.getInstance().getRecipeList()) {
            if (!(recipeObject instanceof IRecipe)) continue;
            ItemStack output = ((IRecipe) recipeObject).getRecipeOutput();
            if (output != null && output.getItem() == item) return true;
        }
        return false;
    }

    private static void register(Method addRecipe, Item input, Item output, int outputCount) {
        if (input == null || output == null
                || !ModItems.isEnabled(input)
                || !ModItems.isEnabled(output)
                || !hasCraftingRecipe(input))
            return;

        // DE tools and armor use energy/NBT instead of durability. A wildcard
        // input also makes the recipe usable for any metadata variant.
        ItemStack inputStack = new ItemStack(input, 1, OreDictionary.WILDCARD_VALUE);
        ItemStack outputStack = new ItemStack(output, outputCount);

        // Leave the special type unset: IE removes its generated "Recycling"
        // recipes when it profiles again, but must not remove these explicit ones.
        try {
            addRecipe.invoke(
                    null,
                    new Object[] { outputStack, inputStack, null, RECYCLING_TIME, RECYCLING_ENERGY, new Object[0] });
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogHelper.error("Could not add Arc Furnace recycling recipe for " + input.getUnlocalizedName() + ": " + e);
        }
    }
}
