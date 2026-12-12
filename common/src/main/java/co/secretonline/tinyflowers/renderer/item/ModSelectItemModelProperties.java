package co.secretonline.tinyflowers.renderer.item;

import co.secretonline.tinyflowers.TinyFlowers;
import co.secretonline.tinyflowers.item.component.TinyFlowerComponent;
import co.secretonline.tinyflowers.platform.ClientServiceLoader;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;

import java.util.function.Supplier;

public class ModSelectItemModelProperties {

	public static final Supplier<SelectItemModelProperty.Type<TinyFlowerProperty, TinyFlowerComponent>> TINY_GARDEN_BLOCK_ENTITY_RENDERER = ClientServiceLoader.REGISTRY.register(
		BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE,
		TinyFlowers.id("tiny_flower"),
		() -> TinyFlowerProperty.TYPE);

	public static void initialize() {
	}
}
