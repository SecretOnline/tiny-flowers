package co.secretonline.tinyflowers.platform;

import co.secretonline.tinyflowers.TinyFlowers;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class NeoForgeClientRegistryHelper implements ClientRegistryHelper {
	public static final DeferredRegister<BlockEntityRendererProvider<?, ?>> BLOCK_ENTITY_RENDERER = DeferredRegister.create(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, TinyFlowers.MOD_ID);
	public static final DeferredRegister<SelectItemModelProperty.Type<?, ?>> SELECT_ITEM_PROPERTY_TYPE = DeferredRegister.create(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, TinyFlowers.MOD_ID);

	public void registerToBus(IEventBus modBus) {
		BLOCK_ENTITY_RENDERER.register(modBus);
		SELECT_ITEM_PROPERTY_TYPE.register(modBus);
	}

	@SuppressWarnings("unchecked")
	private static <T> DeferredRegister<T> deferredRegisterFor(Registry<T> registry) {
		if (registryEquals(registry, BuiltInClientRegistries.BLOCK_ENTITY_RENDERER)) {
			return (DeferredRegister<T>) BLOCK_ENTITY_RENDERER;
		}
		if (registryEquals(registry, BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE)) {
			return (DeferredRegister<T>) SELECT_ITEM_PROPERTY_TYPE;
		}

		throw new IllegalArgumentException("No registry linked in NeoForge to register type: " + registry.key());
	}

	private static boolean registryEquals(Registry<?> a, Registry<?> b) {
		return a.key().registry().equals(b.key().registry()) && a.key().identifier().equals(b.key().identifier());
	}

	@Override
	public <T, U extends T> DeferredRegistryObject<U> register(Registry<T> objRegistry, Identifier id, Supplier<U> objSupplier) {
		DeferredRegister<T> registry = deferredRegisterFor(objRegistry);
		return new NeoForgeDeferredRegistryObject<>(registry.register(id.getPath(), objSupplier));
	}

	public static class NeoForgeDeferredRegistryObject<T> implements DeferredRegistryObject<T> {

		private final Supplier<T> supplier;

		public NeoForgeDeferredRegistryObject(Supplier<T> supplier) {
			this.supplier = supplier;
		}

		public T get() {
			return this.supplier.get();
		}
	}
}
