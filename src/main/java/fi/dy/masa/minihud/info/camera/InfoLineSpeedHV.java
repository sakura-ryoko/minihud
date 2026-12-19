package fi.dy.masa.minihud.info.camera;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import fi.dy.masa.minihud.Reference;
import fi.dy.masa.minihud.config.Configs;
import fi.dy.masa.minihud.config.InfoToggle;
import fi.dy.masa.minihud.info.InfoLine;
import fi.dy.masa.minihud.info.InfoLineContext;
import fi.dy.masa.minihud.util.SpeedUnits;

public class InfoLineSpeedHV extends InfoLine
{
    private static final String SPEED_KEY = Reference.MOD_ID+".info_line.speed_hv_";

    public InfoLineSpeedHV(InfoToggle type)
    {
        super(type);
    }

    public InfoLineSpeedHV()
    {
        this(InfoToggle.SPEED_HV);
    }

    @Override
    public boolean succeededType() { return false; }

    @Override
    public List<Entry> parse(@Nonnull InfoLineContext ctx)
    {
        if (ctx.world() == null) return null;

        return ctx.ent() != null ? this.parseEnt(ctx.world(), ctx.ent()) : null;
    }

    @Override
    public List<Entry> parseEnt(@Nonnull Level world, @Nonnull Entity ent)
    {
	    SpeedUnits speedUnits = (SpeedUnits) Configs.Generic.SPEED_UNITS.getOptionListValue();
        List<Entry> list = new ArrayList<>();
	    double horiz;
	    double dy;

	    if (Configs.Generic.SPEED_AVERAGE.getBooleanValue())
	    {
		    int window = Configs.Generic.SPEED_AVERAGE_TICKS.getIntegerValue();
		    horiz = this.getData().getSpeedTracker().getAverageHorizontalSpeedBpt(window);
		    dy = this.getData().getSpeedTracker().getAverageDeltaY(window);
	    }
	    else
	    {
		    double dx = ent.getX() - ent.xOld;
		    dy = ent.getY() - ent.yOld;
		    double dz = ent.getZ() - ent.zOld;
		    horiz = Math.sqrt(dx * dx + dz * dz);
	    }

	    list.add(this.translate(SPEED_KEY+speedUnits.suffix,
	                            speedUnits.convert(horiz * 20),
	                            speedUnits.convert(dy * 20)
	    ));

        return list;
    }
}
