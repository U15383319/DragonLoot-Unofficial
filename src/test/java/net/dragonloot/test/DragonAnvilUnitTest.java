package net.dragonloot.test;

import net.dragonloot.block.DragonAnvilBlock;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.menu.DragonAnvilMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class DragonAnvilUnitTest {

    @Test
    void dragonAnvilNeverDegradesWhenDamagedByFalling() {
        DragonAnvilBlock dragonAnvil = ModBlocks.DRAGON_ANVIL.get();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockState state = dragonAnvil.defaultBlockState().setValue(AnvilBlock.FACING, facing);
            BlockState afterDamage = AnvilBlock.damage(state);
            assertSame(state, afterDamage,
                    () -> "Dragon anvil should remain intact when damaged while facing " + facing);
        }
    }

    @Test
    void vanillaAnvilStillDegradesNormally() {
        BlockState vanillaAnvil = Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.EAST);
        BlockState chipped = AnvilBlock.damage(vanillaAnvil);
        assertNotNull(chipped);
        assertTrue(chipped.is(Blocks.CHIPPED_ANVIL));
        assertEquals(Direction.EAST, chipped.getValue(AnvilBlock.FACING));
    }

    @Test
    void dragonAnvilProvidesRepairMenuProvider() {
        DragonAnvilBlock block = ModBlocks.DRAGON_ANVIL.get();
        MenuProvider provider = block.getMenuProvider(block.defaultBlockState(), null, BlockPos.ZERO);
        assertNotNull(provider);
        assertEquals(Component.translatable("container.repair"), provider.getDisplayName());
    }

    @ParameterizedTest
    @CsvSource({
            "1, 1",
            "2, 2",
            "3, 3",
            "4, 4",
            "5, 4",
            "6, 5",
            "10, 8",
            "25, 20",
            "37, 30",
            "38, 30",
            "40, 30",
            "100, 30"
    })
    void dragonAnvilDiscountFormulaRoundsUpAndCapsAtMaxCost(int originalCost, int expectedDiscounted) throws Exception {
        Method discountedCost = DragonAnvilMenu.class.getDeclaredMethod("discountedCost", int.class);
        discountedCost.setAccessible(true);
        int actual = (int) discountedCost.invoke(null, originalCost);
        assertEquals(expectedDiscounted, actual,
                () -> "Unexpected discounted cost for originalCost=" + originalCost);
    }
}
