package com.example.watermark;

import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

@Mod(WatermarkMod.MOD_ID)
public class WatermarkMod {
    public static final String MOD_ID = "watermark";

    public WatermarkMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, WatermarkConfig.SPEC);

        // Мод клиентский: на сервере его ставить не нужно
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (version, isServer) -> true));
    }
}
