package com.brandon3055.draconicevolution.common.tileentities.energynet;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Common data describing one end of an energy link.
 *
 * <p>
 * Client particle objects are deliberately kept out of this class. The energy flow is common state and can therefore be
 * serialized on both sides.
 */
public class LinkedEnergyDevice {

    /**
     * Energy Flow to this device (range: 0D - 100D)
     */
    public double energyFlow = 0;

    public double lastTickEnergyFlow = 0;
    public int xCoord;
    public int yCoord;
    public int zCoord;

    public LinkedEnergyDevice() {}

    public LinkedEnergyDevice(int xCoord, int yCoord, int zCoord) {
        this.xCoord = xCoord;
        this.yCoord = yCoord;
        this.zCoord = zCoord;
    }

    public TileEntity getTile(World world) {
        return world.getTileEntity(xCoord, yCoord, zCoord);
    }

    public IRemoteEnergyHandler getEnergyTile(World world) {
        return getTile(world) instanceof IRemoteEnergyHandler ? (IRemoteEnergyHandler) getTile(world) : null;
    }

    public LinkedEnergyDevice writeToNBT(NBTTagCompound compound, String key) {
        compound.setInteger("X_" + key, xCoord);
        compound.setInteger("Y_" + key, yCoord);
        compound.setInteger("Z_" + key, zCoord);
        compound.setDouble("Flow_" + key, energyFlow);
        return this;
    }

    public LinkedEnergyDevice readFromNBT(NBTTagCompound compound, String key) {
        xCoord = compound.getInteger("X_" + key);
        yCoord = compound.getInteger("Y_" + key);
        zCoord = compound.getInteger("Z_" + key);

        String flowKey = "Flow_" + key;
        energyFlow = readFlow(compound, compound.hasKey(flowKey) ? flowKey : "Flow" + key);
        energyFlow = Math.max(0, Math.min(100, energyFlow));
        return this;
    }

    private static double readFlow(NBTTagCompound compound, String key) {
        NBTBase tag = compound.getTag(key);
        if (tag instanceof NBTTagShort) return compound.getShort(key);
        if (tag instanceof NBTTagInt) return compound.getInteger(key);
        if (tag instanceof NBTTagDouble || tag instanceof NBTTagFloat) return compound.getDouble(key);
        return 0;
    }

    @Override
    public String toString() {
        return "[x: " + xCoord + " y: " + yCoord + " z: " + zCoord + "]";
    }

    public boolean isValid(World world) {
        return getEnergyTile(world) != null;
    }
}
