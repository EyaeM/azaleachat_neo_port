package site.remlit.azaleachat.subscriber;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import site.remlit.azaleachat.Config;
import site.remlit.azaleachat.service.ChannelService;

public final class ModConfigEventSubscriber {
	public static void register(IEventBus modEventBus) {
		modEventBus.register(new ModConfigEventSubscriber());
	}

	@SubscribeEvent
	public void onEvent(ModConfigEvent event) {
		Config.loadConfig();

		ChannelService.clearChannels();
		ChannelService.setupChannels();
	}
}
