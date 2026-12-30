package com.brandon3055.draconicevolution.common.handler;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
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
    private static void readFile() {
        File cFile = new File(FileHandler.configFolder, "draconicevolution/contributors.json");

        if (!cFile.exists()) {
            LogHelper.error("Could not find contributors file");
            return;
        }

        try {
            JsonReader reader = new JsonReader(new FileReader(cFile));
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
                    }
                }

                contributors.put(contributor.ign, contributor);

                reader.endObject();
            }

            reader.endArray();

            reader.close();
            cFile.delete();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void tick() {

        if (thread == null) {
            return;
        }

        if (thread.isFinished()) {
            thread = null;
            readFile();
            successfulLoad = true;
        } else if (thread.isFailed()) {
            thread = null;
        }
    }

    public static class DLThread extends Thread {

        private boolean finished = false;
        private boolean failed = false;

        public DLThread() {
            super("DE Contributors DL Thread");
        }

        @Override
        public void run() {
            super.run();

            try {
                URL url = new URL("http://www.brandon3055.com/json/DEContributors.json");
                File cFile = new File(FileHandler.configFolder, "draconicevolution/contributors.json");
                File parent = cFile.getParentFile();
                if (parent != null && !parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
                    throw new IllegalStateException("Could not create contributors directory: " + parent);
                }

                InputStream is = url.openStream();
                OutputStream os = new FileOutputStream(cFile);

                IOUtils.copy(is, os);

                is.close();
                os.close();
                finished = true;
            } catch (Exception e) {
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

        public Contributor() {}

        public boolean isUserValid(EntityPlayer player) {
            if (!validated) {
                isValid = !UUID
                        .nameUUIDFromBytes(("OfflinePlayer:" + player.getCommandSenderName()).getBytes(Charsets.UTF_8))
                        .equals(player.getUniqueID());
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
