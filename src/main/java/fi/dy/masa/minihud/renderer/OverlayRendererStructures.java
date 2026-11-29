package fi.dy.masa.minihud.renderer;

import java.util.ArrayList;
import java.util.List;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableList;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;

import fi.dy.masa.malilib.render.MaLiLibPipelines;
import fi.dy.masa.malilib.util.data.Color4f;
import fi.dy.masa.malilib.util.position.IntBoundingBox;
import fi.dy.masa.malilib.util.position.Vec3d;
import fi.dy.masa.minihud.MiniHUD;
import fi.dy.masa.minihud.config.Configs;
import fi.dy.masa.minihud.config.RendererToggle;
import fi.dy.masa.minihud.config.StructureToggle;
import fi.dy.masa.minihud.util.DataStorage;
import fi.dy.masa.minihud.util.MiscUtils;
import fi.dy.masa.minihud.util.StructureData;
import fi.dy.masa.minihud.util.StructureType;

public class OverlayRendererStructures extends OverlayRendererBase
{
    public static final OverlayRendererStructures INSTANCE = new OverlayRendererStructures();
    private List<StructureData> structures;
    private boolean hasData;
	private boolean renderOutlines;
	private boolean needsUpdate;

    private OverlayRendererStructures()
    {
        this.structures = new ArrayList<>();
        this.hasData = false;
		this.renderOutlines = false;
	    this.useCulling = false;
		this.needsUpdate = true;
    }

    @Override
    public String getName()
    {
        return "Structures";
    }

