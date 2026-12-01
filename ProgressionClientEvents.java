package com.example.tensuraleveling.client;

import com.example.tensuraleveling.TensuraLeveling;
import com.example.tensuraleveling.network.RequestProgressPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = TensuraLeveling.MOD_ID, value = Dist.CLIENT)
public final class ProgressionClientEvents {
    private ProgressionClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (ProgressionKeyMappings.OPEN_STATUS.consumeClick()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null && minecraft.screen == null) {
                minecraft.setScreen(new ProgressionScreen());
                PacketDistributor.sendToServer(new RequestProgressPayload());
            }
        }
    }
}
