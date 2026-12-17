package net.neetcoders.miraculousmanatee.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neetcoders.miraculousmanatee.config.ModServerConfig;

import java.util.List;

/**
 * A neutron star: what you get when a student actually submits one. Way too dense.
 *
 * <ul>
 *   <li>Carrying it gives heavy Slowness.</li>
 *   <li>Dropped, it falls, and the moment it lands it blasts a crater ({@code neutronStar.craterPower} in the
 *       server config, 0 = no crater). It survives its own explosion and lies at the bottom of the crater.</li>
 *   <li>It doesn't burn in fire or lava.</li>
 * </ul>
 */
public class NeutronStarItem extends Item {
    private static final String CRATER_MADE_TAG = "miraculousmanatee.crater_made";
    private static final int SLOWNESS_AMPLIFIER = 3;
    private static final int SLOWNESS_REFRESH_TICKS = 20;

    public NeutronStarItem(Properties properties) {
        super(properties);
    }

    /** While carried: Slowness IV, refreshed every second so it stops soon after the star leaves the inventory. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide() && entity instanceof LivingEntity living
                && living.tickCount % SLOWNESS_REFRESH_TICKS == 0) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_REFRESH_TICKS * 2,
                    SLOWNESS_AMPLIFIER, false, false, true));
        }
    }

    /** As a dropped item: the first time it touches the ground, crater. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (!level.isClientSide() && entity.onGround() && !entity.getPersistentData().getBoolean(CRATER_MADE_TAG)) {
            entity.getPersistentData().putBoolean(CRATER_MADE_TAG, true);
            int power = ModServerConfig.NEUTRON_STAR_CRATER_POWER.get();
            if (power > 0) {
                level.explode(null, entity.getX(), entity.getY(), entity.getZ(), power,
                        Level.ExplosionInteraction.TNT);
            }
        }
        return false;
    }

    /** Survives its own crater (and any other explosion). */
    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return !source.is(DamageTypeTags.IS_EXPLOSION);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.miraculousmanatee.neutron_star.tooltip")
                .withStyle(ChatFormatting.GRAY));
    }
}
