package com.brandon3055.draconicevolution.client.handler;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.resources.FolderResourcePack;
import net.minecraft.util.ResourceLocation;

import org.apache.commons.io.FilenameUtils;

import com.brandon3055.draconicevolution.client.gui.componentguis.GUIManual;
import com.brandon3055.draconicevolution.client.utils.CustomResourceLocation;
import com.brandon3055.draconicevolution.common.lib.References;
import com.brandon3055.draconicevolution.common.utils.LogHelper;
import com.google.common.io.ByteStreams;
import com.google.gson.stream.JsonWriter;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Created by Brandon on 8/02/2015.
 */
public class ResourceHandler {

    public static ResourceHandler instance = new ResourceHandler();
    private static ResourceLocation defaultParticles;
    private static ResourceLocation particles = new ResourceLocation(
            References.RESOURCESPREFIX + "textures/particle/particles.png");
    private static Map<String, ResourceLocation> cachedResources = new HashMap<String, ResourceLocation>();
    public static Map<String, CustomResourceLocation> downloadedImages = new ConcurrentHashMap<>();

    private static String savePath;
    private static File saveFolder;
    private static File imagesFolder;
    private static DownloadThread downloadThread;
    public static int downloadStatus = 0;

    // -------------------- File Handling -----------------------//

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (downloadThread != null && downloadThread.isFinished) {
            if (downloadThread.isReloadRequired()) LogHelper.info("Image Download Finished");
            downloadStatus = downloadThread.wasSuccessful ? 1 : 2;
            FMLCommonHandler.instance().bus().unregister(this);
            downloadThread = null;
        }
    }

    public static void init(FMLPreInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(instance);

        if (event != null) savePath = event.getModConfigurationDirectory().getParentFile().getAbsolutePath()
                + "/config/draconicevolution";

        // Register the namespace before FML's final reload; folder-pack files are resolved on demand.
        getImagesFolder();
        addRSPack();
        GUIManual.loadPages();

        downloadThread = new DownloadThread(GUIManual.imageURLs);
        downloadThread.start();
    }

    public static class DownloadThread extends Thread {

        private List<String> imageURLs;
        private volatile boolean isFinished = false;
        private boolean wasSuccessful = true;
        private boolean reloadRequired = false;

        public DownloadThread(List<String> imageURLs) {
            this.imageURLs = imageURLs == null ? new ArrayList<String>() : new ArrayList<String>(imageURLs);
        }

        @Override
        public void run() {
            try {
                for (String s : imageURLs) {
                    try {
                        boolean exists = checkExistence(s);
                        if (!exists) {
                            exists = downloadImage(s);
                            if (exists) reloadRequired = true;
                        }
                        if (!exists) {
                            wasSuccessful = false;
                            continue;
                        }

                        URL url = new URL(s);
                        String fileName = url.getFile();
                        String name = FilenameUtils.getName(fileName);
                        File imageFile = new File(getImagesFolder(), name);
                        BufferedImage bi = ImageIO.read(imageFile);
                        if (bi == null) {
                            wasSuccessful = false;
                            LogHelper.error("Image Read Failed: invalid image " + name);
                            if (imageFile.exists() && !imageFile.delete()) {
                                LogHelper.warn("Could not remove invalid image: " + imageFile);
                            }
                            continue;
                        }
                        downloadedImages.put(name, new CustomResourceLocation(name, bi.getWidth(), bi.getHeight()));
                    } catch (Exception e) {
                        wasSuccessful = false;
                        LogHelper.error("Image processing failed for " + s);
                        e.printStackTrace();
                    }
                }
            } catch (Exception e) {
                wasSuccessful = false;
                LogHelper.error("Image download failed");
                e.printStackTrace();
            } finally {
                isFinished = true;
            }
        }

        private static boolean downloadImage(String urlString) {
            File temporaryFile = null;
            try {
                URL url = new URL(urlString);
                String fileName = url.getFile();

                LogHelper.info("Downloading Image " + FilenameUtils.getName(fileName));

                File dll = new File(getImagesFolder(), FilenameUtils.getName(fileName));
                temporaryFile = File.createTempFile("download-", ".tmp", getImagesFolder());
                URLConnection connection = url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                try (InputStream is = connection.getInputStream();
                        OutputStream os = new FileOutputStream(temporaryFile)) {
                    ByteStreams.copy(is, os);
                }
                if (ImageIO.read(temporaryFile) == null) {
                    LogHelper.error("Downloaded file is not a valid image: " + dll.getName());
                    return false;
                }
                Files.move(
                        temporaryFile.toPath(),
                        dll.toPath(),
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
                temporaryFile = null;
            } catch (IOException e) {
                LogHelper.error("Download Failed: " + e);
                return false;
            } finally {
                if (temporaryFile != null && temporaryFile.exists() && !temporaryFile.delete()) {
                    LogHelper.warn("Could not delete incomplete image download: " + temporaryFile);
                }
            }
            return true;
        }

        private static boolean checkExistence(String urlS) {
            try {
                URL url = new URL(urlS);
                String fileName = url.getFile();
                String[] files = getImagesFolder().list();
                return files != null && Arrays.asList(files).contains(FilenameUtils.getName(fileName));
            } catch (MalformedURLException e) {
                LogHelper.error("Unable to check files existence. Invalid URL: " + urlS);
                e.printStackTrace();
                return false;
            }
        }

        public boolean isFinished() {
            return isFinished;
        }

        public boolean wasSuccessful() {
            return wasSuccessful;
        }

        public boolean isReloadRequired() {
            return reloadRequired;
        }
    }

    private static void addRSPack() {
        File rspack = new File(getConfigFolder(), "resources");
        if (!rspack.exists()) return;

        String[] resourceFiles = rspack.list();
        if (resourceFiles == null || !Arrays.asList(resourceFiles).contains("pack.mcmeta")) {
            try (JsonWriter writer = new JsonWriter(new FileWriter(new File(rspack, "pack.mcmeta")))) {
                writer.beginObject();
                writer.name("pack");
                writer.beginObject();
                writer.name("pack_format").value(1);
                writer.name("description").value("Draconic Evolution GUI Images");
                writer.endObject();
                writer.endObject();
            } catch (IOException e) {
                LogHelper.error("Error creating pack.mcmeta");
                e.printStackTrace();
            }
        }

        Field f = ReflectionHelper.findField(Minecraft.class, "defaultResourcePacks", "field_110449_ao");
        if (f == null) {
            LogHelper.warn("Unable to find the default resource pack list");
            return;
        }
        try {
            f.setAccessible(true);
            List defaultResourcePacks = (List) f.get(Minecraft.getMinecraft());
            if (defaultResourcePacks == null) return;
            defaultResourcePacks.add(new FolderResourcePack(rspack));

            f.set(Minecraft.getMinecraft(), defaultResourcePacks);
            LogHelper.info("RS Added");
        } catch (Exception e) {
            LogHelper.error("Unable to register the resource pack: " + e);
            e.printStackTrace();
        }
    }

    public static File getConfigFolder() {
        if (saveFolder == null) {
            saveFolder = new File(savePath == null ? "config/draconicevolution" : savePath);
        }
        if (!saveFolder.exists()) saveFolder.mkdirs();

        return saveFolder;
    }

    public static File getImagesFolder() {
        if (imagesFolder == null) {
            imagesFolder = new File(getConfigFolder(), "resources/assets/draconicevolution/textures/gui/manualimages");
        }
        if (!imagesFolder.exists()) imagesFolder.mkdirs();

        return imagesFolder;
    }

    // ----------------------------------------------------------//

    public static void bindTexture(ResourceLocation texture) {
        Minecraft.getMinecraft().renderEngine.bindTexture(texture);
    }

    /**
     * Binds the vanilla particle sheet
     */
    public static void bindDefaultParticles() {
        if (defaultParticles == null) {
            try {
                defaultParticles = (ResourceLocation) ReflectionHelper
                        .getPrivateValue(EffectRenderer.class, null, "particleTextures", "field_110737_b");
            } catch (Exception e) {
                LogHelper.warn("Unable to access the vanilla particle texture: " + e);
            }
        }
        if (defaultParticles != null) bindTexture(defaultParticles);
    }

    public static void bindParticles() {
        bindTexture(particles);
    }

    public static ResourceLocation getResource(String rs) {
        if (!cachedResources.containsKey(rs))
            cachedResources.put(rs, new ResourceLocation(References.RESOURCESPREFIX + rs));
        return cachedResources.get(rs);
    }

    public static ResourceLocation getResourceWOP(String rs) {
        if (!cachedResources.containsKey(rs)) cachedResources.put(rs, new ResourceLocation(rs));
        return cachedResources.get(rs);
    }

    public static void bindResource(String rs) {
        bindTexture(ResourceHandler.getResource(rs));
    }
}