    @Override
    public boolean shouldRender(Minecraft mc)
    {
        if (!RendererToggle.OVERLAY_STRUCTURE_MAIN_TOGGLE.getBooleanValue())
        {
            return false;
        }

        for (StructureType type : StructureType.VALUES)
        {
            if (type.isEnabled())
            {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean needsUpdate(Entity entity, Minecraft mc)
    {
        int hysteresis = 16;

        return DataStorage.getInstance().structureRendererNeedsUpdate() || this.needsUpdate ||
               Math.abs(entity.getX() - this.lastUpdatePos.getX()) > hysteresis ||
               Math.abs(entity.getY() - this.lastUpdatePos.getY()) > hysteresis ||
               Math.abs(entity.getZ() - this.lastUpdatePos.getZ()) > hysteresis;
    }

    @Override
    public void update(Vec3d cameraPos, Entity entity, Minecraft mc, ProfilerFiller profiler)
    {
        int maxRange = (mc.options.renderDistance().get() + 4) * 16;
        this.structures = this.getStructuresToRender(this.lastUpdatePos, maxRange);
        this.hasData = !this.structures.isEmpty();
        this.renderThrough = Configs.Generic.STRUCTURES_RENDER_THROUGH.getBooleanValue();
		this.renderOutlines = Configs.Generic.STRUCTURES_RENDER_OUTLINES.getBooleanValue();

        if (this.hasData())
        {
            this.render(cameraPos, mc, profiler);
        }

		this.needsUpdate = false;
    }

    @Override
    public boolean hasData()
    {
        return this.hasData && !this.structures.isEmpty();
    }

    @Override
    protected void allocateBuffers(boolean useOutlines)
    {
        this.clearBuffers();
        this.renderObjects.add(new RenderObjectVbo(() -> this.getName()+" Main Quads",  MaLiLibPipelines.POSITION_COLOR_TRANSLUCENT_LEQUAL_DEPTH_OFFSET_1, 0));
        this.renderObjects.add(new RenderObjectVbo(() -> this.getName()+" Components",  MaLiLibPipelines.POSITION_COLOR_MASA_NO_DEPTH, 0));

		if (this.renderOutlines)
		{
			this.renderObjects.add(new RenderObjectVbo(() -> this.getName() + " Main Outlines", MaLiLibPipelines.DEBUG_LINES_TRANSLUCENT_OFFSET_1, 0));
			this.renderObjects.add(new RenderObjectVbo(() -> this.getName() + " Component Outlines", MaLiLibPipelines.DEBUG_LINES_MASA_SIMPLE_LEQUAL_DEPTH, 0));
		}
    }

    @Override
    public void render(Vec3d cameraPos, Minecraft mc, ProfilerFiller profiler)
    {
        this.allocateBuffers();
        this.renderStructureMain(cameraPos, mc, profiler);
        this.renderStructureComponents(cameraPos, mc, profiler);

		if (this.renderOutlines)
		{
			this.renderStructureMainOutlines(cameraPos, mc, profiler);
			this.renderStructureComponentOutlines(cameraPos, mc, profiler);
		}
    }

    private void renderStructureMain(Vec3d cameraPos, Minecraft mc, ProfilerFiller profiler)
    {
        if (mc.level == null || mc.player == null)
        {
            return;
        }

        profiler.push("structure_main_quads");
        RenderObjectVbo ctx = this.renderObjects.getFirst();
        BufferBuilder builder = ctx.start(() -> "minihud:structure/main_quads", this.renderThrough ? MaLiLibPipelines.MINIHUD_SHAPE_NO_DEPTH_OFFSET : MaLiLibPipelines.MINIHUD_SHAPE_OFFSET_NO_CULL, 0);

        for (StructureData structure : this.structures)
        {
            StructureToggle toggle = structure.getStructureType().getToggle();
            Color4f mainColor = toggle.getColorMain().getColor();
            IntBoundingBox bb = structure.getBoundingBox();

            RenderUtils.drawBoxQuads(bb, cameraPos, mainColor, builder);
        }

        try
        {
            MeshData meshData = builder.build();

            if (meshData != null)
            {
                ctx.upload(meshData, this.shouldResort);

                if (this.shouldResort)
                {
                    ctx.startResorting(meshData, ctx.createVertexSorter(cameraPos.toVanilla()));
                }

                meshData.close();
            }
        }
        catch (Exception err)
        {
            MiniHUD.LOGGER.error("OverlayRendererStructures#renderStructureMainQuads(): Exception; {}", err.getMessage());
        }

        profiler.pop();
    }

	private void renderStructureMainOutlines(Vec3d cameraPos, Minecraft mc, ProfilerFiller profiler)
	{
		if (mc.level == null || mc.player == null)
		{
			return;
		}

		final boolean useFakeLines = this.glLineWidth > 1.0f;
		profiler.push("structure_main_outlines");
		RenderObjectVbo ctx = this.renderObjects.get(2);
		BufferBuilder builder = ctx.start(() -> "minihud:structure/main_outlines",
										  useFakeLines
										  ? this.renderThrough
										    ? MaLiLibPipelines.FAKE_LINES_TRANSLUCENT_NO_DEPTH
										    : MaLiLibPipelines.FAKE_LINES_TRANSLUCENT_LEQUAL_DEPTH
										  : this.renderThrough
										    ? MaLiLibPipelines.DEBUG_LINES_MASA_SIMPLE_NO_DEPTH_NO_CULL
										    : MaLiLibPipelines.DEBUG_LINES_MASA_SIMPLE_LEQUAL_DEPTH,
		                                  0);

		for (StructureData structure : this.structures)
		{
			Color4f mainColor = Color4f.WHITE;

			if (!Configs.Generic.STRUCTURES_RENDER_OUTLINES_WHITE.getBooleanValue())
			{
				StructureToggle toggle = structure.getStructureType().getToggle();
				mainColor = Color4f.fromColor(toggle.getColorMain().getColor(), 0xFF);
			}

			IntBoundingBox bb = structure.getBoundingBox();

			if (useFakeLines)
			{
				RenderUtils.drawBoxFakeOutlines(bb, cameraPos, mainColor, this.glLineWidth, builder);
			}
			else
			{
				RenderUtils.drawBoxOutlines(bb, cameraPos, mainColor, this.glLineWidth, builder);
			}
		}

		try
		{
			MeshData meshData = builder.build();

			if (meshData != null)
			{
				ctx.upload(meshData, this.shouldResort);

				if (this.shouldResort)
				{
					ctx.startResorting(meshData, ctx.createVertexSorter(cameraPos.toVanilla()));
				}

				meshData.close();
			}
		}
		catch (Exception err)
		{
			MiniHUD.LOGGER.error("OverlayRendererStructures#renderStructureMainOutlines(): Exception; {}", err.getMessage());
		}

		profiler.pop();
	}

	private void renderStructureComponents(Vec3d cameraPos, Minecraft mc, ProfilerFiller profiler)
    {
        if (mc.level == null || mc.player == null)
        {
            return;
        }

        profiler.push("structure_component_quads");
        RenderObjectVbo ctx = this.renderObjects.get(1);
        BufferBuilder builder = ctx.start(() -> "minihud:structure/component_quads", this.renderThrough ? MaLiLibPipelines.MINIHUD_SHAPE_NO_DEPTH_OFFSET : MaLiLibPipelines.MINIHUD_SHAPE_OFFSET_NO_CULL, 0);

        for (StructureData structure : this.structures)
        {
            StructureToggle toggle = structure.getStructureType().getToggle();
            Color4f componentColor = toggle.getColorComponents().getColor();
            ImmutableList<IntBoundingBox> components = structure.getComponents();

            if (!components.isEmpty())
            {
                if (components.size() > 1 || !MiscUtils.areBoxesEqual(components.getFirst(), structure.getBoundingBox()))
                {
                    for (IntBoundingBox bb : components)
                    {
                        RenderUtils.drawBoxQuads(bb, cameraPos, componentColor, builder);
                    }
                }
            }
        }

        try
        {
            MeshData meshData = builder.build();

            if (meshData != null)
            {
                ctx.upload(meshData, this.shouldResort);

                if (this.shouldResort)
                {
                    ctx.startResorting(meshData, ctx.createVertexSorter(cameraPos.toVanilla()));
                }

                meshData.close();
            }
        }
        catch (Exception err)
        {
            MiniHUD.LOGGER.error("OverlayRendererStructures#renderStructureComponents(): Exception; {}", err.getMessage());
        }

        profiler.pop();
    }

	private void renderStructureComponentOutlines(Vec3d cameraPos, Minecraft mc, ProfilerFiller profiler)
	{
		if (mc.level == null || mc.player == null)
		{
			return;
		}

		final boolean useFakeLines = this.glLineWidth > 1.0f;
		profiler.push("structure_component_outlines");
		RenderObjectVbo ctx = this.renderObjects.get(3);
		BufferBuilder builder = ctx.start(() -> "minihud:structure/component_outlines",
		                                  useFakeLines
		                                  ? this.renderThrough
		                                    ? MaLiLibPipelines.FAKE_LINES_TRANSLUCENT_NO_DEPTH
		                                    : MaLiLibPipelines.FAKE_LINES_TRANSLUCENT_LEQUAL_DEPTH
		                                  : this.renderThrough
		                                    ? MaLiLibPipelines.DEBUG_LINES_MASA_SIMPLE_NO_DEPTH_NO_CULL
		                                    : MaLiLibPipelines.DEBUG_LINES_MASA_SIMPLE_LEQUAL_DEPTH,
		                                  0);

		for (StructureData structure : this.structures)
		{
			Color4f componentColor = Color4f.WHITE;

			if (!Configs.Generic.STRUCTURES_RENDER_OUTLINES_WHITE.getBooleanValue())
			{
				StructureToggle toggle = structure.getStructureType().getToggle();
				componentColor = Color4f.fromColor(toggle.getColorComponents().getColor(), 0xFF);
			}

			ImmutableList<IntBoundingBox> components = structure.getComponents();

			if (!components.isEmpty())
			{
				if (components.size() > 1 || !MiscUtils.areBoxesEqual(components.getFirst(), structure.getBoundingBox()))
				{
					for (IntBoundingBox bb : components)
					{
						if (useFakeLines)
						{
							RenderUtils.drawBoxFakeOutlines(bb, cameraPos, componentColor, this.glLineWidth, builder);
						}
						else
						{
							RenderUtils.drawBoxOutlines(bb, cameraPos, componentColor, this.glLineWidth, builder);
						}
					}
				}
			}
		}

		try
		{
			MeshData meshData = builder.build();

			if (meshData != null)
			{
				ctx.upload(meshData, this.shouldResort);

				if (this.shouldResort)
				{
					ctx.startResorting(meshData, ctx.createVertexSorter(cameraPos.toVanilla()));
				}

				meshData.close();
			}
		}
		catch (Exception err)
		{
			MiniHUD.LOGGER.error("OverlayRendererStructures#renderStructureComponentOutlines(): Exception; {}", err.getMessage());
		}

		profiler.pop();
	}

	@Override
    public void reset()
    {
        super.reset();
        this.structures.clear();
    }

	public void setNeedsUpdate()
	{
		this.needsUpdate = true;
	}

	private List<StructureData> getStructuresToRender(BlockPos playerPos, int maxRange)
    {
        ArrayListMultimap<StructureType, StructureData> structures = DataStorage.getInstance().getCopyOfStructureDataWithinRange(playerPos, maxRange);
        List<StructureData> data = new ArrayList<>();

        for (StructureType type : structures.keySet())
        {
            if (!type.isEnabled())
            {
                continue;
            }

            data.addAll(structures.get(type));
        }

        return data;
    }
}
