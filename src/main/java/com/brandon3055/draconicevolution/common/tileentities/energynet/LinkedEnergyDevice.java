package com.brandon3055.draconicevolution.common.tileentities.energynet;

import net.minecraft.nbt.NBTTagCompound;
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
        compound.setShort("Flow_" + key, (short) energyFlow);
        return this;
    }

    public LinkedEnergyDevice readFromNBT(NBTTagCompound compound, String key) {
        xCoord = compound.getInteger("X_" + key);
        yCoord = compound.getInteger("Y_" + key);
        zCoord = compound.getInteger("Z_" + key);

        String flowKey = "Flow_" + key;
        if (compound.hasKey(flowKey)) {
            energyFlow = compound.getShort(flowKey);
        } else {
            // Accept the legacy unseparated key; a missing key reads as zero.
            energyFlow = compound.getShort("Flow" + key);
        }
        return this;
    }

    @Override
    public String toString() {
        return "[x: " + xCoord + " y: " + yCoord + " z: " + zCoord + "]";
    }

    public boolean isValid(World world) {
        return getEnergyTile(world) != null;
    }
}
