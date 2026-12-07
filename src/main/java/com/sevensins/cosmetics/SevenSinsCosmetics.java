package com.sevensins.cosmetics;

import com.sevensins.cosmetics.data.Hat;
import com.sevensins.cosmetics.data.KillAnim;
import com.sevensins.cosmetics.net.Payloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Common / server entrypoint.
 * <p>
 * The server keeps each player's equipped loadout in memory (validated against the catalogue),
 * rebroadcasts it to everybody, and triggers the kill/death animation packet when a player dies.
 * It never touches damage or combat.
 */
public class SevenSinsCosmetics implements ModInitializer {
    public static final String MOD_ID = "sevensins-cosmetics";
    public static final Logger LOGGER = LoggerFactory.getLogger("7Sins Cosmetics");

    /** Server-side loadouts. Only touched from the server thread. */
    private static final Map<UUID, String[]> LOADOUTS = new HashMap<>();
    /** Simple anti-spam: last equip packet tick per player. */
    private static final Map<UUID, Long> LAST_EQUIP = new HashMap<>();
    /** Anti-duplicate for death effects. */
    private static final Set<UUID> DYING = new HashSet<>();
    /** Current server instance (set on start, cleared on stop). */
    private static volatile MinecraftServer SERVER;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Payloads.EquipC2S.ID, Payloads.EquipC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.LoadoutS2C.ID, Payloads.LoadoutS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.DeathFxS2C.ID, Payloads.DeathFxS2C.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Payloads.EquipC2S.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            MinecraftServer server = context.server();
            long now = server.getTicks();
            Long last = LAST_EQUIP.get(player.getUuid());
            if (last != null && now - last < 2) return; // max 10 changes / second
            LAST_EQUIP.put(player.getUuid(), now);

            String hat = Hat.byId(payload.hat()) != null ? payload.hat() : "";
            String anim = KillAnim.byId(payload.anim()) != null ? payload.anim() : "";
            LOADOUTS.put(player.getUuid(), new String[]{hat, anim});
            broadcast(server, player.getUuid(), hat, anim);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            // Tell the joining player about everyone who is already equipped.
            for (Map.Entry<UUID, String[]> e : LOADOUTS.entrySet()) {
                ServerPlayNetworking.send(handler.getPlayer(),
                        new Payloads.LoadoutS2C(e.getKey(), e.getValue()[0], e.getValue()[1]));
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUuid();
            LOADOUTS.remove(id);
            LAST_EQUIP.remove(id);
            DYING.remove(id);
            broadcast(server, id, "", "");
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> SERVER = server);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            SERVER = null;
            LOADOUTS.clear();
            LAST_EQUIP.clear();
            DYING.clear();
        });

        ServerLivingEntityEvents.AFTER_DEATH.register(SevenSinsCosmetics::onDeath);
    }

    private static void broadcast(MinecraftServer server, UUID who, String hat, String anim) {
        Payloads.LoadoutS2C pkt = new Payloads.LoadoutS2C(who, hat, anim);
        for (ServerPlayerEntity p : PlayerLookup.all(server)) {
            ServerPlayNetworking.send(p, pkt);
        }
    }

    private static void onDeath(net.minecraft.entity.LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayerEntity victim)) return;
        if (!DYING.add(victim.getUuid())) return;
        try {
            // A kill animation belongs to the killer; if the killer has none, the victim's own plays.
            String animId = "";
            Entity attacker = source.getAttacker();
            if (attacker instanceof ServerPlayerEntity killer && killer != victim) {
                String[] kl = LOADOUTS.get(killer.getUuid());
                if (kl != null) animId = kl[1];
            }
            if (animId.isEmpty()) {
                String[] vl = LOADOUTS.get(victim.getUuid());
                if (vl != null) animId = vl[1];
            }
            if (animId.isEmpty() || KillAnim.byId(animId) == null) return;

            Payloads.DeathFxS2C pkt = new Payloads.DeathFxS2C(victim.getUuid(), animId,
                    victim.getX(), victim.getY(), victim.getZ(), victim.getYaw());
            ServerPlayNetworking.send(victim, pkt);
            for (ServerPlayerEntity p : PlayerLookup.tracking(victim)) {
                ServerPlayNetworking.send(p, pkt);
            }
        } finally {
            // Allow the same player to trigger again after respawn.
            MinecraftServer srv = SERVER;
            if (srv != null) srv.execute(() -> DYING.remove(victim.getUuid()));
            else DYING.remove(victim.getUuid());
        }
    }
}
