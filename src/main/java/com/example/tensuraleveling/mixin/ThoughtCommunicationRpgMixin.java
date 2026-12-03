package com.example.tensuraleveling.mixin;

import com.example.tensuraleveling.network.ProgressionNetwork;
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
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

/**
 * Appends one RPG mode after all modes supplied by Tensura and Better Subordinates.
 * The mode index is calculated dynamically so updates to Better Subordinates do not cause
 * the RPG option to overwrite one of its existing modes.
 */
@Mixin(value = ThoughtCommunicationSkill.class, priority = 900)
public abstract class ThoughtCommunicationRpgMixin {
    private static final String BETTER_SUBS_ID = "tensura_better_subs";

    @Inject(
            method = "getModes(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;)I",
            at = @At("RETURN"),
            order = 1100,
            cancellable = true,
            remap = false
    )
    private void tensuraleveling$appendRpgMode(@Coerce Object instance,
                                               CallbackInfoReturnable<Integer> cir) {
        if (ModList.get().isLoaded(BETTER_SUBS_ID)) {
            cir.setReturnValue(cir.getReturnValue() + 1);
        }
    }

    @Inject(
            method = "nextMode(Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;IZ)I",
            at = @At("RETURN"),
            order = 1100,
            cancellable = true,
            remap = true
    )
    private void tensuraleveling$cycleRpgMode(LivingEntity entity,
                                              @Coerce Object instance,
                                              int mode,
                                              boolean reverse,
                                              CallbackInfoReturnable<Integer> cir) {
        if (!ModList.get().isLoaded(BETTER_SUBS_ID)) {
            return;
        }

        int rpgMode = tensuraleveling$getRpgModeIndex((Object) this, instance);
        if (rpgMode < 1) {
            return;
        }

        // Preserve Better Subordinates' existing transitions, inserting RPG immediately after
        // its last existing mode and allowing the player to cycle backwards into RPG as well.
        if (reverse && mode == 0) {
            cir.setReturnValue(rpgMode);
        } else if (!reverse && mode == rpgMode - 1) {
            cir.setReturnValue(rpgMode);
        } else if (mode == rpgMode) {
            cir.setReturnValue(0);
        }
    }

    @Inject(
            method = "getModeId(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;I)Ljava/lang/String;",
            at = @At("RETURN"),
            order = 1100,
            cancellable = true,
            remap = false
    )
    private void tensuraleveling$nameRpgMode(@Coerce Object instance,
                                              int mode,
                                              CallbackInfoReturnable<String> cir) {
        if (!ModList.get().isLoaded(BETTER_SUBS_ID)) {
            return;
        }

        int rpgMode = tensuraleveling$getRpgModeIndex((Object) this, instance);
        if (rpgMode >= 1 && mode == rpgMode) {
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
    private void tensuraleveling$openRpgForSelectedSubordinate(@Coerce Object instance,
                                                                LivingEntity entity,
                                                                int keyNumber,
                                                                int mode,
                                                                CallbackInfo ci) {
        if (!ModList.get().isLoaded(BETTER_SUBS_ID)) {
            return;
        }

        int rpgMode = tensuraleveling$getRpgModeIndex((Object) this, instance);
        if (rpgMode < 1 || mode != rpgMode) {
            return;
        }

        // Consume the appended mode so vanilla/Better Subordinates targeting logic cannot run.
        ci.cancel();
        if (!(entity instanceof ServerPlayer owner) || !(entity.level() instanceof ServerLevel level)) {
            return;
        }

        CompoundTag tag = tensuraleveling$getOrCreateTag(instance);
        if (tag == null) {
            owner.displayClientMessage(Component.translatable("tensura.targeting.not_targeted"), true);
            return;
        }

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

    private static int tensuraleveling$getRpgModeIndex(Object skill, Object instance) {
        try {
            for (Method method : skill.getClass().getMethods()) {
                if (!method.getName().equals("getModes")
                        || method.getParameterCount() != 1
                        || !method.getParameterTypes()[0].isInstance(instance)) {
                    continue;
                }
                Object result = method.invoke(skill, instance);
                if (result instanceof Number number) {
                    return number.intValue() - 1;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // If the host skill API is unavailable, do not intercept an existing mode.
        }
        return -1;
    }

    private static CompoundTag tensuraleveling$getOrCreateTag(Object instance) {
        try {
            for (Method method : instance.getClass().getMethods()) {
                if (method.getName().equals("getOrCreateTag") && method.getParameterCount() == 0) {
                    Object result = method.invoke(instance);
                    return result instanceof CompoundTag tag ? tag : null;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // The caller will show the normal "not targeted" message.
        }
        return null;
    }
}
