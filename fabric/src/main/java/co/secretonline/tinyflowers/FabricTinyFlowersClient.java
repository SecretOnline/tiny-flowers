package co.secretonline.tinyflowers;

import co.secretonline.tinyflowers.renderer.blockentity.ModBlockEntityRenderers;
import co.secretonline.tinyflowers.renderer.item.ModSelectItemModelProperties;
import co.secretonline.tinyflowers.resources.FabricFlowerModelDataLoader;
import co.secretonline.tinyflowers.resources.FabricFlowerModelLoadingPlugin;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.impl.client.model.loading.ModelLoadingPluginManager;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;

public class FabricTinyFlowersClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModBlockEntityRenderers.initialize();
		ModSelectItemModelProperties.initialize();

		ModelLoadingPluginManager.registerPlugin(new FabricFlowerModelDataLoader(), new FabricFlowerModelLoadingPlugin());
	}
}
