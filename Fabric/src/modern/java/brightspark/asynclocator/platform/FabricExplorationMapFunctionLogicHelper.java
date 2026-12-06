package brightspark.asynclocator.platform;

import brightspark.asynclocator.ALConstants;
import brightspark.asynclocator.logic.CommonLogic;
import brightspark.asynclocator.platform.services.ExplorationMapFunctionLogicHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.core.Holder;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class FabricExplorationMapFunctionLogicHelper implements ExplorationMapFunctionLogicHelper {
	@Override
	public void invalidateMap(ItemStack mapStack, ServerLevel level, BlockPos pos) {
		handleUpdateMapInChest(
			mapStack,
			level,
			pos,
			(chest, slot) -> chest.setItem(slot, new ItemStack(Items.MAP)),
			slot -> slot.set(new ItemStack(Items.MAP))
		);
	}

	@Override
	public void updateMap(
		ItemStack mapStack,
		ServerLevel level,
		BlockPos pos,
		int scale,
		Holder<MapDecorationType> destinationType,
		BlockPos invPos,
		Component displayName
	) {
		CommonLogic.updateMap(mapStack, level, pos, scale, destinationType, displayName);
		// The map is modified in place; walking menus also broadcasts the updated slot to its viewer.
		handleUpdateMapInChest(mapStack, level, invPos, (chest, slot) -> {}, slot -> {});
	}

	private static void handleUpdateMapInChest(
		ItemStack mapStack,
		ServerLevel level,
		BlockPos invPos,
		BiConsumer<ChestBlockEntity, Integer> handleSlotFound,
		Consumer<Slot> handleMenuSlotFound
	) {
		if (walkPlayerSlots(level.getServer(), mapStack, handleMenuSlotFound)) {
			return;
		}

		BlockEntity be = level.getBlockEntity(invPos);
		if (be instanceof ChestBlockEntity chest) {
			for (int i = 0; i < chest.getContainerSize(); i++) {
				ItemStack slotStack = chest.getItem(i);
				if (slotStack == mapStack) {
					handleSlotFound.accept(chest, i);
					CommonLogic.broadcastChestChanges(level, be);
					return;
				}
			}
		} else {
			ALConstants.logWarn(
				"Couldn't find chest block entity on block {} at {}",
				level.getBlockState(invPos), invPos
			);
		}
	}

	private static boolean walkPlayerSlots(
		MinecraftServer server,
		ItemStack mapStack,
		Consumer<Slot> handleMenuSlotFound
	) {
		if (server == null) {
			return false;
		}

		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		for (ServerPlayer player : players) {
			AbstractContainerMenu menu = player.containerMenu;
			if (menu != null) {
				for (Slot slot : menu.slots) {
					if (slot.getItem() == mapStack) {
						handleMenuSlotFound.accept(slot);
						menu.broadcastChanges();
						return true;
					}
				}
			}

			Inventory inventory = player.getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				if (inventory.getItem(i) == mapStack) {
					handleMenuSlotFound.accept(new Slot(inventory, i, 0, 0));
					if (menu != null) {
						menu.broadcastChanges();
					}
					return true;
				}
			}
		}
		return false;
	}
}
