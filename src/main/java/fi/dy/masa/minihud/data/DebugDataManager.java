package fi.dy.masa.minihud.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.annotation.Nonnull;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugEntryCategory;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import fi.dy.masa.minihud.MiniHUD;
import fi.dy.masa.minihud.config.RendererToggle;
import fi.dy.masa.minihud.mixin.debug.IMixinClientPacketListener;
import fi.dy.masa.minihud.util.DataStorage;
import fi.dy.masa.minihud.util.DebugRenderType;

public class DebugDataManager
{
    private static final DebugDataManager INSTANCE = new DebugDataManager();

	private final Minecraft mc;
    private boolean servuxServer;
    private boolean hasInValidServux;
    private String servuxVersion;
    private boolean shouldRegisterDebugService;

	private final List<DebugRenderType> enabledRenderers;

    public DebugDataManager()
    {
        this.servuxServer = false;
        this.hasInValidServux = false;
        this.servuxVersion = "";
		this.mc = Minecraft.getInstance();
		this.enabledRenderers = new ArrayList<>();
    }

    public static DebugDataManager getInstance() { return INSTANCE; }

    public void onGameInit()
    {
		// NO-OP
    }

    public void reset(boolean isLogout)
    {
        if (isLogout)
        {
            MiniHUD.debugLog("DebugDataManager#reset() - log-out");

			// reset config
            this.servuxServer = false;
            this.hasInValidServux = false;
            this.servuxVersion = "";
        }

	    this.onConfigSync();
    }

    public void onWorldPre()
    {
	    this.onConfigSync();
    }

    public void onWorldJoin()
    {
        MiniHUD.debugLog("DebugDataManager#onWorldJoin()");

        if (!DataStorage.getInstance().hasIntegratedServer())
        {
            if (RendererToggle.DEBUG_DATA_MAIN_TOGGLE.getBooleanValue())
            {
                this.registerDebugService();
            }
            else
            {
                this.unregisterDebugService();
            }
        }
    }

	public boolean isF3Enabled()
	{
		return this.mc.debugEntries.isOverlayVisible();
	}

	public boolean isDebugAlwaysEnabled(ResourceKey<DebugScreenEntry> type)
	{
		return this.mc.debugEntries.getStatus(type) == DebugScreenEntryStatus.ALWAYS_ON;
	}

	public boolean toggleDebugAlwaysEnabled(ResourceKey<DebugScreenEntry> type)
	{
		if (this.isDebugAlwaysEnabled(type))
		{
			this.mc.debugEntries.setStatus(type, DebugScreenEntryStatus.NEVER);
			return false;
		}
		else
		{
			this.mc.debugEntries.setStatus(type, DebugScreenEntryStatus.ALWAYS_ON);
			return true;
		}
	}

	@Deprecated
	public boolean setDebugAlwaysEnabled(ResourceKey<DebugScreenEntry> type, boolean enabled)
	{
		if (!enabled)
		{
			this.mc.debugEntries.setStatus(type, DebugScreenEntryStatus.NEVER);
			return false;
		}
		else if (enabled)
		{
			this.mc.debugEntries.setStatus(type, DebugScreenEntryStatus.ALWAYS_ON);
			return true;
		}

		return this.isDebugAlwaysEnabled(type);
	}

	/**
	 * This patches the 'shouldShowDebugHud' so that the Chunk Borders, etc do not effect the MiniHUD Info Lines.
	 * @return (True|False)
	 */
	public boolean shouldShowDebugHudFix()
	{
		if (!this.mc.isGameLoadFinished()) { return false; }
		DebugScreenEntryList profile = this.mc.debugEntries;
		if (profile == null || profile.isOverlayVisible()) { return false; }
//		Map<Identifier, DebugScreenEntry> map = DebugScreenEntries.allEntries();
		Collection<ResourceKey<DebugScreenEntry>> list = profile.getCurrentlyEnabled();
		boolean result = true;

		for (ResourceKey<DebugScreenEntry> key : list)
		{
			try
			{
				DebugScreenEntry entry = DataStorage.getInstance().getWorldRegistryManager().lookupOrThrow(ClientRegistries.DEBUG_SCREEN_ENTRY).getValue(key);

				if (entry != null)
				{
					if (entry.category() == DebugEntryCategory.SCREEN_TEXT)
					{
						result = false;
					}
				}
			}
			catch (Exception e)     // Invalid key -> false
			{
				result = false;
			}
		}

		return result;
	}

	// Fallback
	@Deprecated
	private boolean checkVisibleEntries(Collection<Identifier> list)
	{
		if (list.isEmpty()) return true;
		for (Identifier entry : list)
		{
			// Whitelist the Debug Renderer ones (see DebugScreenEntries)
			switch (entry.getPath())
			{
				case "entity_hitboxes" -> { continue; }
				case "chunk_borders" -> { continue; }
				case "3d_crosshair" -> { continue; }
				case "chunk_section_paths" -> { continue; }
				case "chunk_section_octree" -> { continue; }
				case "visualize_water_levels" -> { continue; }
				case "visualize_heightmap" -> { continue; }
				case "visualize_collision_boxes" -> { continue; }
				case "visualize_entity_supporting_blocks" -> { continue; }
				case "visualize_block_light_levels" -> { continue; }
				case "visualize_sky_light_levels" -> { continue; }
				case "visualize_solid_faces" -> { continue; }
				case "visualize_chunks_on_server" -> { continue; }
				case "visualize_sky_light_sections" -> { continue; }
				case "chunk_section_visibility" -> { continue; }
				case "visualize_environment_attribute" -> { continue; }
				default -> { return false; }
			}
		}

		// Means it's safe, as if it were empty
		return true;
	}

	public List<DebugRenderType> getEnabledRenderers()
	{
		return this.enabledRenderers;
	}

