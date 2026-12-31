package com.ultimine_rewind.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 在 FTB Ultimine 破坏方块前后截取本次连锁的方块快照。 */
@Mixin(value = FTBUltimine.class, remap = false)
public abstract class MixinFTBUltimine {
    @Shadow
    public abstract FTBUltiminePlayerData getOrCreatePlayerData(net.minecraft.world.entity.player.Player player);

    // 从 26.1.2.6 起，连锁挖掘通过独立的 breakBlocksInShape 方法执行。
    @Inject(
            method = "handleBlockBreak",
            at = @At(value = "INVOKE",
                    target = "Ldev/ftb/mods/ftbultimine/FTBUltimine;breakBlocksInShape"),
            require = 1)
    private void ultimineRewind$capture(LevelAccessor level, BlockPos origin, BlockState state,
                                       ServerPlayer player, CallbackInfoReturnable<Boolean> callback,
                                       @Share("records") LocalRef<List<BlockRecord>> snapshot) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        FTBUltiminePlayerData data = getOrCreatePlayerData(player);
        if (!data.hasCachedPositions()) {
            return;
        }

        List<BlockRecord> records = new ArrayList<>();
        for (BlockPos pos : Objects.requireNonNull(data.cachedPositions())) {
            BlockState blockState = serverLevel.getBlockState(pos);
            BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
            CompoundTag blockEntityData = blockEntity == null ? null : blockEntity.saveWithFullMetadata(serverLevel.registryAccess());
            // 克隆物品栈可正确保留模组方块映射与物品组件。
            var requiredItem = blockState.getBlock().getCloneItemStack(
                    serverLevel, pos, blockState, false, player);
            records.add(new BlockRecord(pos, blockState, requiredItem, blockEntityData));
        }
        snapshot.set(records);
    }

    // 快照仅在本次调用内共享，嵌套的破坏事件无法消费外层记录。
    @Inject(method = "handleBlockBreak", at = @At("TAIL"))
    private void ultimineRewind$save(LevelAccessor level, BlockPos origin, BlockState state,
                                    ServerPlayer player, CallbackInfoReturnable<Boolean> callback,
                                    @Share("records") LocalRef<List<BlockRecord>> snapshot) {
        List<BlockRecord> records = snapshot.get();
        if (records == null || records.isEmpty()) {
            return;
        }

        // 只保留实际已被破坏的位置，避免工具损坏等中断造成错误记录。
        records.removeIf(record -> !level.getBlockState(record.pos()).isAir());
        if (!records.isEmpty()) {
            RewindDataManager.record(player, records, origin);
            player.sendOverlayMessage(Component.translatable(
                    "message.ultimine_rewind.recorded", records.size()).withStyle(ChatFormatting.GRAY));
        }
    }
}
