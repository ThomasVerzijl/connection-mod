package com.thomas.connectedbuilding.mixin;

import com.thomas.connectedbuilding.world.BuildingSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void connectedbuilding$validatePlacement(
			BlockPlaceContext context,
			CallbackInfoReturnable<InteractionResult> callback
	) {
		Level level = context.getLevel();
		if (!(level instanceof ServerLevel serverLevel) || !BuildingSystem.isManagedDimension(serverLevel)) {
			return;
		}

		BuildingSystem system = BuildingSystem.get(serverLevel.getServer());
		var target = context.getClickedPos();
		if (system.isAnchor(serverLevel, target) || !system.canPlace(serverLevel, target)) {
			callback.setReturnValue(InteractionResult.FAIL);
			return;
		}

		system.notePendingPlacement(serverLevel, target);
	}
}
