package fi.dy.masa.minihud.event;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.annotation.Nullable;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;

import fi.dy.masa.malilib.interfaces.IWorldLoadListener;
import fi.dy.masa.malilib.util.FileUtils;
import fi.dy.masa.malilib.util.StringUtils;
import fi.dy.masa.malilib.util.data.json.JsonUtils;
import fi.dy.masa.minihud.MiniHUD;
import fi.dy.masa.minihud.Reference;
import fi.dy.masa.minihud.config.Configs;
import fi.dy.masa.minihud.data.CachedTagManager;
import fi.dy.masa.minihud.data.DebugDataManager;
import fi.dy.masa.minihud.data.EntityDataManager;
import fi.dy.masa.minihud.data.HudDataManager;
import fi.dy.masa.minihud.renderer.OverlayRenderer;
import fi.dy.masa.minihud.renderer.OverlayRendererVillagerInfo;
import fi.dy.masa.minihud.renderer.RenderContainer;
import fi.dy.masa.minihud.renderer.shapes.ShapeManager;
import fi.dy.masa.minihud.renderer.worker.WorkerDaemonHandler;
import fi.dy.masa.minihud.util.DataStorage;
import fi.dy.masa.minihud.util.StorageFileUtils;

public class WorldLoadListener implements IWorldLoadListener
{
    @Override
    public void onWorldLoadImmutable(RegistryAccess.Frozen immutable)
    {
        DataStorage.getInstance().setWorldRegistryManager(immutable);
    }

    @Override
    public void onWorldLoadPre(@Nullable ClientLevel worldBefore, @Nullable ClientLevel worldAfter, Minecraft mc)
    {
        // Save the settings before the integrated server gets shut down
        if (worldBefore != null)
        {
            this.writeDataPerDimension();

            // Quitting to main menu
            if (worldAfter == null)
            {
                WorkerDaemonHandler.INSTANCE.endAll();
                this.writeDataGlobal();
            }
        }
        if (worldAfter != null)
        {
            WorkerDaemonHandler.INSTANCE.resetForceStop();
            DataStorage.getInstance().onWorldPre();
            HudDataManager.getInstance().onWorldPre();
            EntityDataManager.getInstance().onWorldPre();
            DebugDataManager.getInstance().onWorldPre();
        }
    }

    @Override
    public void onWorldLoadPost(@Nullable ClientLevel worldBefore, @Nullable ClientLevel worldAfter, Minecraft mc)
    {
        // Clear the cached data
        DataStorage.getInstance().reset(worldAfter == null);
        HudDataManager.getInstance().reset(worldAfter == null);
        EntityDataManager.getInstance().reset(worldAfter == null);
        OverlayRendererVillagerInfo.INSTANCE.reset(worldAfter == null);
        DebugDataManager.getInstance().reset(worldAfter == null);
        OverlayRenderer.reset();

        // Logging in to a world or changing dimensions or respawning
        if (worldAfter != null)
        {
            // Logging in to a world, load the stored data
            if (worldBefore == null)
            {
                this.readStoredDataGlobal();
                WorkerDaemonHandler.INSTANCE.start();
                CachedTagManager.startCache();
            }
            else
            {
                DataStorage.getInstance().onDimensionChange();
            }

            Configs.checkBaseLanguage();
            this.readStoredDataPerDimension();
            OverlayRenderer.resetRenderTimeout();
            DataStorage.getInstance().onWorldJoin();
            HudDataManager.getInstance().onWorldJoin();
            EntityDataManager.getInstance().onWorldJoin();
            DebugDataManager.getInstance().onWorldJoin();
        }
    }

    private void writeDataPerDimension()
    {
        try
        {
            Path file = getCurrentStorageFile(false);
            JsonObject root = new JsonObject();

            JsonObject entry = DataStorage.getInstance().toJson();

            if (!entry.isEmpty())
            {
                root.add("data_storage", entry);
            }

            entry = ShapeManager.INSTANCE.toJson();

            if (!entry.isEmpty())
            {
                root.add("shapes", entry);
            }

            // Delete file if the data is "empty"
            if (root.isEmpty())
            {
                if (Files.exists(file))
                {
                    try
                    {
                        Files.delete(file);
                    }
                    catch (IOException e)
                    {
                        MiniHUD.LOGGER.warn("writeDataPerDimension: Failed to delete file '{}'; {}", file, e.getLocalizedMessage());
                    }
                }

                return;
            }

            JsonUtils.writeJsonToFile(root, file);
        }
        catch (Exception e)
        {
            // Never let a storage file problem take the game down
            MiniHUD.LOGGER.error("writeDataPerDimension: Failed to store the data; {}", e.toString());
        }
    }

