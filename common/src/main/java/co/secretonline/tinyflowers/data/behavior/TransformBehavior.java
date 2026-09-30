package co.secretonline.tinyflowers.data.behavior;

import co.secretonline.tinyflowers.data.TinyFlowerHolder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public record TransformBehavior(When when, ResourceLocation turnsInto,
																Optional<ParticleDefinition> particles, Optional<Sounds> sounds) implements Behavior {

	@Override
	public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		return this.when().shouldActivate(flowerHolder, index, state, level, pos, random);
	}

	@Override
	public void onActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		flowerHolder.setFlower(index, this.turnsInto());
	}

	@Override
	public boolean hasWorldEffect() {
		return this.particles.isPresent() ||
			this.sounds.isPresent();
	}

	@Override
	public void doWorldEffect(ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, boolean isRandomTick) {
		this.particles.ifPresent(particleDefinition -> particleDefinition.spawnParticles(serverLevel, blockPos, randomSource, isRandomTick));
		this.sounds.ifPresent(sounds -> sounds.play(serverLevel, blockPos, randomSource, isRandomTick));
	}

	public static final MapCodec<TransformBehavior> MAP_CODEC = RecordCodecBuilder
		.mapCodec(instance -> instance
			.group(
				TransformBehavior.When.CODEC.fieldOf("when").forGetter(TransformBehavior::when),
				ResourceLocation.CODEC.fieldOf("turns_into").forGetter(TransformBehavior::turnsInto),
				ParticleDefinition.CODEC.optionalFieldOf("particles").forGetter(TransformBehavior::particles),
				Sounds.CODEC.optionalFieldOf("sounds").forGetter(TransformBehavior::sounds))
			.apply(instance, TransformBehavior::new));

	public MapCodec<TransformBehavior> getMapCodec() {
		return MAP_CODEC;
	}

	public interface When {
		boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random);

		MapCodec<? extends When> getMapCodec();

		Codec<When> CODEC = new LateBoundIdMapper<String, MapCodec<? extends When>>()
			.put("not", WhenNot.MAP_CODEC)
			.put("or", WhenOr.MAP_CODEC)
			.put("and", WhenAnd.MAP_CODEC)
			.put("day_night", WhenDayNight.MAP_CODEC)
			.put("precipitation", WhenPrecipitation.MAP_CODEC)
			.put("moon_phase", WhenMoonPhase.MAP_CODEC)
			.codec(Codec.STRING)
			.dispatch(When::getMapCodec, (mapCodec) -> mapCodec);

		record WhenNot(When condition) implements When {
			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				return !condition.shouldActivate(flowerHolder, index, state, level, pos, random);
			}

			public static final MapCodec<WhenNot> MAP_CODEC = RecordCodecBuilder
				.mapCodec(instance -> instance
					.group(
						Codec.lazyInitialized(() -> When.CODEC).fieldOf("condition").forGetter(WhenNot::condition))
					.apply(instance, WhenNot::new));

			@Override
			public MapCodec<? extends When> getMapCodec() {
				return MAP_CODEC;
			}
		}

		record WhenOr(List<When> conditions) implements When {
			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				for (When condition : conditions) {
					if (condition.shouldActivate(flowerHolder, index, state, level, pos, random)) {
						return true;
					}
				}

				return false;
			}

			public static final MapCodec<WhenOr> MAP_CODEC = RecordCodecBuilder
				.mapCodec(instance -> instance
					.group(
						Codec.lazyInitialized(() -> When.CODEC).listOf().fieldOf("conditions").forGetter(WhenOr::conditions))
					.apply(instance, WhenOr::new));

			@Override
			public MapCodec<? extends When> getMapCodec() {
				return MAP_CODEC;
			}
		}

		record WhenAnd(List<When> conditions) implements When {
			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				for (When condition : conditions) {
					if (!condition.shouldActivate(flowerHolder, index, state, level, pos, random)) {
						return false;
					}
				}

				return true;
			}

			public static final MapCodec<WhenAnd> MAP_CODEC = RecordCodecBuilder
				.mapCodec(instance -> instance
					.group(
						Codec.lazyInitialized(() -> When.CODEC).listOf().fieldOf("conditions").forGetter(WhenAnd::conditions))
					.apply(instance, WhenAnd::new));

			@Override
			public MapCodec<? extends When> getMapCodec() {
				return MAP_CODEC;
			}
		}

		record WhenDayNight(Time time) implements When {

			public enum Time implements StringRepresentable {
				DAY("day"),
				NIGHT("night");

				private final String name;

				Time(String name) {
					this.name = name;
				}

				@Override
				public @NotNull String getSerializedName() {
					return name;
				}

				public static final Codec<Time> CODEC = StringRepresentable.fromEnum(Time::values);
			}

			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				if (level.dimensionType().hasFixedTime()) {
					return false;
				}

				long timeOfDay = level.getDayTime() % 24_000;
				boolean isNight = timeOfDay > 13_000 && timeOfDay < 23_000;

				return isNight
					? time == Time.NIGHT
					: time == Time.DAY;
			}

			public static final MapCodec<WhenDayNight> MAP_CODEC = RecordCodecBuilder
				.mapCodec(instance -> instance
					.group(
						Time.CODEC.fieldOf("time").forGetter(WhenDayNight::time))
					.apply(instance, WhenDayNight::new));

			@Override
			public MapCodec<? extends When> getMapCodec() {
				return MAP_CODEC;
			}
		}

		record WhenPrecipitation(Precipitation precipitation) implements When {

			public enum Precipitation implements StringRepresentable {
				ANY_PRECIPITATION("any"),
				THUNDERSTORM("thunderstorm"),
				RAIN_AT("rain_at"),
				SNOW_AT("snow_at");

				private final String name;

				Precipitation(String name) {
					this.name = name;
				}

				@Override
				public @NotNull String getSerializedName() {
					return name;
				}

				public static final Codec<Precipitation> CODEC = StringRepresentable.fromEnum(Precipitation::values);
			}

			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				if (level.isThundering() && this.precipitation == Precipitation.THUNDERSTORM) {
					return true;
				}
				if (!level.isRaining()) {
					return false;
				}

				if (this.precipitation == Precipitation.ANY_PRECIPITATION) {
					return true;
				}

				Biome.Precipitation precipitationAt = this.precipitationAt(level, pos);
				if (precipitationAt == Biome.Precipitation.RAIN) {
					return this.precipitation == Precipitation.RAIN_AT;
				}
				if (precipitationAt == Biome.Precipitation.SNOW) {
					return this.precipitation == Precipitation.SNOW_AT;
				}

				return false;
			}

			public Biome.Precipitation precipitationAt(ServerLevel level, BlockPos pos) {
				if (!level.isRaining()) {
					return Biome.Precipitation.NONE;
				} else if (!level.canSeeSky(pos)) {
					return Biome.Precipitation.NONE;
				} else if (level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos).getY() > pos.getY()) {
					return Biome.Precipitation.NONE;
				} else {
					Biome biome = level.getBiome(pos).value();
					return biome.getPrecipitationAt(pos);
				}
			}

			public static final MapCodec<WhenPrecipitation> MAP_CODEC = RecordCodecBuilder
				.mapCodec(instance -> instance
					.group(
						Precipitation.CODEC.fieldOf("precipitation").forGetter(WhenPrecipitation::precipitation))
					.apply(instance, WhenPrecipitation::new));

			@Override
			public MapCodec<? extends When> getMapCodec() {
				return MAP_CODEC;
			}
		}

		record WhenMoonPhase(MoonPhase phase) implements When {

			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				if (level.dimensionType().hasFixedTime()) {
					return false;
				}

				MoonPhase worldPhase = MoonPhase.values()[level.getMoonPhase()];
				return worldPhase == phase;
			}

			public static final MapCodec<WhenMoonPhase> MAP_CODEC = RecordCodecBuilder
				.mapCodec(instance -> instance
					.group(
						MoonPhase.CODEC.fieldOf("phase").forGetter(WhenMoonPhase::phase))
					.apply(instance, WhenMoonPhase::new));

			@Override
			public MapCodec<? extends When> getMapCodec() {
				return MAP_CODEC;
			}

			public enum MoonPhase implements StringRepresentable {
				FULL_MOON(0, "full_moon"),
				WANING_GIBBOUS(1, "waning_gibbous"),
				THIRD_QUARTER(2, "third_quarter"),
				WANING_CRESCENT(3, "waning_crescent"),
				NEW_MOON(4, "new_moon"),
				WAXING_CRESCENT(5, "waxing_crescent"),
				FIRST_QUARTER(6, "first_quarter"),
				WAXING_GIBBOUS(7, "waxing_gibbous");

				public static final Codec<MoonPhase> CODEC = StringRepresentable.fromEnum(MoonPhase::values);
				public static final int COUNT = values().length;
				public static final int PHASE_LENGTH = 24000;
				private final int index;
				private final String name;

				MoonPhase(final int index, final String name) {
					this.index = index;
					this.name = name;
				}

				public int index() {
					return this.index;
				}

				public int startTick() {
					return this.index * 24000;
				}

				@Override
				public @NotNull String getSerializedName() {
					return this.name;
				}
			}
		}
	}

	public interface ParticleDefinition {
		void spawnParticles(ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, boolean isRandomTick);

		MapCodec<? extends ParticleDefinition> getMapCodec();

		Codec<ParticleDefinition> CODEC = new LateBoundIdMapper<String, MapCodec<? extends ParticleDefinition>>()
			.put("trail", Trail.MAP_CODEC)
			.codec(Codec.STRING)
			.dispatch(ParticleDefinition::getMapCodec, (mapCodec) -> mapCodec);

		record Trail(Integer particleColor) implements ParticleDefinition {
			@Override
			public void spawnParticles(ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, boolean isRandomTick) {
				// 1.21.1 has no Trail particle type, so this does nothing.
			}

			public static final MapCodec<Trail> MAP_CODEC = RecordCodecBuilder
				.mapCodec(instance -> instance
					.group(
						Codec.INT.fieldOf("particle_color").forGetter(Trail::particleColor))
					.apply(instance, Trail::new));

			@Override
			public MapCodec<? extends ParticleDefinition> getMapCodec() {
				return MAP_CODEC;
			}
		}
	}

	public record Sounds(ResourceLocation soundEventLong, ResourceLocation soundEventShort) {

		public void play(ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, boolean isRandomTick) {
			ResourceLocation soundEventId = isRandomTick ? this.soundEventLong : this.soundEventShort;
			BuiltInRegistries.SOUND_EVENT.getOptional(soundEventId)
				.ifPresent(event -> serverLevel.playSound(null, blockPos, event, SoundSource.BLOCKS, 1.0F, 1.0F));
		}

		public static final Codec<Sounds> CODEC = RecordCodecBuilder
			.create(instance -> instance
				.group(
					ResourceLocation.CODEC.fieldOf("sound_event_long").forGetter(Sounds::soundEventLong),
					ResourceLocation.CODEC.fieldOf("sound_event_short").forGetter(Sounds::soundEventShort))
				.apply(instance, Sounds::new));
	}
}
