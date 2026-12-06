package brightspark.asynclocator.logic;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PendingMapContainersTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void resolvesCopiedMapInItsOriginalContainerAfterClosing() {
		ItemStack original = CommonLogic.createEmptyMap();
		UUID id = PendingMapContainers.begin(original);
		ItemStack copy = original.copy();
		SimpleContainer container = new SimpleContainer(2);
		container.setItem(1, copy);
		PendingMapContainers.track(container);
		original.setCount(0);
		AtomicInteger notifications = new AtomicInteger();

		assertTrue(PendingMapContainers.finish(id,
			(found, slot) -> found.setItem(slot, new ItemStack(Items.MAP)),
			found -> notifications.incrementAndGet()));
		assertTrue(container.getItem(1).is(Items.MAP));
		assertEquals(1, notifications.get());
		assertFalse(PendingMapContainers.finish(id, (found, slot) -> fail(), found -> fail()));
	}

	@Test
	void isolatesMultipleTasksAndLeavesUntrackedMapsAlone() {
		ItemStack first = CommonLogic.createEmptyMap();
		ItemStack second = CommonLogic.createEmptyMap();
		UUID firstId = PendingMapContainers.begin(first);
		UUID secondId = PendingMapContainers.begin(second);
		SimpleContainer container = new SimpleContainer(3);
		container.setItem(0, first.copy());
		container.setItem(1, second.copy());
		container.setItem(2, CommonLogic.createEmptyMap());
		PendingMapContainers.track(container);

		assertTrue(PendingMapContainers.finish(firstId,
			(found, slot) -> found.setItem(slot, new ItemStack(Items.MAP)), found -> {}));
		assertTrue(container.getItem(0).is(Items.MAP));
		assertEquals(secondId, CommonLogic.getPendingMapId(container.getItem(1)));
		assertTrue(CommonLogic.isEmptyPendingMap(container.getItem(2)));
		assertTrue(PendingMapContainers.finish(secondId,
			(found, slot) -> found.setItem(slot, new ItemStack(Items.MAP)), found -> {}));
	}

	@Test
	void updatesEveryTrackedCopyAndMarksContainersChanged() {
		ItemStack original = CommonLogic.createEmptyMap();
		UUID id = PendingMapContainers.begin(original);
		SimpleContainer first = new SimpleContainer(1);
		SimpleContainer second = new SimpleContainer(1);
		first.setItem(0, original.copy());
		second.setItem(0, original.copy());
		PendingMapContainers.track(first);
		PendingMapContainers.track(second);
		AtomicInteger changed = new AtomicInteger();
		AtomicInteger notifications = new AtomicInteger();
		first.addListener(container -> changed.incrementAndGet());
		second.addListener(container -> changed.incrementAndGet());

		assertTrue(PendingMapContainers.finish(id,
			(container, slot) -> container.getItem(slot).setCount(2),
			container -> notifications.incrementAndGet()));
		assertEquals(2, first.getItem(0).getCount());
		assertEquals(2, second.getItem(0).getCount());
		assertEquals(2, changed.get());
		assertEquals(2, notifications.get());
	}

	@Test
	void ignoresSlotsThatNoLongerContainThePendingMap() {
		ItemStack original = CommonLogic.createEmptyMap();
		UUID id = PendingMapContainers.begin(original);
		SimpleContainer container = new SimpleContainer(1);
		container.setItem(0, original.copy());
		PendingMapContainers.track(container);
		container.setItem(0, new ItemStack(Items.DIAMOND));

		assertFalse(PendingMapContainers.finish(id, (found, slot) -> fail(), found -> fail()));
		assertTrue(container.getItem(0).is(Items.DIAMOND));
	}
}
