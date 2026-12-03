package com.example.tensuraleveling.progression;

import com.example.tensuraleveling.TensuraLeveling;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TensuraLeveling.MOD_ID);

    /** Player-only RPG progression. This is deliberately separate from subordinate progression. */
    public static final Supplier<AttachmentType<PlayerProgressData>> PLAYER_PROGRESS = ATTACHMENTS.register(
            "player_progress",
            () -> AttachmentType.builder(PlayerProgressData::new)
                    .serialize(PlayerProgressData.CODEC)
                    .copyOnDeath()
                    .build()
    );

    /** Independent, persistent progression attached to each subordinate entity. */
    public static final Supplier<AttachmentType<PlayerProgressData>> SUBORDINATE_PROGRESS = ATTACHMENTS.register(
            "subordinate_progress",
            () -> AttachmentType.builder(PlayerProgressData::new)
                    .serialize(PlayerProgressData.CODEC)
                    .build()
    );

    private ModAttachments() {}
}
