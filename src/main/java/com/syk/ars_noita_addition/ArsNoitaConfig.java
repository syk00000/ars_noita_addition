package com.syk.ars_noita_addition;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ArsNoitaConfig {
    
    public static final ServerConfig SERVER;
    public static final ForgeConfigSpec SERVER_SPEC;
    
    static {
        final Pair<ServerConfig, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder()
                .configure(ServerConfig::new);
        SERVER = specPair.getLeft();
        SERVER_SPEC = specPair.getRight();
    }
    
    public static class ServerConfig {
        
        public ServerConfig(ForgeConfigSpec.Builder builder) {
            // 预留配置空间，未来可添加
            // 示例:
            // builder.push("category_name");
            // someConfig = builder.comment("说明").define("configName", defaultValue);
            // builder.pop();
        }
    }
}