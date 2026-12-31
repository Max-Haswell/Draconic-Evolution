package com.brandon3055.draconicevolution.common.network;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;

import com.brandon3055.draconicevolution.common.tileentities.TileParticleGenerator;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class ParticleGenPacket implements IMessage {

    byte id = 0;
    short value = 0;
    int tileX = 0;
    int tileY = 0;
    int tileZ = 0;

    public ParticleGenPacket() {}

    public ParticleGenPacket(byte id, short value, int x, int y, int z) {
        this.id = id;
        this.value = value;
        this.tileX = x;
        this.tileY = y;
        this.tileZ = z;
    }

    @Override
    public void toBytes(ByteBuf bytes) {
        bytes.writeByte(id);
        bytes.writeShort(value);
        bytes.writeInt(tileX);
        bytes.writeInt(tileY);
        bytes.writeInt(tileZ);
    }

    @Override
    public void fromBytes(ByteBuf bytes) {
        this.id = bytes.readByte();
        this.value = bytes.readShort();
        this.tileX = bytes.readInt();
        this.tileY = bytes.readInt();
        this.tileZ = bytes.readInt();
    }

    public static class Handler implements IMessageHandler<ParticleGenPacket, IMessage> {

        @Override
        public IMessage onMessage(ParticleGenPacket message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player.getDistanceSq(message.tileX + 0.5, message.tileY + 0.5, message.tileZ + 0.5) > 64) {
                return null;
            }
            TileEntity tile = player.worldObj.getTileEntity(message.tileX, message.tileY, message.tileZ);
            if (!(tile instanceof TileParticleGenerator particleGenerator)) {
                return null;
            }
            switch (message.id) {
                case 0 -> particleGenerator.red = TileParticleGenerator.limit(message.value, 0, 255);
                case 1 -> particleGenerator.green = TileParticleGenerator.limit(message.value, 0, 255);
                case 2 -> particleGenerator.blue = TileParticleGenerator.limit(message.value, 0, 255);
                case 3 -> particleGenerator.motionX = (float) TileParticleGenerator
                        .limit((double) message.value / 1000D, -5D, 5D);
                case 4 -> particleGenerator.motionY = (float) TileParticleGenerator
                        .limit((double) message.value / 1000D, -5D, 5D);
                case 5 -> particleGenerator.motionZ = (float) TileParticleGenerator
                        .limit((double) message.value / 1000D, -5D, 5D);
                case 6 -> particleGenerator.scale = (float) TileParticleGenerator
                        .limit((double) message.value / 100D, 0.01D, 50D);
                case 7 -> particleGenerator.life = TileParticleGenerator.limit(message.value, 0, 1000);
                case 10 -> particleGenerator.randomRed = TileParticleGenerator.limit(message.value, 0, 255);
                case 11 -> particleGenerator.randomGreen = TileParticleGenerator.limit(message.value, 0, 255);
                case 12 -> particleGenerator.randomBlue = TileParticleGenerator.limit(message.value, 0, 255);
                case 13 -> particleGenerator.randomMotionX = (float) TileParticleGenerator
                        .limit((double) message.value / 1000D, -5D, 5D);
                case 14 -> particleGenerator.randomMotionY = (float) TileParticleGenerator
                        .limit((double) message.value / 1000D, -5D, 5D);
                case 15 -> particleGenerator.randomMotionZ = (float) TileParticleGenerator
                        .limit((double) message.value / 1000D, -5D, 5D);
                case 16 -> particleGenerator.randomScale = (float) TileParticleGenerator
                        .limit((double) message.value / 100D, 0D, 50D);
                case 17 -> particleGenerator.randomLife = TileParticleGenerator.limit(message.value, 0, 1000);
                case 20 -> particleGenerator.spawnX = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -50D, 50D);
                case 21 -> particleGenerator.spawnY = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -50D, 50D);
                case 22 -> particleGenerator.spawnZ = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -50D, 50D);
                case 23 -> particleGenerator.spawnRate = TileParticleGenerator.limit(message.value, 1, 200);
                case 24 -> particleGenerator.fade = TileParticleGenerator.limit(message.value, 0, 100);
                case 25 -> particleGenerator.gravity = (float) TileParticleGenerator
                        .limit((double) message.value / 1000D, -5D, 5D);
                case 30 -> particleGenerator.randomSpawnX = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -50D, 50D);
                case 31 -> particleGenerator.randomSpawnY = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -50D, 50D);
                case 32 -> particleGenerator.randomSpawnZ = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -50D, 50D);
                case 40 -> particleGenerator.beamRed = TileParticleGenerator.limit(message.value, 0, 255);
                case 41 -> particleGenerator.beamGreen = TileParticleGenerator.limit(message.value, 0, 255);
                case 42 -> particleGenerator.beamBlue = TileParticleGenerator.limit(message.value, 0, 255);
                case 43 -> particleGenerator.beamPitch = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -180D, 180D);
                case 44 -> particleGenerator.beamYaw = (float) TileParticleGenerator
                        .limit((double) message.value / 10D, -180D, 180D);
                case 45 -> particleGenerator.beamRotation = (float) TileParticleGenerator
                        .limit((double) message.value / 100D, -1D, 1D);
                case 46 -> particleGenerator.beamScale = (float) TileParticleGenerator
                        .limit((double) message.value / 100D, 0D, 5D);
                case 47 -> particleGenerator.beamLength = (float) TileParticleGenerator
                        .limit((double) message.value / 100D, 0D, 320D);
                case 100, 101, 102, 103 -> {
                    if (message.value != 1 && message.value != 2 && message.value != 3 && message.value != 10)
                        return null;
                    particleGenerator.page = message.value;
                }
                case 110 -> particleGenerator.canParticleCollide = message.value == 1;
                case 111 -> particleGenerator.selectedParticle = TileParticleGenerator
                        .limit(message.value, 1, TileParticleGenerator.MAXIMUM_PARTICLE_INDEX);
                case 112 -> particleGenerator.isParticlesEnabled = message.value == 1;
                case 120 -> particleGenerator.isBeamEnabled = message.value == 1;
                case 121 -> particleGenerator.shouldRenderCore = message.value == 1;
            }

            if (message.id == 127) {
                if (player.capabilities.isCreativeMode || player.inventory.hasItem(Items.paper)) {
                    giveNote(message, player);
                } else {
                    player.addChatComponentMessage(
                            new ChatComponentText("You need paper in your inventory to do that"));
                }
            }
            player.worldObj.markBlockForUpdate(message.tileX, message.tileY, message.tileZ);
            return null;
        }

        private void giveNote(ParticleGenPacket message, EntityPlayerMP player) {
            if (!player.capabilities.isCreativeMode) {
                player.inventory.consumeInventoryItem(Items.paper);
            }
            ItemStack stack = new ItemStack(Items.paper);
            stack.setTagCompound(new NBTTagCompound());
            TileEntity tile = player.worldObj.getTileEntity(message.tileX, message.tileY, message.tileZ);
            if (tile instanceof TileParticleGenerator particleGenerator) {
                particleGenerator.getBlockNBT(stack.getTagCompound());
                stack.setStackDisplayName("Saved Particle Gen Settings");
                player.worldObj.spawnEntityInWorld(
                        new EntityItem(player.worldObj, player.posX, player.posY, player.posZ, stack));
            }
        }
    }
}
