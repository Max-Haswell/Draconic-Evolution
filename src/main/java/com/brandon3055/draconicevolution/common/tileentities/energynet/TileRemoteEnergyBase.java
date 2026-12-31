package com.brandon3055.draconicevolution.common.tileentities.energynet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;

import com.brandon3055.draconicevolution.DraconicEvolution;
import com.brandon3055.draconicevolution.common.ModItems;
import com.brandon3055.draconicevolution.common.handler.BalanceConfigHandler;
import com.brandon3055.draconicevolution.common.items.tools.Wrench;
import com.brandon3055.draconicevolution.common.lib.References;
import com.brandon3055.draconicevolution.common.tileentities.TileObjectSync;
import com.brandon3055.draconicevolution.common.utils.DataUtils;
import com.brandon3055.draconicevolution.common.utils.EnergyStorage;
import com.brandon3055.draconicevolution.common.utils.ItemNBTHelper;
import com.brandon3055.draconicevolution.common.utils.LogHelper;
import com.brandon3055.draconicevolution.common.utils.NBTTagCompoundHelper;
import com.brandon3055.draconicevolution.common.utils.Utils;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Created by Brandon on 10/02/2015.
 */
public abstract class TileRemoteEnergyBase extends TileObjectSync implements IRemoteEnergyHandler { // todo optimize
                                                                                                    // (add cutoff,
                                                                                                    // explore possible
                                                                                                    // cach
                                                                                                    // optimization)

    /**
     * The tier of the relay (0-1)
     */
    protected int powerTier;

    protected EnergyStorage storage = new EnergyStorage(0);
    public List<LinkedEnergyDevice> linkedDevices = new ArrayList<LinkedEnergyDevice>();
    protected int lastTickEnergy;
    private int tick = 0;

    public byte inView = 0;

    public void updateStorage() {
        storage.setCapacity(getCap());
        storage.setMaxExtract(getExt());
        storage.setMaxReceive(getRec());
    }

    public abstract int getCap();

    public abstract int getRec();

    public abstract int getExt();

    @Override
    public void updateEntity() {
        tick++;
        updateLinkedDevices();
        if (linkedDevices.size() == 0) {
            detectAndSendChanges(-1);
        }
        if (worldObj.isRemote && inView > 0) {
            --inView;
        }
    }

    // **********Distribution Logic**********

