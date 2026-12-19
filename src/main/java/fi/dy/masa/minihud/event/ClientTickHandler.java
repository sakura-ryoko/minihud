package fi.dy.masa.minihud.event;

import net.minecraft.client.Minecraft;

import fi.dy.masa.malilib.interfaces.IClientTickHandler;
import fi.dy.masa.minihud.util.DataStorage;

public class ClientTickHandler implements IClientTickHandler
{
    @Override
    public void onClientTick(Minecraft mc)
    {
        DataStorage.getInstance().tickSpeedTracker(mc);

        if (mc.level != null && mc.player != null)
        {
            RenderHandler.getInstance().updateData(mc);
        }
    }
}
