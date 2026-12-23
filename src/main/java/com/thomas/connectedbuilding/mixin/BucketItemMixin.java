package com.thomas.connectedbuilding.mixin;

import com.thomas.connectedbuilding.world.BuildingSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
public abstract class BucketItemMixin {
	@Inject(method = "emptyContents", at = @At("HEAD"), cancellable = true)
	private void connectedbuilding$validateFluidPlacement(
			LivingEntity entity,
			Level level,
			BlockPos pos,
			BlockHitResult hitResult,
			CallbackInfoReturnable<Boolean> callback
	) {
		if (!(level instanceof ServerLevel serverLevel) || !BuildingSystem.isManagedDimension(serverLevel)) {
			return;
		}

		BuildingSystem system = BuildingSystem.get(serverLevel.getServer());
		if (system.isAnchor(serverLevel, pos) || !system.canPlace(serverLevel, pos)) {
			callback.setReturnValue(false);
			return;
		}

		system.notePendingFluidPlacement(serverLevel, pos);
	}
}
