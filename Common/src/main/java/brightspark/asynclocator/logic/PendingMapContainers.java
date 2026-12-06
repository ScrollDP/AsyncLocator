package brightspark.asynclocator.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class PendingMapContainers {
	private static final Map<UUID, Map<Container, Boolean>> CONTAINERS = new ConcurrentHashMap<>();

	private PendingMapContainers() {}

	public static UUID begin(ItemStack stack) {
		UUID id = UUID.randomUUID();
		CommonLogic.setPendingMapId(stack, id);
		CONTAINERS.put(id, new IdentityHashMap<>());
		return id;
	}

	public static void track(Container container) {
		for (int i = 0; i < container.getContainerSize(); i++) {
			UUID id = CommonLogic.getPendingMapId(container.getItem(i));
			if (id != null) {
				CONTAINERS.computeIfPresent(id, (key, containers) -> {
					containers.put(container, Boolean.TRUE);
					return containers;
				});
			}
		}
	}

	public static boolean finish(UUID id, ServerLevel level, BiConsumer<Container, Integer> update) {
		return finish(id, update, container -> {
			for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
				for (Slot slot : player.containerMenu.slots) {
					if (slot.container == container) {
						player.containerMenu.broadcastChanges();
						break;
					}
				}
			}
		});
	}

	static boolean finish(UUID id, BiConsumer<Container, Integer> update, Consumer<Container> notifyViewers) {
		Map<Container, Boolean> containers = CONTAINERS.remove(id);
		if (containers == null)
			return false;

		boolean found = false;
		for (Container container : new ArrayList<>(containers.keySet())) {
			boolean changed = false;
			for (int i = 0; i < container.getContainerSize(); i++) {
				if (id.equals(CommonLogic.getPendingMapId(container.getItem(i)))) {
					update.accept(container, i);
					changed = true;
					found = true;
				}
			}
			if (changed) {
				container.setChanged();
				notifyViewers.accept(container);
			}
		}
		return found;
	}
}
