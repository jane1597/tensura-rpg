package com.example.tensuraleveling.event;

import com.example.tensuraleveling.TensuraLeveling;
import com.example.tensuraleveling.progression.ModAttachments;
import com.example.tensuraleveling.progression.PlayerProgressData;
import com.example.tensuraleveling.network.ProgressionNetwork;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class ProgressionEvents {
    private static final ResourceLocation STRENGTH_ID = id("strength");
    private static final ResourceLocation VITALITY_ID = id("vitality");
    private static final ResourceLocation AGILITY_ID = id("agility");
    private static final ResourceLocation DEFENSE_ID = id("defense");
    private static final ResourceLocation POTENTIAL_MAGICULE_GAIN_ID = id("potential_magicule_gain");
    private static final ResourceLocation POTENTIAL_AURA_GAIN_ID = id("potential_aura_gain");
    private static final ResourceLocation INTELLIGENCE_MASTERY_ID = id("intelligence_mastery");
    private static final ResourceLocation INTELLIGENCE_LEARNING_ID = id("intelligence_learning");

    private ProgressionEvents() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, path);
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player) {
            return;
        }

        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof Projectile projectile && projectile.getOwner() != null) {
            attacker = projectile.getOwner();
        }
        if (attacker == event.getEntity()) {
            return;
        }

        long awardedXp = Math.max(5L, Math.min(250L, Math.round(event.getEntity().getMaxHealth() * 2.0D)));
        if (attacker instanceof ServerPlayer player) {
            awardPlayerXp(player, awardedXp);
        } else if (attacker instanceof LivingEntity subordinate && !(subordinate instanceof Player)) {
            awardSubordinateXp(subordinate, awardedXp);
        }
    }

    private static void awardPlayerXp(ServerPlayer player, long awardedXp) {
        PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
        int levelsGained = data.addExperience(awardedXp);
        ProgressionNetwork.sendSnapshot(player);

        player.sendSystemMessage(Component.literal("[Tensura Leveling] +" + awardedXp + " XP"));
        if (levelsGained > 0) {
            applyStats(player, data);
            player.sendSystemMessage(Component.literal("[Tensura Leveling] Level up! You are now level "
                    + data.getLevel() + ". +" + (levelsGained * 5) + " stat points."));
        }
    }

    private static void awardSubordinateXp(LivingEntity subordinate, long awardedXp) {
        if (subordinate.level().isClientSide() || SubordinateHelper.getSubordinateOwnerUUID(subordinate) == null) {
            return;
        }

        ServerPlayer owner = findOnlinePlayerOwner(subordinate);
        if (owner == null || !SubordinateHelper.isSubordinate(owner, subordinate)) {
            return;
        }

        PlayerProgressData data = subordinate.getData(ModAttachments.SUBORDINATE_PROGRESS);
        int levelsGained = data.addExperience(awardedXp);
        applyStats(subordinate, data);
        ProgressionNetwork.sendSubordinateSnapshot(owner, subordinate, data);

        owner.sendSystemMessage(Component.literal("[Tensura Leveling] "
                + subordinate.getName().getString() + " earned +" + awardedXp + " XP."));
        if (levelsGained > 0) {
            owner.sendSystemMessage(Component.literal("[Tensura Leveling] "
                    + subordinate.getName().getString() + " reached level " + data.getLevel()
                    + " and gained " + (levelsGained * 5) + " subordinate stat points."));
        }
    }

    /** Resolves nested subordinate ownership back to the online player who commands the entity. */
    private static ServerPlayer findOnlinePlayerOwner(LivingEntity subordinate) {
        LivingEntity owner = SubordinateHelper.getSubordinateOwner(subordinate);
        for (int depth = 0; owner != null && depth < 5; depth++) {
            if (owner instanceof ServerPlayer serverPlayer) {
                return serverPlayer;
            }
            owner = SubordinateHelper.getSubordinateOwner(owner);
        }
        return null;
    }

    /**
     * Apply subordinate attributes only after confirming that a real online player owns this
     * entity according to Tensura's subordinate rules. An owner UUID by itself is not enough:
     * other entity types and addon-owned mobs can also carry owner data.
     */
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LivingEntity living)
                || living instanceof Player
                || living.level().isClientSide()
                || SubordinateHelper.getSubordinateOwnerUUID(living) == null) {
            return;
        }

        ServerPlayer owner = findOnlinePlayerOwner(living);
        if (owner == null || !SubordinateHelper.isSubordinate(owner, living)) {
            return;
        }

        applyStats(living, living.getData(ModAttachments.SUBORDINATE_PROGRESS));
    }

    /** Open the subordinate RPG screen with sneak + right-click, independent of Thought Communication modes. */
    public static void onSubordinateInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer owner)
                || !owner.isShiftKeyDown()
                || !(event.getTarget() instanceof LivingEntity subordinate)
                || subordinate instanceof Player
                || !subordinate.isAlive()
                || subordinate.distanceToSqr(owner) > 1024.0D
                || !SubordinateHelper.isSubordinate(owner, subordinate)) {
            return;
        }

        event.setCanceled(true);
        ProgressionNetwork.openSubordinateRpgMenu(owner, subordinate);
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyStats(player, player.getData(ModAttachments.PLAYER_PROGRESS));
        }
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyStats(player, player.getData(ModAttachments.PLAYER_PROGRESS));
        }
    }

    /**
     * Applies a progression record to the supplied living entity. Player and subordinate records
     * are stored in different attachments, so this shared attribute application never shares stats.
     */
    public static void applyStats(LivingEntity entity, PlayerProgressData data) {
        final double strengthBonus = data.getStrength() * 0.05D;
        final double vitalityBonus = data.getVitality() * 0.05D;
        final double agilityBonus = data.getAgility() * 0.05D;
        final double defenseBonus = data.getDefense() * 0.05D;

        apply(entity, Attributes.ATTACK_DAMAGE, STRENGTH_ID,
                strengthBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(entity, Attributes.MAX_HEALTH, VITALITY_ID,
                vitalityBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(entity, Attributes.MOVEMENT_SPEED, AGILITY_ID,
                agilityBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(entity, Attributes.ARMOR, DEFENSE_ID,
                defenseBonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        double potentialBonus = data.getPotential() * 0.05D;
        apply(entity, TensuraAttributes.MAGICULE_GAIN, POTENTIAL_MAGICULE_GAIN_ID,
                potentialBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(entity, TensuraAttributes.AURA_GAIN, POTENTIAL_AURA_GAIN_ID,
                potentialBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        double intelligenceBonus = data.getIntelligence() * 0.05D;
        apply(entity, TensuraAttributes.ABILITY_MASTERY_GAIN, INTELLIGENCE_MASTERY_ID,
                intelligenceBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(entity, TensuraAttributes.ABILITY_LEARNING_GAIN, INTELLIGENCE_LEARNING_ID,
                intelligenceBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        double elementalMagicBonus = data.getMagic() * 0.05D;
        apply(entity, TensuraAttributes.EARTH_BOOST, id("magic_earth"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.DARKNESS_BOOST, id("magic_darkness"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.FLAME_BOOST, id("magic_flame"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.LIGHT_BOOST, id("magic_light"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.SPACE_BOOST, id("magic_space"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.WATER_BOOST, id("magic_water"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.WIND_BOOST, id("magic_wind"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.GRAVITY_BOOST, id("magic_gravity"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.LIGHTNING_BOOST, id("magic_lightning"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.ILLUSION_BOOST, id("magic_illusion"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
        apply(entity, TensuraAttributes.SOUND_BOOST, id("magic_sound"),
                elementalMagicBonus, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void apply(LivingEntity entity, Holder<Attribute> attribute,
                              ResourceLocation modifierId, double amount,
                              AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(modifierId);
        if (amount != 0.0D) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId, amount, operation));
        }
    }
}
