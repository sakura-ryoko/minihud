package fi.dy.masa.minihud.mixin.network;

import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fi.dy.masa.minihud.config.Configs;
import fi.dy.masa.minihud.data.EntityDataManager;

@Mixin(ClientCommonPacketListenerImpl.class)
public class MixinClientCommonPacketListenerImpl
{
	@Inject(method = "handleCommands", at = @At("RETURN"))
	private void minihud_onCommandTree(CallbackInfo ci)
	{
		if (Configs.Generic.ENTITY_DATA_SYNC_BACKUP.getBooleanValue())
		{
			// when the player becomes OP, the server sends the command tree to the client
			EntityDataManager.getInstance().resetOpCheck();
		}
	}
}
