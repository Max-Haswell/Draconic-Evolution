package com.brandon3055.draconicevolution.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.event.RenderPlayerEvent;

import org.lwjgl.opengl.GL11;

import com.brandon3055.draconicevolution.client.model.special.ModelContributorWings;
import com.brandon3055.draconicevolution.common.handler.ContributorHandler;
import com.brandon3055.draconicevolution.common.handler.ContributorHandler.Contributor;

/**
 * Client-only rendering for contributor wings and badges.
 *
 * <p>
 * The contributor data and download logic remain in the common handler so dedicated servers do not load Minecraft
 * client classes.
 */
public final class ContributorRenderHandler {

    private static final ModelContributorWings WINGS = new ModelContributorWings();

    private ContributorRenderHandler() {}

    public static void render(RenderPlayerEvent.Specials event) {
        if (ContributorHandler.isPlayerContributor(event.entityPlayer)) {
            Contributor contributor = ContributorHandler.contributors.get(event.entityPlayer.getCommandSenderName());

            if (contributor.contributionLevel >= 1 && contributor.contributorWingsEnabled) renderWings(event);
            if (contributor.contribution != null && contributor.contribution.toLowerCase().contains("patreon")
                    && contributor.patreonBadgeEnabled)
                renderBadge(event);
        }
    }

    private static void renderWings(RenderPlayerEvent event) {
        ResourceHandler.bindResource("textures/models/ContributorWings.png");
        GL11.glColor4f(1F, 1F, 1F, 1F);
        WINGS.render(event.entityPlayer, 0F, 0F, 0F, 0F, event.partialRenderTick, 1F / 16F);
    }

    private static void renderBadge(RenderPlayerEvent event) {
        ResourceHandler.bindResource("textures/special/PatreonBadge.png");
        Tessellator tess = Tessellator.instance;
        GL11.glPushMatrix();

        if (event.entityPlayer.isSneaking()) {
            GL11.glRotatef(29.0F, 1.0F, 0.0F, 0F);
        }

        double x = 0.01;
        double y = 0.04;
        double z = -0.13;
        double xSize = 0.22;
        double ySize = 0.22;

        tess.startDrawingQuads();
        tess.setColorRGBA_F(1F, 1F, 1F, 1F);
        tess.addVertexWithUV(x, y, z, 0, 0);
        tess.addVertexWithUV(x, y + ySize, z, 0, 1);
        tess.addVertexWithUV(x + xSize, y + ySize, z, 1, 1);
        tess.addVertexWithUV(x + xSize, y, z, 1, 0);
        tess.draw();

        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        ResourceHandler.bindTexture(ResourceHandler.getResourceWOP("textures/misc/enchanted_item_glint.png"));
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
        float f11 = 0.76F;
        GL11.glColor4f(0.9F * f11, 0.8F * f11, 0.1F * f11, 1.0F);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();

        float f12 = 0.125F;
        GL11.glScalef(f12, f12, f12);
        float f13 = (float) (Minecraft.getSystemTime() % 3000L) / 3000.0F * 8.0F;
        GL11.glTranslatef(f13, 0.0F, 0.0F);
        GL11.glRotatef(-50.0F, 0.0F, 0.0F, 1.0F);

        tess.startDrawingQuads();
        tess.addVertexWithUV(x, y, z, 0, 0);
        tess.addVertexWithUV(x, y + ySize, z, 0, 1);
        tess.addVertexWithUV(x + xSize, y + ySize, z, 1, 1);
        tess.addVertexWithUV(x + xSize, y, z, 1, 0);
        tess.draw();

        GL11.glPopMatrix();
        GL11.glPushMatrix();
        GL11.glScalef(f12, f12, f12);
        f13 = (float) (Minecraft.getSystemTime() % 4873L) / 4873.0F * 8.0F;
        GL11.glTranslatef(-f13, 0.0F, 0.0F);
        GL11.glRotatef(10.0F, 0.0F, 0.0F, 1.0F);

        tess.startDrawingQuads();
        tess.addVertexWithUV(x, y, z, 0, 0);
        tess.addVertexWithUV(x, y + ySize, z, 0, 1);
        tess.addVertexWithUV(x + xSize, y + ySize, z, 1, 1);
        tess.addVertexWithUV(x + xSize, y, z, 1, 0);
        tess.draw();

        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glPopMatrix();
    }
}
