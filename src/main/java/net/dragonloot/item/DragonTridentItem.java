package net.dragonloot.item;

import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.entity.DragonTridentEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Position;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class DragonTridentItem extends TridentItem {
    public DragonTridentItem(Properties properties) {
        super(properties.component(DataComponents.TOOL, createToolProperties())
                .attributes(createAttributes().withModifierAdded(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, attackDamage(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)));
    }

    public static float attackDamage() {
        return BASE_DAMAGE + DragonLootConfig.itemBaseDamage() / 5.0F;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof Player player)
                || getUseDuration(stack, user) - remainingUseTicks < THROW_THRESHOLD_TIME
                || stack.nextDamageWillBreak()) {
            return false;
        }

        float spinStrength = EnchantmentHelper.getTridentSpinAttackStrength(stack, player);
        if (spinStrength > 0.0F && (!canSpin(player) || player.isPassenger())) {
            return false;
        }

        Holder<SoundEvent> sound = EnchantmentHelper.pickHighestLevel(stack, EnchantmentEffectComponents.TRIDENT_SOUND)
                .orElse(SoundEvents.TRIDENT_THROW);
        player.awardStat(Stats.ITEM_USED.get(this));

        if (level instanceof ServerLevel serverLevel) {
            stack.hurtWithoutBreaking(1, player);
            if (spinStrength == 0.0F) {
                ItemStack thrownStack = stack.consumeAndReturn(1, player);
                DragonTridentEntity trident = Projectile.spawnProjectileFromRotation(
                        DragonTridentEntity::new, serverLevel, thrownStack, player, 0.0F, PROJECTILE_SHOOT_POWER, 1.0F);
                if (player.hasInfiniteMaterials()) {
                    trident.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                }
                level.playSound(null, trident, sound.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
                return true;
            }
        }

        if (spinStrength > 0.0F) {
            Vec3 velocity = player.getLookAngle().scale(spinStrength);
            player.push(velocity.x, velocity.y, velocity.z);
            player.startAutoSpinAttack(20, attackDamage(), stack);
            if (player.onGround()) {
                player.move(MoverType.SELF, new Vec3(0.0, 1.1999999F, 0.0));
            }
            level.playSound(null, player, sound.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.nextDamageWillBreak()
                || (EnchantmentHelper.getTridentSpinAttackStrength(stack, player) > 0.0F && !canSpin(player))) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    private static boolean canSpin(Player player) {
        return player.isInWaterOrRain()
                || player.isInFluidType((entity, fluid, height) -> height > 0.0D && !fluid.isAir() && !fluid.isLighterThanAir());
    }

    @Override
    public Projectile asProjectile(Level level, Position position, ItemStack stack, Direction direction) {
        DragonTridentEntity trident = new DragonTridentEntity(level, position, stack);
        trident.pickup = AbstractArrow.Pickup.ALLOWED;
        return trident;
    }
}
