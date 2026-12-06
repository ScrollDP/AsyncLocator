package brightspark.asynclocator.logic;

import brightspark.asynclocator.ALConstants;
import brightspark.asynclocator.AsyncLocator;
import brightspark.asynclocator.platform.Services;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.core.Holder;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;

import java.time.Duration;
import java.util.UUID;

public class ExplorationMapFunctionLogic {
	// I'd like to think that structure locating shouldn't take *this* long
	private static final Cache<UUID, Component> MAP_NAME_CACHE =
		CacheBuilder.newBuilder().expireAfterWrite(Duration.ofMinutes(5)).build();

	private ExplorationMapFunctionLogic() {}

	public static void cacheName(ItemStack stack, Component name) {
		UUID id = CommonLogic.getPendingMapId(stack);
		if (id != null)
			MAP_NAME_CACHE.put(id, name);
	}

	public static Component getCachedName(ItemStack stack) {
		return getCachedName(CommonLogic.getPendingMapId(stack));
	}

	private static Component getCachedName(UUID id) {
		if (id == null)
			return null;
		Component name = MAP_NAME_CACHE.getIfPresent(id);
		MAP_NAME_CACHE.invalidate(id);
		return name;
	}

	public static void handleLocationFound(
		ItemStack mapStack,
		ServerLevel level,
		BlockPos pos,
		int scale,
		Holder<MapDecorationType> destinationType,
		BlockPos invPos
	) {
		handleLocationFound(mapStack, CommonLogic.getPendingMapId(mapStack), level, pos, scale, destinationType, invPos);
	}

	private static void handleLocationFound(
		ItemStack mapStack,
		UUID id,
		ServerLevel level,
		BlockPos pos,
		int scale,
		Holder<MapDecorationType> destinationType,
		BlockPos invPos
	) {
		Component name = getCachedName(id);
		if (pos == null) {
			ALConstants.logInfo("No location found - invalidating map stack");
			if (id == null || !PendingMapContainers.finish(id, level,
				(container, slot) -> container.setItem(slot, new ItemStack(Items.MAP)))) {
				Services.EXPLORATION_MAP_FUNCTION_LOGIC.invalidateMap(mapStack, level, invPos);
			}
		} else {
			ALConstants.logInfo("Location found - updating treasure map in chest");
			if (id == null || !PendingMapContainers.finish(id, level,
				(container, slot) -> CommonLogic.updateMap(container.getItem(slot), level, pos, scale, destinationType, name))) {
				Services.EXPLORATION_MAP_FUNCTION_LOGIC.updateMap(
					mapStack, level, pos, scale, destinationType, invPos, name
				);
			}
		}
	}

	public static ItemStack updateMapAsync(
		ServerLevel level,
		BlockPos blockPos,
		int scale,
		int searchRadius,
		boolean skipKnownStructures,
		Holder<MapDecorationType> destinationType,
		TagKey<Structure> destination
	) {
		ItemStack mapStack = CommonLogic.createEmptyMap();
		UUID id = PendingMapContainers.begin(mapStack);
		AsyncLocator.locate(level, destination, blockPos, searchRadius, skipKnownStructures)
			.thenOnServerThread(pos -> handleLocationFound(mapStack, id, level, pos, scale, destinationType, blockPos));
		return mapStack;
	}
}
