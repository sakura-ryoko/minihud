package fi.dy.masa.minihud.gui.widgets;

import java.util.List;

import net.minecraft.client.input.MouseButtonEvent;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.ButtonOnOff;
import fi.dy.masa.malilib.gui.button.IButtonActionHandler;
import fi.dy.masa.malilib.gui.widgets.WidgetListEntryBase;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.GuiUtils;
import fi.dy.masa.malilib.util.StringUtils;
import fi.dy.masa.minihud.gui.GuiShapeEditor;
import fi.dy.masa.minihud.gui.GuiShapesExport;
import fi.dy.masa.minihud.renderer.shapes.ShapeBase;
import fi.dy.masa.minihud.renderer.shapes.ShapeManager;

public class WidgetShapeEntry extends WidgetListEntryBase<ShapeBase>
{
    private final WidgetListShapes parent;
    private final ShapeBase shape;
    private final List<String> hoverLines;
    private final boolean isOdd;
    private final int buttonsStartX;

    public WidgetShapeEntry(int x, int y, int width, int height, boolean isOdd,
            ShapeBase shape, int listIndex, WidgetListShapes parent)
    {
        super(x, y, width, height, shape, listIndex);

        this.shape = shape;
        this.hoverLines = shape.getWidgetHoverLines();
        this.isOdd = isOdd;
        this.parent = parent;
        y += 1;

        int posX = x + width - 2;

        posX -= this.addButton(posX, y, Type.REMOVE);
	    posX -= this.addButton(posX, y, Type.EXPORT);
        posX -= this.createButtonOnOff(posX, y, this.shape.isEnabled(), Type.ENABLED);
        posX -= this.addButton(posX, y, Type.CONFIGURE);

        this.buttonsStartX = posX;
    }

    protected int addButton(int x, int y, Type type)
    {
        ButtonGeneric button = new ButtonGeneric(x, y, -1, true, type.getDisplayName());
        this.addButton(button, new ButtonListener(type, this));

        return button.getWidth() + 1;
    }

    private int createButtonOnOff(int xRight, int y, boolean isCurrentlyOn, Type type)
    {
        ButtonOnOff button = new ButtonOnOff(xRight, y, -1, true, type.getTranslationKey(), isCurrentlyOn);
        this.addButton(button, new ButtonListener(type, this));

        return button.getWidth() + 2;
    }

    @Override
    public boolean canSelectAt(MouseButtonEvent click)
    {
        return super.canSelectAt(click) && click.x() < this.buttonsStartX;
    }

    @Override
    public void render(GuiContext ctx, boolean selected)
    {
        boolean shapeSelected = ShapeManager.INSTANCE.getSelectedShape() == this.entry;

        // Draw a lighter background for the hovered and the selected entry
        if (selected || shapeSelected || this.isSelected() || this.isMouseOver(ctx.mouseX(), ctx.mouseY()))
        {
//            RenderUtils.drawRect(ctx, this.x, this.y, this.width, this.height, 0x70FFFFFF);
	        ctx.drawRect(this.x, this.y, this.width, this.height, 0x70FFFFFF);
        }
        else if (this.isOdd)
        {
//            RenderUtils.drawRect(ctx, this.x, this.y, this.width, this.height, 0x20FFFFFF);
	        ctx.drawRect(this.x, this.y, this.width, this.height, 0x20FFFFFF);
        }
        // Draw a slightly lighter background for even entries
        else
        {
//	        RenderUtils.drawRect(ctx, this.x, this.y, this.width, this.height, 0x50FFFFFF);
	        ctx.drawRect(this.x, this.y, this.width, this.height, 0x50FFFFFF);
        }

        if (shapeSelected || this.isSelected())
        {
//	        RenderUtils.drawOutline(ctx, this.x, this.y, this.width, this.height, 0xFFE0E0E0);
	        ctx.drawOutline(this.x, this.y, this.width, this.height, 0xFFE0E0E0);
        }

        String name = this.shape.getDisplayName();
        this.drawString(ctx, this.x + 4, this.y + 7, 0xFFFFFFFF, name);

        super.render(ctx, selected);
    }

    @Override
    public void postRenderHovered(GuiContext ctx, boolean selected)
    {
        super.postRenderHovered(ctx, selected);

        if (ctx.mouseX() >= this.x && ctx.mouseX() < this.buttonsStartX && ctx.mouseY() >= this.y && ctx.mouseY() <= this.y + this.height)
        {
//            RenderUtils.drawHoverText(ctx, ctx.mouseX(), ctx.mouseY(), this.hoverLines);
            ctx.drawHoverText(ctx.mouseX(), ctx.mouseY(), this.hoverLines);
        }
    }

	private record ButtonListener(Type type, WidgetShapeEntry widget) implements IButtonActionHandler
	{
		@Override
		public boolean handleAction(ButtonBase button, int mouseButton)
		{
			if (this.type == Type.CONFIGURE)
			{
				GuiShapeEditor gui = new GuiShapeEditor(this.widget.shape);
				gui.setParent(GuiUtils.getCurrentScreen());
				GuiBase.openGui(gui);
				return true;
			}
			else if (this.type == Type.ENABLED)
			{
				this.widget.shape.toggleEnabled();
				this.widget.parent.refreshEntries();
				return true;
			}
			else if (this.type == Type.EXPORT)
			{
				GuiShapesExport gui = new GuiShapesExport(this.widget().shape);
				gui.setParent(GuiUtils.getCurrentScreen());
				GuiBase.openGui(gui);
				return true;
			}
			else if (this.type == Type.REMOVE)
			{
				ShapeManager.INSTANCE.removeShape(this.widget.shape);
				this.widget.parent.refreshEntries();
				return true;
			}

			return false;
		}
	}

	public enum Type
	{
		CONFIGURE   ("minihud.gui.button.configure"),
		ENABLED     ("minihud.gui.button.shape_entry.enabled"),
		EXPORT      ("minihud.gui.button.export"),
		REMOVE      ("minihud.gui.button.remove");

		private final String translationKey;

		Type(String translationKey)
		{
			this.translationKey = translationKey;
		}

		public String getTranslationKey()
		{
			return this.translationKey;
		}

		public String getDisplayName(Object... args)
		{
			return StringUtils.translate(this.translationKey, args);
		}
	}
}
