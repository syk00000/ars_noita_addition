// package com.syk.ars_noita_addition;

// import net.minecraftforge.common.ForgeConfigSpec;
// import org.apache.commons.lang3.tuple.Pair;

// public class ArsNoitaConfig {
    
//     public static final ServerConfig SERVER;
//     public static final ForgeConfigSpec SERVER_SPEC;
    
//     static {
//         final Pair<ServerConfig, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder()
//                 .configure(ServerConfig::new);
//         SERVER = specPair.getLeft();
//         SERVER_SPEC = specPair.getRight();
//     }
    
//     public static class ServerConfig {
        
//         public final ForgeConfigSpec.BooleanValue enableSelfDamage;
        
//         public ServerConfig(ForgeConfigSpec.Builder builder) {
//             builder.push("self_damage");
            
//             enableSelfDamage = builder
//                     .comment("是否启用自伤功能（嗜血、锯片等魔符对施法者自身的伤害）",
//                             "Enable self-damage for Bloodthirsty, Sawblade and other self-damaging glyphs")
//                     .define("enable_self_damage", true);
            
//             builder.pop();
//         }
//     }
// }