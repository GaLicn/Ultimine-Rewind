package com.ultimine_rewind.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ultimine_rewind.data.BlockRecord;
import com.ultimine_rewind.data.RewindDataManager;
import dev.ftb.mods.ftbultimine.FTBUltimine;
import dev.ftb.mods.ftbultimine.FTBUltiminePlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Mixin到FTBUltimine，拦截连锁采集过程并记录方块信息
 */
@Mixin(value = FTBUltimine.class, remap = false)
public abstract class MixinFTBUltimine {

    @WrapOperation(
            method = "blockBroken",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftbultimine/FTBUltimine;breakBlocksInShape("
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerPlayer;"
                    + "Lnet/minecraft/world/phys/BlockHitResult;Ldev/ftb/mods/ftbultimine/FTBUltiminePlayerData;)V"),
            remap = false,
            require = 1
    )
    private void ultimine_rewind$recordUltimine(Level world, BlockPos origPos, BlockState state,
                                               ServerPlayer player, BlockHitResult hitResult,
                                               FTBUltiminePlayerData data, Operation<Void> original) {
        List<BlockRecord> records = new ArrayList<>();
        // 在 FTB 修改世界前保存方块快照，并将记录限制在本次连锁调用内。
        if (world instanceof ServerLevel serverLevel) {
            for (BlockPos pos : data.cachedPositions()) {
                if (!world.getBlockState(pos).isAir()) {
                    records.add(ultimine_rewind$snapshotBlock(serverLevel, pos.immutable()));
                }
            }
        }

        original.call(world, origPos, state, player, hitResult, data);
        // 工具损坏或保护机制可能提前结束连锁，只保存挖掘后已空出的位置。
        records.removeIf(record -> !world.getBlockState(record.pos()).isAir());
        if (!records.isEmpty()) {
            RewindDataManager.recordUltimine(player, records, origPos.immutable());
            player.displayClientMessage(
                            Component.translatable("message.ultimine_rewind.recorded", records.size())
                            .withStyle(ChatFormatting.GRAY),
                    true
            );
        }
    }

    @Unique
    private static BlockRecord ultimine_rewind$snapshotBlock(ServerLevel level, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        // 获取方块实体数据（如果存在）
        // 注意：生存模式下不会使用此数据，只有创造模式才会恢复
        BlockEntity blockEntity = level.getBlockEntity(pos);
        CompoundTag beData = null;
        if (blockEntity != null) {
            beData = blockEntity.saveWithFullMetadata(level.registryAccess());
        }

        // 使用克隆物品栈保留模组方块映射及物品组件。
        var requiredItem = blockState.getBlock().getCloneItemStack(level, pos, blockState);
        return new BlockRecord(pos, blockState, requiredItem, beData);
    }
}
