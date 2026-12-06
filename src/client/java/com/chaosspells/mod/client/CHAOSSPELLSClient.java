
package com.chaosspells.mod.client;

import com.chaosspells.mod.CHAOSPELLS;
import com.chaosspells.mod.ChaosData;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class CHAOSSPELLSClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ChaosHud.register();

        ClientPlayNetworking.registerGlobalReceiver(
            ChaosData.TYPE,
            (payload, context) -> {
                ChaosHud.update(
                    payload.secondsLeft(),
                    payload.lastEvent()
                );
            }
        );

        CHAOSPELLS.LOGGER.info("CHAOS SPELLS HUD загружен!");
    }
}