    private void writeDataGlobal()
    {
        try
        {
            Path file = getCurrentStorageFile(true);
            JsonObject root = new JsonObject();

            JsonObject entry = RenderContainer.INSTANCE.toJson();

            if (!entry.isEmpty())
            {
                root.add("renderers", entry);
            }

            entry = HudDataManager.getInstance().toJson();

            if (!entry.isEmpty())
            {
                root.add("hud_data", entry);
            }

            // Delete file if the data is "empty"
            if (root.isEmpty())
            {
                if (Files.exists(file))
                {
                    try
                    {
                        Files.delete(file);
                    }
                    catch (IOException e)
                    {
                        MiniHUD.LOGGER.warn("writeDataGlobal: Failed to delete file '{}'; {}", file, e.getLocalizedMessage());
                    }
                }

                return;
            }

            JsonUtils.writeJsonToFile(root, file);
        }
        catch (Exception e)
        {
            // Never let a storage file problem take the game down
            MiniHUD.LOGGER.error("writeDataGlobal: Failed to store the data; {}", e.toString());
        }
    }

    private void readStoredDataPerDimension()
    {
        try
        {
            // Per-dimension file
            Path file = getCurrentStorageFile(false);
            JsonElement element = JsonUtils.parseJsonFile(file);

            if (element != null && element.isJsonObject())
            {
                JsonObject root = element.getAsJsonObject();

                if (JsonUtils.hasObject(root, "shapes"))
                {
                    ShapeManager.INSTANCE.fromJson(JsonUtils.getNestedObject(root, "shapes", false));
                }

                if (JsonUtils.hasObject(root, "data_storage"))
                {
                    DataStorage.getInstance().fromJson(JsonUtils.getNestedObject(root, "data_storage", false));
                }

                // Backwards compat
                if (JsonUtils.hasObject(root, "hud_data"))
                {
                    HudDataManager.getInstance().fromJson(JsonUtils.getNestedObject(root, "hud_data", false));
                }
            }
        }
        catch (Exception e)
        {
            MiniHUD.LOGGER.error("readStoredDataPerDimension: Failed to read the stored data; {}", e.toString());
        }
    }

    private void readStoredDataGlobal()
    {
        try
        {
            // Global file
            Path file = getCurrentStorageFile(true);
            JsonElement element = JsonUtils.parseJsonFile(file);

            if (element != null && element.isJsonObject())
            {
                JsonObject root = element.getAsJsonObject();

                if (JsonUtils.hasObject(root, "renderers"))
                {
                    RenderContainer.INSTANCE.fromJson(JsonUtils.getNestedObject(root, "renderers", false));
                }

                if (JsonUtils.hasObject(root, "hud_data"))
                {
                    HudDataManager.getInstance().fromJson(JsonUtils.getNestedObject(root, "hud_data", false));
                }
            }
        }
        catch (Exception e)
        {
            MiniHUD.LOGGER.error("readStoredDataGlobal: Failed to read the stored data; {}", e.toString());
        }
    }

    public static Path getCurrentConfigDirectory()
    {
        return FileUtils.getConfigDirectory().resolve(Reference.MOD_ID);
    }

    private static Path getCurrentStorageFile(boolean globalData)
    {
        Path saveDir = getCurrentConfigDirectory();

        if (!Files.exists(saveDir))
        {
            FileUtils.createDirectoriesIfMissing(saveDir);
            //MiniHUD.debugLog("getCurrentStorageFile(): Creating directory '{}'.", saveDir.toAbsolutePath());
        }

        if (!Files.isDirectory(saveDir))
        {
            MiniHUD.LOGGER.warn("getCurrentStorageFile(): Failed to create the config directory '{}'", saveDir.toAbsolutePath());
        }

        // The illegal file name characters are removed by MaLiLib, so this can not contain
        // a '?' or any other character that is illegal in file names on this platform,
        // even if the server address is something like "spbr.114514.me?_id=spbr23".
        String fileName = StringUtils.getStorageFileName(globalData, "", ".json", Reference.MOD_ID + "_default");
        Path file = StorageFileUtils.resolveStorageFile(saveDir, fileName);

        if (file == null)
        {
            MiniHUD.LOGGER.warn("getCurrentStorageFile(): Invalid storage file name '{}', using the default name instead", fileName);

            file = saveDir.resolve(StorageFileUtils.getFallbackFileName());
        }

        if (Files.exists(file) == false)
        {
            migrateLegacyStorageFile(saveDir, file, globalData);
        }

        return file;
    }

    /**
     * Migrates a data file that was stored under the old (un-sanitized) name, so that the
     * existing per-server/per-dimension data (seeds, structures, shapes etc.) is not lost
     * because of the sanitizing change.
     */
    private static void migrateLegacyStorageFile(Path saveDir, Path newFile, boolean globalData)
    {
        String legacyName = StringUtils.getLegacyStorageFileName(globalData, "", ".json", Reference.MOD_ID + "_default");

        StorageFileUtils.migrateLegacyFile(saveDir, newFile, legacyName, MiniHUD.LOGGER);
    }
}
