package co.secretonline.tinyflowers;

import co.secretonline.tinyflowers.platform.ClientServiceLoader;
import co.secretonline.tinyflowers.platform.NeoForgeClientRegistryHelper;
import co.secretonline.tinyflowers.renderer.blockentity.ModBlockEntityRenderers;
import co.secretonline.tinyflowers.renderer.item.ModSelectItemModelProperties;
import co.secretonline.tinyflowers.resources.NeoForgeTinyFlowerResourceLoader;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.resources.VanillaClientListeners;

@Mod(value = TinyFlowers.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = TinyFlowers.MOD_ID, value = Dist.CLIENT)
public class NeoForgeTinyFlowersClient {
	private static final NeoForgeTinyFlowerResourceLoader tinyFlowerResourceLoader = new NeoForgeTinyFlowerResourceLoader();

	public NeoForgeTinyFlowersClient(IEventBus modBus) {
		ModBlockEntityRenderers.initialize();
		ModSelectItemModelProperties.initialize();

		if (ClientServiceLoader.REGISTRY instanceof NeoForgeClientRegistryHelper neoForgeRegistryHelper) {
			neoForgeRegistryHelper.registerToBus(modBus);
		} else {
			throw new NullPointerException("Registry helper was not for NeoForge");
		}
	}

	@SubscribeEvent
	public static void registerResourceLoader(AddClientReloadListenersEvent event) {
		Identifier flowerModelReload = TinyFlowers.id("flower_models");
		event.addListener(flowerModelReload, NeoForgeTinyFlowersClient.tinyFlowerResourceLoader);
		event.addDependency(flowerModelReload, VanillaClientListeners.MODELS);
	}

	@SubscribeEvent
	public static void registerStandaloneModels(ModelEvent.RegisterStandalone event) {
		NeoForgeTinyFlowersClient.tinyFlowerResourceLoader.registerModels(event);
	}
}
