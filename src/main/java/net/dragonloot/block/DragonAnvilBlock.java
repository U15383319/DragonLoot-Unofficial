package net.dragonloot.block;

import com.mojang.serialization.MapCodec;
import net.dragonloot.menu.DragonAnvilMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class DragonAnvilBlock extends AnvilBlock {
    public static final MapCodec<DragonAnvilBlock> CODEC = simpleCodec(DragonAnvilBlock::new);

    public DragonAnvilBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<AnvilBlock> codec() {
        return (MapCodec<AnvilBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    @Nullable
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new DragonAnvilMenu(id, inventory, ContainerLevelAccess.create(level, pos)), Component.translatable("container.repair"));
    }
}
