package fi.dy.masa.minihud.info.generic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.annotation.Nonnull;

import net.minecraft.client.gui.components.debug.DebugFact;

import fi.dy.masa.minihud.Reference;
import fi.dy.masa.minihud.config.InfoToggle;
import fi.dy.masa.minihud.info.InfoLine;
import fi.dy.masa.minihud.info.InfoLineContext;

public class InfoLineChunkSectionsFull extends InfoLine
{
    private static final String CHUNKS_KEY = Reference.MOD_ID+".info_line.";

    public InfoLineChunkSectionsFull(InfoToggle type)
    {
        super(type);
    }

    public InfoLineChunkSectionsFull()
    {
        this(InfoToggle.CHUNK_SECTIONS_FULL);
    }

    @Override
    public boolean succeededType() { return false; }

    @Override
    public List<Entry> parse(@Nonnull InfoLineContext ctx)
    {
        List<Entry> list = new ArrayList<>();

        if (this.getClientWorld() == null)
        {
            return null;
        }

	    AtomicReference<String> str = new AtomicReference<>();

        mc().levelExtractor.sectionStatistics(
                (name, f) ->
                {
                    DebugFact fact = new DebugFact();
                    f.accept(fact);
                    str.set(name+": "+fact.result().getString());
                    list.add(new Entry(name, str.get()));
                }
        );

        return list;
    }
}
