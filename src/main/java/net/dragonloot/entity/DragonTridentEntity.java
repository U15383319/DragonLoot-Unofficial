package net.dragonloot.entity;

import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
import net.dragonloot.item.DragonTridentItem;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.EntityHitResult;

public class DragonTridentEntity extends ThrownTrident {
    public DragonTridentEntity(EntityType<? extends DragonTridentEntity> type, Level level) {
        super(type, level);
    }

    public DragonTridentEntity(Level level, LivingEntity owner, ItemStack stack) {
        this(ModEntities.DRAGON_TRIDENT.get(), level);
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        setOwner(owner);
        initializeItem(stack);
    }

    public DragonTridentEntity(Level level, Position position, ItemStack stack) {
        this(ModEntities.DRAGON_TRIDENT.get(), level);
        setPos(position.x(), position.y(), position.z());
        initializeItem(stack);
    }

    private void initializeItem(ItemStack stack) {
        setPickupItemStack(stack.copyWithCount(1));
        entityData.set(ID_LOYALTY, getLoyaltyFromItem(stack));
        entityData.set(ID_FOIL, stack.hasFoil());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(ID_FOIL, getWeaponItem().hasFoil());
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.DRAGON_TRIDENT.get());
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        Entity owner = getOwner();
        DamageSource source = damageSources().trident(this, owner == null ? this : owner);
        float damage = DragonTridentItem.attackDamage();
        if (level() instanceof ServerLevel serverLevel) {
            damage = EnchantmentHelper.modifyDamage(serverLevel, getWeaponItem(), target, source, damage);
        }

        dealtDamage = true;
        if (target.hurtOrSimulate(source, damage)) {
            if (target.is(EntityType.ENDERMAN)) {
                return;
            }
            if (level() instanceof ServerLevel serverLevel) {
                EnchantmentHelper.doPostAttackEffectsWithItemSourceOnBreak(
                        serverLevel, target, source, getWeaponItem(), weapon -> kill(serverLevel));
            }
            if (target instanceof LivingEntity living) {
                doKnockback(living, source);
                doPostHurtEffects(living);
            }
        }

        deflect(ProjectileDeflection.REVERSE, target, this.owner, false);
        setDeltaMovement(getDeltaMovement().multiply(0.02, 0.2, 0.02));
        playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }
}
