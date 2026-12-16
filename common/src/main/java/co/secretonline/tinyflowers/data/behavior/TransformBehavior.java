package co.secretonline.tinyflowers.data.behavior;

import co.secretonline.tinyflowers.data.TinyFlowerHolder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.TrailParticleOption;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.TriState;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;

public record TransformBehavior(When when, Identifier turnsInto,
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
				Identifier.CODEC.fieldOf("turns_into").forGetter(TransformBehavior::turnsInto),
				ParticleDefinition.CODEC.optionalFieldOf("particles").forGetter(TransformBehavior::particles),
				Sounds.CODEC.optionalFieldOf("sounds").forGetter(TransformBehavior::sounds))
			.apply(instance, TransformBehavior::new));

	public MapCodec<TransformBehavior> getMapCodec() {
		return MAP_CODEC;
	}

	public interface When {
		boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random);

		MapCodec<? extends When> getMapCodec();

		Codec<When> CODEC = new ExtraCodecs.LateBoundIdMapper<String, MapCodec<? extends When>>()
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
				public @NonNull String getSerializedName() {
					return name;
				}

				public static final Codec<Time> CODEC = StringRepresentable.fromEnum(Time::values);
			}

			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				TriState eyeblossomTriState = level.environmentAttributes().getValue(EnvironmentAttributes.EYEBLOSSOM_OPEN, pos);
				if (eyeblossomTriState == TriState.DEFAULT) {
					return false;
				}

				boolean isNight = eyeblossomTriState.toBoolean(false);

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
				public @NonNull String getSerializedName() {
					return name;
				}

				public static final Codec<Precipitation> CODEC = StringRepresentable.fromEnum(Precipitation::values);
			}

			@Override
			public boolean shouldActivate(TinyFlowerHolder flowerHolder, int index, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
				if (!level.canHaveWeather()) {
					return false;
				}

				WeatherData weatherData = level.getWeatherData();
				if (weatherData.isThundering() && this.precipitation == Precipitation.THUNDERSTORM) {
					return true;
				}
				if (!weatherData.isRaining()) {
					return false;
				}

				if (this.precipitation == Precipitation.ANY_PRECIPITATION) {
					return true;
				}


				Biome.Precipitation precipitationAt = level.precipitationAt(pos);
				if (precipitationAt == Biome.Precipitation.RAIN) {
					return this.precipitation == Precipitation.RAIN_AT;
				}
				if (precipitationAt == Biome.Precipitation.SNOW) {
					return this.precipitation == Precipitation.SNOW_AT;
				}

				return false;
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
				MoonPhase worldPhase = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, pos);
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
		}
	}

	public interface ParticleDefinition {
		void spawnParticles(ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, boolean isRandomTick);

		MapCodec<? extends ParticleDefinition> getMapCodec();

		Codec<ParticleDefinition> CODEC = new ExtraCodecs.LateBoundIdMapper<String, MapCodec<? extends ParticleDefinition>>()
			.put("trail", Trail.MAP_CODEC)
			.codec(Codec.STRING)
			.dispatch(ParticleDefinition::getMapCodec, (mapCodec) -> mapCodec);

		record Trail(Integer particleColor) implements ParticleDefinition {
			@Override
			public void spawnParticles(ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, boolean isRandomTick) {
				Vec3 center = Vec3.atCenterOf(blockPos);
				double scale = 0.5 + randomSource.nextDouble();
				Vec3 random = new Vec3(randomSource.nextDouble() - 0.5, randomSource.nextDouble() + 1.0,
					randomSource.nextDouble() - 0.5);
				Vec3 position = center.add(random.scale(scale));
				TrailParticleOption trailParticleOption = new TrailParticleOption(position, this.particleColor,
					(int) (20.0 * scale));
				serverLevel.sendParticles(trailParticleOption, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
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

	public record Sounds(Identifier soundEventLong, Identifier soundEventShort) {

		public void play(ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, boolean isRandomTick) {
			Identifier soundEventId = isRandomTick ? this.soundEventLong : this.soundEventShort;
			BuiltInRegistries.SOUND_EVENT.getOptional(soundEventId)
				.ifPresent(event -> serverLevel.playSound(null, blockPos, event, SoundSource.BLOCKS, 1.0F, 1.0F));
		}

		public static final Codec<Sounds> CODEC = RecordCodecBuilder
			.create(instance -> instance
				.group(
					Identifier.CODEC.fieldOf("sound_event_long").forGetter(Sounds::soundEventLong),
					Identifier.CODEC.fieldOf("sound_event_short").forGetter(Sounds::soundEventShort))
				.apply(instance, Sounds::new));
	}
}
