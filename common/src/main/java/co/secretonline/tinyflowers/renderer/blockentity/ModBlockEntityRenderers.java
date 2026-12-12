package co.secretonline.tinyflowers.renderer.blockentity;

import co.secretonline.tinyflowers.TinyFlowers;
import co.secretonline.tinyflowers.block.entity.TinyFlowerPotBlockEntity;
import co.secretonline.tinyflowers.block.entity.TinyGardenBlockEntity;
import co.secretonline.tinyflowers.platform.ClientServiceLoader;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import java.util.function.Supplier;

public class ModBlockEntityRenderers {
	public static final Supplier<BlockEntityRendererProvider<TinyGardenBlockEntity, TinyGardenBlockEntityRenderState>> TINY_GARDEN_BLOCK_ENTITY_RENDERER = ClientServiceLoader.REGISTRY.register(
		BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
		TinyFlowers.id("tiny_garden"),
		()-> TinyGardenBlockEntityRenderer::new);

	public static final Supplier<BlockEntityRendererProvider<TinyFlowerPotBlockEntity, TinyFlowerPotBlockEntityRenderState>> TINY_FLOWER_POT_BLOCK_ENTITY_RENDERER = ClientServiceLoader.REGISTRY.register(
		BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
		TinyFlowers.id("tiny_flower_pot"),
		()-> TinyFlowerPotBlockEntityRenderer::new);

	public static void initialize() {
	}
}