    private void updateLinkedDevices() {
        Iterator<LinkedEnergyDevice> iterator = linkedDevices.iterator();
        while (iterator.hasNext()) {
            LinkedEnergyDevice device = iterator.next();
            if (!device.isValid(worldObj)) {
                if (worldObj.getChunkFromBlockCoords(device.xCoord, device.zCoord).isChunkLoaded) iterator.remove();
                continue;
            }

            IRemoteEnergyHandler remoteTile = device.getEnergyTile(worldObj);
            if (remoteTile == null || remoteTile.getStorage() == null) continue;

            if (worldObj.isRemote) {
                int rType = 0;
                if (this instanceof TileEnergyRelay || this instanceof TileWirelessEnergyTransceiver) {
                    if (remoteTile instanceof TileEnergyTransceiver) rType = 2;
                    else rType = 3;
                } else if (this instanceof TileEnergyTransceiver) {
                    if (remoteTile instanceof TileEnergyRelay || remoteTile instanceof TileWirelessEnergyTransceiver)
                        rType = 1;
                    else rType = 0;
                }
                updateBeam(device, remoteTile, rType);
            } else {
                EnergyStorage remoteStorage = remoteTile.getStorage();
                double difference = getCapacity() - remoteTile.getCapacity();
                double energyToEqual = Math
                        .round(difference / 100D * (double) remoteStorage.getMaxEnergyStored() / 2.01D);
                double remoteFree = Math
                        .max(0, (double) remoteStorage.getMaxEnergyStored() - remoteStorage.getEnergyStored());
                double maxFlow = Math
                        .max(0, Math.min(energyToEqual, Math.min((double) storage.getMaxExtract(), remoteFree)));

                double flowPercent = getFlow(getCapacity(), remoteTile.getCapacity());
                int flow = (int) (flowPercent / 100D * maxFlow);
                int transferred = storage
                        .extractEnergy(remoteStorage.receiveEnergy(storage.extractEnergy(flow, true), false), false);

                device.energyFlow = maxFlow > 0 ? Math.max(0, Math.min(100D, transferred / maxFlow * 100D)) : 0;

                detectAndSendChanges(linkedDevices.indexOf(device));
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private void updateBeam(LinkedEnergyDevice device, IRemoteEnergyHandler remoteTile, int rType) {
        DraconicEvolution.clientProxy().linkedEnergyBeam(
                worldObj,
                getBeamX(),
                getBeamY(),
                getBeamZ(),
                remoteTile.getBeamX(),
                remoteTile.getBeamY(),
                remoteTile.getBeamZ(),
                (int) device.energyFlow,
                getPowerTier() == 1,
                device,
                true,
                rType);
    }

    protected void detectAndSendChanges(int index) {
        if (worldObj.isRemote) return;

        boolean forceSend = (tick + xCoord + yCoord + zCoord) % 100 == 0;

        if ((tick + xCoord + yCoord + zCoord) % 20 == 0 || forceSend) {
            if (index >= 0 && (linkedDevices.get(index).energyFlow != linkedDevices.get(index).lastTickEnergyFlow
                    || forceSend)) {
                sendObjectToClient(
                        References.INT_PAIR_ID,
                        0,
                        new DataUtils.IntPair(index, (int) linkedDevices.get(index).energyFlow));
                linkedDevices.get(index).lastTickEnergyFlow = linkedDevices.get(index).energyFlow;
            }

            if (storage.getEnergyStored() != lastTickEnergy || forceSend)
                sendObjectToClient(References.INT_ID, 1, storage.getEnergyStored());
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void receiveObjectFromServer(int index, Object object) {
        if (index == 0 && object instanceof DataUtils.IntPair) {
            int deviceIndex = ((DataUtils.IntPair) object).i1;
            if (deviceIndex >= 0 && deviceIndex < linkedDevices.size()) {
                linkedDevices.get(deviceIndex).energyFlow = ((DataUtils.IntPair) object).i2;
            }
        } else if (index == 1 && object instanceof Integer) {
            storage.setEnergyStored((Integer) object);
        }
    }

    @Override
    public double getCapacity() {
        int capacity = storage.getMaxEnergyStored();
        return capacity > 0 ? ((double) storage.getEnergyStored() / (double) capacity) * 100D : 0;
    }

    /**
     * Calculates the energy flow based on the local buffer and the remote buffer return double between 0 to 100
     */
    public double getFlow(double localCap, double remoteCap) {
        return Math.max(0, Math.min(100, (localCap - remoteCap) * 10D /* Flow Multiplier */));
    }

    public int getPowerTier() {
        return powerTier;
    }

    public void onBlockActivated(EntityPlayer player) {
        ItemStack wrench = player.getHeldItem();

        if (worldObj.isRemote && wrench != null && wrench.getItem() == Items.stick) {
            for (LinkedEnergyDevice ld : linkedDevices) {
                LogHelper.info(ld.energyFlow);
            }
        }

        if (wrench == null || wrench.getItem() != ModItems.wrench) return;
        String mode = Wrench.getMode(wrench);
        NBTTagCompound linkDat = null;
        if (wrench.hasTagCompound() && wrench.getTagCompound().hasKey("LinkData"))
            linkDat = wrench.getTagCompound().getCompoundTag("LinkData");

        if (mode.equals(Wrench.BIND_MODE)) {
            if (linkDat != null && linkDat.hasKey("Bound") && linkDat.getBoolean("Bound")) {
                // LogHelper.info("Bind");
                handleBinding(
                        player,
                        linkDat.getInteger("XCoord"),
                        linkDat.getInteger("YCoord"),
                        linkDat.getInteger("ZCoord"),
                        true);
                linkDat.setBoolean("Bound", false);
            } else {
                // LogHelper.info("Bind2");
                linkDat = new NBTTagCompound();
                linkDat.setInteger("XCoord", xCoord);
                linkDat.setInteger("YCoord", yCoord);
                linkDat.setInteger("ZCoord", zCoord);
                linkDat.setBoolean("Bound", true);
                ItemNBTHelper.getCompound(wrench).setTag("LinkData", linkDat);
                if (worldObj.isRemote)
                    player.addChatComponentMessage(new ChatComponentTranslation("msg.de.posSaved.txt"));
            }
        } else if (mode.equals(Wrench.UNBIND_MODE)) {
            if (linkDat != null && linkDat.hasKey("Bound") && linkDat.getBoolean("Bound")) {
                Iterator<LinkedEnergyDevice> iterator = linkedDevices.iterator();
                while (iterator.hasNext()) {
                    LinkedEnergyDevice ld = iterator.next();
                    if (ld.xCoord == linkDat.getInteger("XCoord") && ld.yCoord == linkDat.getInteger("YCoord")
                            && ld.zCoord == linkDat.getInteger("ZCoord")) {

                        if (ld.getTile(worldObj) instanceof TileRemoteEnergyBase) {
                            removeRemoteLink((TileRemoteEnergyBase) ld.getTile(worldObj));
                        } else {
                            LogHelper.error(
                                    "TileRemoteEnergyBase - UNBIND - Remote tile invalid (This should be reported)");
                        }

                        iterator.remove();
                        break;
                    }
                }

                linkDat.setBoolean("Bound", false);
            } else {
                linkDat = new NBTTagCompound();
                linkDat.setInteger("XCoord", xCoord);
                linkDat.setInteger("YCoord", yCoord);
                linkDat.setInteger("ZCoord", zCoord);
                linkDat.setBoolean("Bound", true);
                ItemNBTHelper.getCompound(wrench).setTag("LinkData", linkDat);
                if (worldObj.isRemote)
                    player.addChatComponentMessage(new ChatComponentTranslation("msg.de.posSaved.txt"));
            }
        } else if (mode.equals(Wrench.CLEAR_BINDINGS)) {
            if (this instanceof TileWirelessEnergyTransceiver)
                ((TileWirelessEnergyTransceiver) this).receiverList.clear();

            Iterator<LinkedEnergyDevice> iterator = linkedDevices.iterator();
            while (iterator.hasNext()) {
                LinkedEnergyDevice ld = iterator.next();
                if (ld.getTile(worldObj) instanceof TileRemoteEnergyBase) {
                    removeRemoteLink((TileRemoteEnergyBase) ld.getTile(worldObj));
                } else {
                    LogHelper.error("TileRemoteEnergyBase - UNBIND - Remote tile invalid (This should be reported)");
                }
            }

            linkedDevices.clear();
        } else {
            handleOther(player, wrench);
        }
    }

    @Override
    public boolean handleBinding(EntityPlayer player, int x, int y, int z, boolean callOther) {
        int range = powerTier == 0 ? BalanceConfigHandler.energyDeviceBasicLinkingRange
                : BalanceConfigHandler.energyDeviceAdvancedLinkingRange;
        IRemoteEnergyHandler tile = worldObj.getTileEntity(x, y, z) instanceof IRemoteEnergyHandler
                ? (IRemoteEnergyHandler) worldObj.getTileEntity(x, y, z)
                : null;

        if (tile == null || (x == xCoord && y == yCoord && z == zCoord)) {
            if (worldObj.isRemote)
                player.addChatComponentMessage(new ChatComponentTranslation("msg.de.invalidTile.txt"));
            return false;
        } else if (Utils.getDistanceAtoB(xCoord, yCoord, zCoord, x, y, z) > range) {
            if (worldObj.isRemote)
                player.addChatComponentMessage(new ChatComponentTranslation("msg.de.outOfRange.txt"));
            return false;
        }

        // Binding an existing link is idempotent, even when the connection list is full.
        for (LinkedEnergyDevice ld : linkedDevices) {
            if (ld.xCoord == x && ld.yCoord == y && ld.zCoord == z) return true;
        }

        if (linkedDevices.size() >= getMaxConnections()) {
            if (worldObj.isRemote)
                player.addChatComponentMessage(new ChatComponentTranslation("msg.de.maxConnections.txt"));
            return false;
        }

        if (callOther && !tile.handleBinding(player, xCoord, yCoord, zCoord, false)) {
            // LogHelper.info("other Invalid");
            return false;
        }

        if (callOther && worldObj.isRemote)
            player.addChatComponentMessage(new ChatComponentTranslation("msg.de.linked.txt"));

        linkedDevices.add(new LinkedEnergyDevice(x, y, z));
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        return true;
    }

    private void removeRemoteLink(TileRemoteEnergyBase remote) {
        if (remote == this) return;
        Iterator<LinkedEnergyDevice> iterator = remote.linkedDevices.iterator();
        while (iterator.hasNext()) {
            LinkedEnergyDevice device = iterator.next();
            if (device.xCoord == xCoord && device.yCoord == yCoord && device.zCoord == zCoord) {
                iterator.remove();
                break;
            }
        }
    }

    public boolean handleOther(EntityPlayer player, ItemStack wrench) {
        return false;
    }

    @Override
    public EnergyStorage getStorage() {
        return storage;
    }

    // **************************************

    @Override
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        return 0;
    }

    @Override
    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored(ForgeDirection from) {
        return storage.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored(ForgeDirection from) {
        return storage.getMaxEnergyStored();
    }

    @Override
    public boolean canConnectEnergy(ForgeDirection from) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        compound.setByte("Type", (byte) powerTier);
        int index = 0;
        compound.setInteger("LinkCount", linkedDevices.size());
        for (LinkedEnergyDevice ld : linkedDevices) {
            ld.writeToNBT(compound, "LinkedDevice_" + index);
            ++index;
        }
        super.writeToNBT(compound);
        storage.writeToNBT(compound);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        powerTier = compound.getByte("Type");
        this.updateStorage();
        // LinkCount is untrusted NBT. Read only complete entries that are actually present so a corrupt count cannot
        // cause a huge allocation or a huge loop, while valid entries from older saves are not truncated to today's
        // limit.
        int requestedCount = Math.max(0, compound.getInteger("LinkCount"));
        List<Integer> linkIndices = new ArrayList<Integer>();
        String markerPrefix = "X_LinkedDevice_";
        for (Object keyObject : NBTTagCompoundHelper.getKeys(compound)) {
            if (!(keyObject instanceof String)) continue;
            String key = (String) keyObject;
            if (!key.startsWith(markerPrefix)) continue;
            try {
                int index = Integer.parseInt(key.substring(markerPrefix.length()));
                String linkKey = "LinkedDevice_" + index;
                if (index >= 0 && index < requestedCount
                        && compound.getTag("Y_" + linkKey) != null
                        && compound.getTag("Z_" + linkKey) != null) {
                    linkIndices.add(index);
                }
            } catch (NumberFormatException ignored) {
                // Ignore malformed link keys; other valid links can still be loaded.
            }
        }
        Collections.sort(linkIndices);
        linkedDevices = new ArrayList<LinkedEnergyDevice>(linkIndices.size());
        for (int index : linkIndices) {
            linkedDevices.add(new LinkedEnergyDevice().readFromNBT(compound, "LinkedDevice_" + index));
        }
        super.readFromNBT(compound);
        storage.readFromNBT(compound);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tagCompound = new NBTTagCompound();
        writeToNBT(tagCompound);
        return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 1, tagCompound);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1);
    }
}
