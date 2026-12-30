package com.brandon3055.draconicevolution.common.utils;

import net.minecraft.nbt.NBTTagCompound;

import cofh.api.energy.IEnergyStorage;

/**
 * Reference implementation of {@link cofh.api.energy.IEnergyStorage}. Use/extend this or implement your own.
 *
 * @author King Lemming
 */
public class EnergyStorage implements IEnergyStorage {

    protected int energy;
    protected int capacity;
    protected int maxReceive;
    protected int maxExtract;

    public EnergyStorage(int capacity) {

        this(capacity, capacity, capacity);
    }

    public EnergyStorage(int capacity, int maxTransfer) {

        this(capacity, maxTransfer, maxTransfer);
    }

    public EnergyStorage(int capacity, int maxReceive, int maxExtract) {

        this.capacity = Math.max(0, capacity);
        this.maxReceive = Math.max(0, maxReceive);
        this.maxExtract = Math.max(0, maxExtract);
    }

    public EnergyStorage readFromNBT(NBTTagCompound nbt) {

        this.energy = nbt.getInteger("EnergyHelper");

        if (energy > capacity) {
            energy = capacity;
        } else if (energy < 0) {
            energy = 0;
        }
        return this;
    }

    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {

        if (energy < 0) {
            energy = 0;
        }
        nbt.setInteger("EnergyHelper", energy);
        return nbt;
    }

    public void setCapacity(int capacity) {

        this.capacity = Math.max(0, capacity);

        if (energy > this.capacity) {
            energy = this.capacity;
        } else if (energy < 0) {
            energy = 0;
        }
    }

    public void setMaxReceive(int maxReceive) {

        this.maxReceive = Math.max(0, maxReceive);
    }

    public void setMaxExtract(int maxExtract) {

        this.maxExtract = Math.max(0, maxExtract);
    }

    public int getMaxReceive() {

        return maxReceive;
    }

    public int getMaxExtract() {

        return maxExtract;
    }

    /**
     * This function is included to allow for server -> client sync. Do not call this externally to the containing Tile
     * Entity, as not all IEnergyHandlers are guaranteed to have it.
     *
     * @param energy
     */
    public void setEnergyStored(int energy) {

        this.energy = energy;

        if (this.energy > capacity) {
            this.energy = capacity;
        } else if (this.energy < 0) {
            this.energy = 0;
        }
    }

    /**
     * This function is included to allow the containing tile to directly and efficiently modify the energy contained in
     * the EnergyStorage. Do not rely on this externally, as not all IEnergyHandlers are guaranteed to have it.
     *
     * @param energy
     */
    public void modifyEnergyStored(int energy) {

        this.energy += energy;

        if (this.energy > capacity) {
            this.energy = capacity;
        } else if (this.energy < 0) {
            this.energy = 0;
        }
    }

    /* IEnergyStorage */
    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {

        if (maxReceive <= 0) return 0;
        int energyReceived = Math.max(0, Math.min(capacity - energy, Math.min(this.maxReceive, maxReceive)));

        if (!simulate) {
            energy += energyReceived;
        }
        return energyReceived;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {

        if (maxExtract <= 0) return 0;
        int energyExtracted = Math.max(0, Math.min(energy, Math.min(this.maxExtract, maxExtract)));

        if (!simulate) {
            energy -= energyExtracted;
        }
        return energyExtracted;
    }

    @Override
    public int getEnergyStored() {

        return energy;
    }

    @Override
    public int getMaxEnergyStored() {

        return capacity;
    }

    /* Added By Brandon3055 24/07/2014 */

    public EnergyStorage readFromNBT(NBTTagCompound nbt, String tag) {

        this.energy = nbt.getInteger(tag);

        if (energy > capacity) {
            energy = capacity;
        } else if (energy < 0) {
            energy = 0;
        }
        return this;
    }

    public NBTTagCompound writeToNBT(NBTTagCompound nbt, String tag) {

        if (energy < 0) {
            energy = 0;
        }
        nbt.setInteger(tag, energy);
        return nbt;
    }
}
