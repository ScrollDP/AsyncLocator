package brightspark.asynclocator.mixins;

import brightspark.asynclocator.logic.CommonLogic;
import brightspark.asynclocator.logic.ExplorationMapFunctionLogic;
import brightspark.asynclocator.platform.Services;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.SetNameFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(SetNameFunction.class)
public class SetNameFunctionMixin {
	@Shadow @Final private Optional<Component> name;
	@Shadow @Final private SetNameFunction.Target target;

	@Inject(method = "run", at = @At("RETURN"))
	private void deferSetName(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
		if (Services.CONFIG.explorationMapEnabled() && name.isPresent() && CommonLogic.isEmptyPendingMap(stack)) {
			Component resolvedName = stack.get(target.component());
			if (resolvedName != null) {
				ExplorationMapFunctionLogic.cacheName(stack, resolvedName);
				if (target.component() != DataComponents.CUSTOM_NAME)
					stack.remove(target.component());
				stack.set(DataComponents.CUSTOM_NAME, Component.translatable("menu.working"));
			}
		}
	}
}
