package fi.dy.masa.minihud.gui;

import java.nio.file.Path;
import javax.annotation.Nullable;

import net.minecraft.resources.Identifier;

import fi.dy.masa.malilib.gui.interfaces.IFileBrowserIconProvider;
import fi.dy.masa.malilib.gui.interfaces.IGuiIcon;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.minihud.Reference;
import fi.dy.masa.minihud.renderer.shapes.ShapeManager;

public enum Icons implements IGuiIcon, IFileBrowserIconProvider
{
	DUMMY                   ( 0,   0,  0,  0),
	FILE_ICON_SHAPE         ( 0,   0, 12, 12),
	FILE_ICON_DIR           (12,   0, 12, 12),
	FILE_ICON_DIR_UP        (12,  12, 12, 12),
	FILE_ICON_DIR_ROOT      (12,  24, 12, 12),
	FILE_ICON_SEARCH        (12,  36, 12, 12),
	FILE_ICON_CREATE_DIR    (12,  48, 12, 12),
	;

	public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/gui_widgets.png");

	private final int u;
	private final int v;
	private final int w;
	private final int h;

	Icons(int u, int v, int w, int h)
	{
		this.u = u;
		this.v = v;
		this.w = w;
		this.h = h;
	}

	@Override
	public int getWidth()
	{
		return this.w;
	}

	@Override
	public int getHeight()
	{
		return this.h;
	}

	@Override
	public int getU()
	{
		return this.u;
	}

	@Override
	public int getV()
	{
		return this.v;
	}

	@Override
	public void renderAt(GuiContext ctx, int x, int y, boolean enabled, boolean selected)
	{
//		RenderUtils.drawTexturedRect(ctx, this.getTexture(), x, y, this.u, this.v, this.w, this.h, zLevel);
		ctx.drawTexturedRect(this.getTexture(), x, y, this.u, this.v, this.w, this.h);
	}

	@Override
	public Identifier getTexture()
	{
		return TEXTURE;
	}

	@Override
	public IGuiIcon getIconRoot()
	{
		return FILE_ICON_DIR_ROOT;
	}

	@Override
	public IGuiIcon getIconUp()
	{
		return FILE_ICON_DIR_UP;
	}

	@Override
	public IGuiIcon getIconCreateDirectory()
	{
		return FILE_ICON_CREATE_DIR;
	}

	@Override
	public IGuiIcon getIconSearch()
	{
		return FILE_ICON_SEARCH;
	}

	@Override
	public IGuiIcon getIconDirectory()
	{
		return FILE_ICON_DIR;
	}

	@Override
	@Nullable
	public IGuiIcon getIconForFile(Path file)
	{
		if (this == DUMMY)
		{
			return null;
		}

		if (file.getFileName().toString().endsWith(ShapeManager.SHAPE_FILE_EXT) ||
			file.getFileName().toString().endsWith(".shape"))   // Deprecated
		{
			return FILE_ICON_SHAPE;
		}

		return DUMMY;
	}
}
