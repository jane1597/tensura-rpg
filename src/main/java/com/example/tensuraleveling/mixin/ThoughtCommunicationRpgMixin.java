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
 * Adds RPG as mode 5 after Better Subordinates' five existing Thought Communication modes.
 * Better Subordinates cancels these methods at HEAD, so this mixin must also override them
 * at HEAD and run after its injections.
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
    private void tensuraleveling$addRpgMode(@Coerce Object instance,
                                            CallbackInfoReturnable<Integer> cir) {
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
    private void tensuraleveling$cycleRpgMode(LivingEntity entity,
                                              @Coerce Object instance,
                                              int mode,
                                              boolean reverse,
                                              CallbackInfoReturnable<Integer> cir) {
        if (!ModList.get().isLoaded(BETTER_SUBS_ID)) {
            return;
        }

        boolean mastered = tensuraleveling$isMastered(instance, entity);
        if (!mastered) {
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
    private void tensuraleveling$nameRpgMode(@Coerce Object instance,
                                              int mode,
                                              CallbackInfoReturnable<String> cir) {
        if (!ModList.get().isLoaded(BETTER_SUBS_ID)) {
            return;
        }

        cir.setReturnValue(switch (mode) {
            case 0 -> "thought_communication.movement";
            case 1 -> "thought_communication.targeting";
            case 2 -> "thought_communication.skills";
            case 3 -> "thought_communication.select_subordinate";
            case 4 -> "thought_communication.use_skill";
            case 5 -> "thought_communication.rpg";
            default -> "default";
        });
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
        if (!ModList.get().isLoaded(BETTER_SUBS_ID) || mode != 5) {
            return;
        }

        // Consume mode 5 so the original Thought Communication targeting action cannot run.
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

    private static boolean tensuraleveling$isMastered(Object instance, LivingEntity entity) {
        try {
            for (Method method : instance.getClass().getMethods()) {
                if (method.getName().equals("isMastered")
                        && method.getParameterCount() == 1
                        && method.getParameterTypes()[0].isInstance(entity)) {
                    return Boolean.TRUE.equals(method.invoke(instance, entity));
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Fall back to the unmastered mode cycle if the API cannot be queried.
        }
        return false;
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
