package com.kdnschaut.kdnschaut_core_forge;

import com.kdnschaut.kdnschaut_core_forge.main.Read;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraftforge.fml.common.Mod;

@Mod(Kdnschaut_core_forge.MODID)
public class Kdnschaut_core_forge {

    public static final String MODID = "kdnschaut_core_forge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Kdnschaut_core_forge() {
        LOGGER.info("KdnSchaut Core mod loaded!");

        LOGGER.info("Instance Path: {}", Read.INSTANCE_PATH);
        LOGGER.info("Config Path: {}", Read.CONFIG_PATH);
    }
}
