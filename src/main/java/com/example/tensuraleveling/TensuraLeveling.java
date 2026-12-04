package com.example.tensuraleveling;

import com.example.tensuraleveling.command.ProgressionCommands;
import com.example.tensuraleveling.event.ProgressionEvents;
import com.example.tensuraleveling.progression.ModAttachments;
import com.example.tensuraleveling.network.ProgressionNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.common.Mod;

@Mod(TensuraLeveling.MOD_ID)
public final class TensuraLeveling {
    public static final String MOD_ID = "tensuraleveling";

    public TensuraLeveling(IEventBus modEventBus) {
        ModAttachments.ATTACHMENTS.register(modEventBus);
        modEventBus.addListener(ProgressionNetwork::register);

        NeoForge.EVENT_BUS.addListener(ProgressionEvents::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(ProgressionEvents::onSubordinateInteract);
        NeoForge.EVENT_BUS.addListener(ProgressionEvents::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(ProgressionEvents::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(ProgressionEvents::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(ProgressionCommands::onRegisterCommands);
    }
}
