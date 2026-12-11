package dev.chesscraft;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;

public class ChessCraft implements ModInitializer {
    public static final String MOD_ID = "chesscraft";
    public static final Identifier CLAIM_WIN = new Identifier(MOD_ID, "claim_win");

    @Override public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(CLAIM_WIN, (server, player, handler, buf, responseSender) -> {
            int entityId = buf.readVarInt();
            server.execute(() -> {
                var entity = player.getWorld().getEntityById(entityId);
                if (entity instanceof net.minecraft.entity.LivingEntity living
                        && living.isAlive() && player.squaredDistanceTo(living) <= 64.0) {
                    // The chess match is client-driven in this initial release; the server
                    // performs the resulting defeat and normal loot/death processing.
                    living.damage(player.getWorld().getDamageSources().generic(), Float.MAX_VALUE);
                }
            });
        });
    }
}
