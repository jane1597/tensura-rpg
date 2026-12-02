package com.example.tensuraleveling.event;

import com.example.tensuraleveling.TensuraLeveling;
import com.example.tensuraleveling.progression.ModAttachments;
import com.example.tensuraleveling.progression.PlayerProgressData;
import com.example.tensuraleveling.network.ProgressionNetwork;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class ProgressionEvents {
    private static final ResourceLocation STRENGTH_ID = id("strength");
    private static final ResourceLocation VITALITY_ID = id("vitality");
    private static final ResourceLocation AGILITY_ID = id("agility");
    private static final ResourceLocation DEFENSE_ID = id("defense");
    private static final ResourceLocation MAGICULE_ID = id("magicule");
    private static final ResourceLocation INTELLIGENCE_MASTERY_ID = id("intelligence_mastery");
    private static final ResourceLocation INTELLIGENCE_LEARNING_ID = id("intelligence_learning");

    private ProgressionEvents() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, path);
    }

    /** Boosts player-owned Tensura magic and recognizable elemental damage sources. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof ServerPlayer player)) {
            return;
        }

        var source = event.getSource();
        String damageId = source.getMsgId().toLowerCase(java.util.Locale.ROOT);
        boolean elemental = source.isMagic() || source.isFire()
                || containsAny(damageId, "magic", "fire", "flame", "burn", "heat",
                "cold", "ice", "frost", "freeze", "earth", "stone", "mud",
                "water", "wind", "tornado", "lightning", "thunder", "holy",
                "light", "dark", "space", "gravity", "spatial");
        if (!elemental) {
            return;
        }

        int magicPoints = player.getData(ModAttachments.PLAYER_PROGRESS).getMagic();
        if (magicPoints > 0) {
            event.setAmount((float) (event.getAmount() * (1.0D + magicPoints * 0.05D)));
        }
    }

    private static boolean containsAny(String value, String... fragments) {
        for (String fragment : fragments) {
            if (value.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player) {
            return;
        }

        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof ServerPlayer player) || attacker == event.getEntity()) {
            return;
        }

        PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
        long awardedXp = Math.max(5L, Math.min(250L, Math.round(event.getEntity().getMaxHealth() * 2.0D)));
        int levelsGained = data.addExperience(awardedXp);
        ProgressionNetwork.sendSnapshot(player);

        player.sendSystemMessage(Component.literal("[Tensura Leveling] +" + awardedXp + " XP"));
        if (levelsGained > 0) {
            applyStats(player, data);
            player.sendSystemMessage(Component.literal("[Tensura Leveling] Level up! You are now level "
                    + data.getLevel() + ". +" + (levelsGained * 5) + " stat points."));
        }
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

    public static void applyStats(ServerPlayer player, PlayerProgressData data) {
        // Percentage scaling: every allocated point adds 5% to the relevant attribute.
        // Base multipliers make the bonus scale with stronger late-game equipment/attributes.
        final double strengthBonus = data.getStrength() * 0.05D;
        final double vitalityBonus = data.getVitality() * 0.05D;
        final double agilityBonus = data.getAgility() * 0.05D;
        final double defenseBonus = data.getDefense() * 0.05D;
        final double magiculeBonus = data.getMagicule() * 0.05D;

        apply(player, Attributes.ATTACK_DAMAGE, STRENGTH_ID,
                strengthBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, Attributes.MAX_HEALTH, VITALITY_ID,
                vitalityBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, Attributes.MOVEMENT_SPEED, AGILITY_ID,
                agilityBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        // MULTIPLIED_TOTAL scales armor supplied by equipped gear as well as other modifiers.
        apply(player, Attributes.ARMOR, DEFENSE_ID,
                defenseBonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        // Tensura's maximum Magicule attribute is scaled by the same percentage per point.
        apply(player, TensuraAttributes.MAX_MAGICULE, MAGICULE_ID,
                magiculeBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        // Tensura reads these attributes when skills gain mastery/learning points.
        // Each Intelligence point gives +5% mastery gain and +5% skill-learning gain.
        double intelligenceBonus = data.getIntelligence() * 0.05D;
        apply(player, TensuraAttributes.ABILITY_MASTERY_GAIN, INTELLIGENCE_MASTERY_ID,
                intelligenceBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, TensuraAttributes.ABILITY_LEARNING_GAIN, INTELLIGENCE_LEARNING_ID,
                intelligenceBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void apply(ServerPlayer player, Holder<Attribute> attribute,
                              ResourceLocation modifierId, double amount,
                              AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(modifierId);
        if (amount != 0.0D) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId, amount, operation));
        }
    }
}
