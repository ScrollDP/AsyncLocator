package brightspark.asynclocator.mixins;

import brightspark.asynclocator.logic.PendingMapContainers;
import net.minecraft.world.Container;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootTable.class)
public class LootTableMixin {
	@Inject(method = "fill", at = @At("RETURN"))
	private void trackPendingMaps(Container container, LootParams params, long seed, CallbackInfo ci) {
		PendingMapContainers.track(container);
	}
}
