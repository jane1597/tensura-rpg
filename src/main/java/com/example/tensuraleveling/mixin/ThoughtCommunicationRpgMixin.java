package com.example.tensuraleveling.mixin;

import com.example.tensuraleveling.network.ProgressionNetwork;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.common.ThoughtCommunicationSkill;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds a sixth Thought Communication mode after Better Subordinates' existing five modes.
 * The high-late injector order intentionally lets this override Better Subordinates' mode-count
 * and cycling injections without changing its other modes.
 */
@Mixin(value = ThoughtCommunicationSkill.class, priority = 1500)
public abstract class ThoughtCommunicationRpgMixin {
    private static final String BETTER_SUBS_ID = "tensura_better_subs";

    @Inject(
            method = "getModes(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;)I",
            at = @At("HEAD"),
            order = 1100,
            cancellable = true,
            remap = false
    )
    private void tensuraleveling$addRpgMode(ManasSkillInstance instance, CallbackInfoReturnable<Integer> cir) {
        if (ModList.get().isLoaded(BETTER_SUBS_ID)) {
            cir.setReturnValue(6);
        }
    }

    @Inject(
            method = "nextMode(Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;IZ)I",
            at = @At("HEAD"),
            order = 1100,
            cancellable = true,
            remap = true
    )
    private void tensuraleveling$cycleRpgMode(LivingEntity entity, ManasSkillInstance instance,
                                              int mode, boolean reverse,
                                              CallbackInfoReturnable<Integer> cir) {
        if (!ModList.get().isLoaded(BETTER_SUBS_ID)) {
            return;
        }
        if (!instance.isMastered(entity)) {
            cir.setReturnValue(mode == 0 ? 2 : 0);
            return;
        }
        cir.setReturnValue(reverse
                ? (mode <= 0 ? 5 : mode - 1)
                : (mode >= 5 ? 0 : mode + 1));
    }

    @Inject(
            method = "getModeId(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;I)Ljava/lang/String;",
            at = @At("HEAD"),
            order = 1100,
            cancellable = true,
            remap = false
    )
    private void tensuraleveling$nameRpgMode(ManasSkillInstance instance, int mode,
                                              CallbackInfoReturnable<String> cir) {
        if (ModList.get().isLoaded(BETTER_SUBS_ID) && mode == 5) {
            cir.setReturnValue("thought_communication.rpg");
        }
    }

    @Inject(
            method = "onPressed(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/world/entity/LivingEntity;II)V",
            at = @At("HEAD"),
            order = 1100,
            cancellable = true,
            remap = true
    )
    private void tensuraleveling$openRpgForSelectedSubordinate(ManasSkillInstance instance,
                                                                LivingEntity entity,
                                                                int keyNumber,
                                                                int mode,
                                                                CallbackInfo ci) {
        if (!ModList.get().isLoaded(BETTER_SUBS_ID) || mode != 5) {
            return;
        }

        // Consume mode 5 so the original Thought Communication targeting action cannot run.
        ci.cancel();
        if (!(entity instanceof ServerPlayer owner) || !(entity.level() instanceof ServerLevel level)) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();
        int activePreset = TensuraStorages.getAbilityFrom(entity).getActivePreset();
        String selectedKey = "subordinateUUID" + activePreset;
        if (!tag.hasUUID(selectedKey)) {
            owner.displayClientMessage(Component.translatable("tensura.targeting.not_targeted"), true);
            return;
        }

        Entity selected = level.getEntity(tag.getUUID(selectedKey));
        if (!(selected instanceof LivingEntity subordinate)
                || subordinate instanceof Player
                || !subordinate.isAlive()
                || subordinate.distanceToSqr(owner) > 1024.0D
                || !SubordinateHelper.isSubordinate(owner, subordinate)) {
            owner.displayClientMessage(Component.translatable("tensura.targeting.not_targeted"), true);
            return;
        }

        ProgressionNetwork.openSubordinateRpgMenu(owner, subordinate);
    }
}
