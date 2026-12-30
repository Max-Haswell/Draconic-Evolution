package com.brandon3055.draconicevolution.common.handler;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import org.apache.commons.io.IOUtils;

import com.brandon3055.draconicevolution.DraconicEvolution;
import com.brandon3055.draconicevolution.common.network.ContributorPacket;
import com.brandon3055.draconicevolution.common.utils.LogHelper;
import com.brandon3055.draconicevolution.common.utils.handlers.FileHandler;
import com.google.common.base.Charsets;
import com.google.gson.stream.JsonReader;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Created by brandon3055 on 5/11/2015.
 */
public class ContributorHandler {

    public static Map<String, Contributor> contributors = new LinkedHashMap<>();
    public static boolean successfulLoad = false;
    private static DLThread thread;

    public static void init() {
        thread = new DLThread();
        thread.start();
    }

    public static boolean isPlayerContributor(EntityPlayer player) {
        final Contributor contributor = contributors.get(player.getCommandSenderName());
        return contributor != null && contributor.isUserValid(player);
    }

    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            for (String contribName : ContributorHandler.contributors.keySet()) {
                for (String name : FMLCommonHandler.instance().getMinecraftServerInstance().getAllUsernames()) {
                    if (name.equals(contribName)) {
                        ContributorHandler.Contributor contributor = ContributorHandler.contributors.get(contribName);
                        DraconicEvolution.network.sendTo(
                                new ContributorPacket(
                                        contribName,
                                        contributor.contributorWingsEnabled,
                                        contributor.patreonBadgeEnabled),
                                (EntityPlayerMP) event.player);
                    }
                }
            }
        }
    }

    // region Reading online contributors list
    private static File getContributorsFile() {
        if (FileHandler.configFolder == null) {
            throw new IllegalStateException("Minecraft config directory is not initialized");
        }
        return new File(new File(FileHandler.configFolder, "draconicevolution"), "contributors.json");
    }

    private static boolean readFile() {
        File cFile;
        try {
            cFile = getContributorsFile();
        } catch (Exception e) {
            LogHelper.error("Could not determine contributors file: " + e);
            return false;
        }

        if (!cFile.isFile()) {
            LogHelper.error("Could not find contributors file");
            return false;
        }

        Map<String, Contributor> loadedContributors = new LinkedHashMap<>();
        try (JsonReader reader = new JsonReader(
                new InputStreamReader(new FileInputStream(cFile), StandardCharsets.UTF_8))) {
            reader.setLenient(true);
            reader.beginArray();

            while (reader.hasNext()) {
                reader.beginObject();
                Contributor contributor = new Contributor();

                while (reader.hasNext()) {
                    switch (reader.nextName()) {
                        case "name" -> contributor.name = reader.nextString();
                        case "ign" -> contributor.ign = reader.nextString();
                        case "contribution" -> contributor.contribution = reader.nextString();
                        case "details" -> contributor.details = reader.nextString();
                        case "website" -> contributor.website = reader.nextString();
                        case "contributionLevel" -> contributor.contributionLevel = reader.nextInt();
                        default -> reader.skipValue();
                    }
                }

                reader.endObject();
                if (contributor.ign != null && !contributor.ign.isEmpty()) {
                    loadedContributors.put(contributor.ign, contributor);
                }
            }

            reader.endArray();
        } catch (Exception e) {
            LogHelper.error("Could not read contributors file: " + e);
            return false;
        }

        contributors.clear();
        contributors.putAll(loadedContributors);
        if (!cFile.delete()) LogHelper.warn("Could not delete contributors file: " + cFile);
        return true;
    }

    public static void tick() {

        if (thread == null) {
            return;
        }

        if (thread.isFinished()) {
            thread = null;
            successfulLoad = readFile();
        } else if (thread.isFailed()) {
            thread = null;
            successfulLoad = false;
        }
    }

    public static class DLThread extends Thread {

        private volatile boolean finished = false;
        private volatile boolean failed = false;

        public DLThread() {
            super("DE Contributors DL Thread");
        }

        @Override
        public void run() {
            super.run();

            File temporaryFile = null;
            try {
                URL url = new URL("http://www.brandon3055.com/json/DEContributors.json");
                File cFile = getContributorsFile();
                File parent = cFile.getParentFile();
                if (parent == null) throw new IllegalStateException("Contributors file has no parent directory");
                if (!parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
                    throw new IllegalStateException("Could not create contributors directory: " + parent);
                }

                temporaryFile = File.createTempFile(cFile.getName(), ".tmp", parent);
                URLConnection connection = url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                try (InputStream is = connection.getInputStream();
                        OutputStream os = new FileOutputStream(temporaryFile)) {
                    IOUtils.copy(is, os);
                }

                Files.move(temporaryFile.toPath(), cFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                temporaryFile = null;
                finished = true;
            } catch (Exception e) {
                if (temporaryFile != null && temporaryFile.exists() && !temporaryFile.delete()) {
                    LogHelper.warn("Could not delete incomplete contributors download: " + temporaryFile);
                }
                LogHelper.error("Failed to download contributors list");
                failed = true;
                e.printStackTrace();
            }
        }

        public boolean isFinished() {
            return finished;
        }

        public boolean isFailed() {
            return failed;
        }
    }
    // endregion

    public static class Contributor {

        public String name;
        public String ign;
        public String contribution;
        public String details;
        public String website;
        public int contributionLevel;
        /**
         * 0=Disabled, 1=Enabled when flying, 2=Always Enabled
         */
        public boolean contributorWingsEnabled = true;

        public boolean patreonBadgeEnabled = true;
        private boolean validated = false;
        private boolean isValid;
        private UUID validatedPlayer;
        private String validatedName;

        public Contributor() {}

        public boolean isUserValid(EntityPlayer player) {
            if (player == null || ign == null || !ign.equals(player.getCommandSenderName())) return false;

            UUID playerId = player.getUniqueID();
            String playerName = player.getCommandSenderName();
            if (playerId == null || playerName == null) return false;
            if (!validated || !playerId.equals(validatedPlayer) || !playerName.equals(validatedName)) {
                isValid = !UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(Charsets.UTF_8))
                        .equals(playerId);
                validatedPlayer = playerId;
                validatedName = playerName;
                validated = true;
            }
            return isValid;
        }

        @Override
        public String toString() {
            return "[Contributor: " + name
                    + ", Contribution: "
                    + contribution
                    + ", Details: "
                    + details
                    + ", Website: "
                    + website
                    + "]";
        }
    }
}