	public boolean isDebugRendererEnabled(DebugRenderType type)
	{
		return this.enabledRenderers.contains(type);
	}

	public void setDebugRenderer(DebugRenderType type, boolean toggle)
	{
		MiniHUD.debugLog("DebugDataManager#setDebugRenderer: type [{}] -> [{}]", type.getName(), toggle);
		type.toggleSharedConstant(toggle);

		if (toggle)
		{
			this.enabledRenderers.add(type);
		}
		else
		{
			this.enabledRenderers.remove(type);
		}
	}

	public void toggleDebugRenderer(DebugRenderType type, boolean toggle)
	{
		this.setDebugRenderer(type, toggle);
		type.getCallback().setBooleanValue(toggle);
	}

	public boolean isDebugRenderingEnabled()
	{
		boolean result = this.enabledRenderers.contains(DebugRenderType.DEBUG_ENABLED);
		boolean config = RendererToggle.DEBUG_DATA_MAIN_TOGGLE.getBooleanValue();

		if (config != result)
		{
			this.toggleDebugRendering(config);
			result = config;
		}

		return result;
	}

	public void toggleDebugRendering(boolean toggle)
	{
		this.setDebugRenderer(DebugRenderType.DEBUG_ENABLED, toggle);
		this.reloadDebugRenderer();
	}

	public void onConfigSync()
	{
		boolean changed = false;

		for (DebugRenderType entry : DebugRenderType.VALUES)
		{
			boolean config = entry.getCallback().getBooleanValue();
			boolean enabled = this.isDebugRendererEnabled(entry);

			if (config != enabled)
			{
				this.setDebugRenderer(entry, config);
				changed = true;
			}
		}

		if (changed)
		{
			this.reloadDebugRenderer();
		}
	}

	public void reloadDebugRenderer()
	{
		if (this.mc.getConnection() != null)
		{
			((IMixinClientPacketListener) this.mc.getConnection())
					.minihud_getDebugManager().clear();
		}

		this.mc.levelExtractor.debugRenderer.refreshRendererList();
	}

	public void setIsServuxServer()
    {
        this.servuxServer = true;
        if (this.hasInValidServux)
        {
            this.hasInValidServux = false;
        }
    }

    public void setServuxVersion(String ver)
    {
        if (ver != null && !ver.isEmpty())
        {
            this.servuxVersion = ver;
        }
        else
        {
            this.servuxVersion = "unknown";
        }
    }

    public String getServuxVersion()
    {
        if (this.hasServuxServer())
        {
            return this.servuxVersion;
        }

        return "not_connected";
    }

    public boolean hasServuxServer() { return this.servuxServer; }

    public void registerDebugService()
    {
        this.shouldRegisterDebugService = true;

        if (!this.hasServuxServer() && !DataStorage.getInstance().hasIntegratedServer() && !this.hasInValidServux)
        {
			// NO-OP
        }
        else
        {
            this.shouldRegisterDebugService = false;
        }
    }

    public void requestMetadata()
    {
        if (this.shouldRegisterDebugService)
        {
            if (!this.hasServuxServer() && !DataStorage.getInstance().hasIntegratedServer() && !this.hasInValidServux)
            {
				// NO-OP
            }
        }
    }

	public void updateMetadata()
	{
		if (this.shouldRegisterDebugService)
		{
			if (this.hasServuxServer() && !DataStorage.getInstance().hasIntegratedServer() && !this.hasInValidServux)
			{
				// NO-OP
			}
		}
	}

	private ListTag toNbtList()
	{
		ListTag list = new ListTag();

		this.enabledRenderers.forEach(
				(type) ->
				{
					list.add(DebugRenderType.CODEC.encodeStart(NbtOps.INSTANCE, type).getOrThrow());
				}
		);

		return list;
	}

	private void fromNbtList(@Nonnull ListTag list)
	{
		if (list.isEmpty())
		{
			return;
		}

		List<DebugRenderType> received = new ArrayList<>();

		for (Tag entry : list)
		{
			try
			{
				DebugRenderType type = DebugRenderType.CODEC.parse(NbtOps.INSTANCE, entry).getOrThrow();

				if (type != null)
				{
					received.add(type);

					if (!this.isDebugRenderingEnabled())
					{
						this.toggleDebugRendering(true);
					}

					this.toggleDebugRenderer(type, true);
				}
			}
			catch (Exception err)
			{
				MiniHUD.LOGGER.warn("debug_data#fromNbtList: Exception decoding Nbt List; {}", err.getLocalizedMessage());
			}
		}
	}

	/**
	 * Resync stored Types
	 * @param list -
	 */
	private void resyncFromList(List<DebugRenderType> list)
	{
		List<DebugRenderType> disable = new ArrayList<>();

		this.enabledRenderers.forEach(
				(type) ->
				{
					if (!list.contains(type))
					{
						disable.add(type);
					}
				}
		);

		// Remove entries not in received list
		for (DebugRenderType entry : disable)
		{
			this.toggleDebugRenderer(entry, false);
		}
	}

    public void unregisterDebugService()
    {
        if (this.hasServuxServer() || !RendererToggle.DEBUG_DATA_MAIN_TOGGLE.getBooleanValue())
        {
            this.servuxServer = false;
            if (!this.hasInValidServux)
            {
                MiniHUD.debugLog("DebugDataManager#unregisterDebugService(): for {}", this.servuxVersion != null ? this.servuxVersion : "<unknown>");

				// NO-OP
            }
        }
        this.shouldRegisterDebugService = false;
    }

    public boolean isEnabled()
    {
        return RendererToggle.DEBUG_DATA_MAIN_TOGGLE.getBooleanValue() &&
                DataStorage.getInstance().hasIntegratedServer();
    }
}
