package com.howlstudio.regionprotect;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RegionListener {

    private final RegionManager manager;
    private final Map<Ref<EntityStore>, PlayerRef> refToPlayer = new ConcurrentHashMap<>();
    // Track last known XZ to detect region entry
    private final Map<UUID, int[]> lastPos = new ConcurrentHashMap<>();

    public RegionListener(RegionManager manager) {
        this.manager = manager;
    }

    @SuppressWarnings("unchecked")
    public void register() {
        var bus = HytaleServer.get().getEventBus();
        bus.registerGlobal(PlayerReadyEvent.class, this::onJoin);
        bus.registerGlobal(PlayerDisconnectEvent.class, this::onLeave);
        bus.registerGlobal(UseBlockEvent.Pre.class, this::onUseBlock);
    }

    private void onJoin(PlayerReadyEvent event) {
        Player player = event.getPlayer();
        if (player == null) return;
        PlayerRef ref = player.getPlayerRef();
        if (ref == null) return;
        Ref<EntityStore> entityRef = ref.getReference();
        if (entityRef != null) refToPlayer.put(entityRef, ref);
    }

    private void onLeave(PlayerDisconnectEvent event) {
        PlayerRef ref = event.getPlayerRef();
        if (ref == null) return;
        Ref<EntityStore> entityRef = ref.getReference();
        if (entityRef != null) refToPlayer.remove(entityRef);
        if (ref.getUuid() != null) lastPos.remove(ref.getUuid());
    }

    @SuppressWarnings("unchecked")
    private void onUseBlock(UseBlockEvent.Pre event) {
        Vector3i pos = event.getTargetBlock();
        if (pos == null) return;

        InteractionContext ctx = event.getContext();
        if (ctx == null) return;

        Ref<EntityStore> entityRef = (Ref<EntityStore>) ctx.getEntity();
        if (entityRef == null) return;

        PlayerRef playerRef = refToPlayer.get(entityRef);
        if (playerRef == null) playerRef = resolveByRef(entityRef);
        if (playerRef == null) return;

        UUID uuid = playerRef.getUuid();
        UUID worldUuid = playerRef.getWorldUuid();
        if (uuid == null || worldUuid == null) return;

        // Check INTERACT flag
        Region blocked = manager.isDeniedAt(worldUuid, pos.getX(), pos.getY(), pos.getZ(),
            Region.Flag.INTERACT, uuid);
        if (blocked != null) {
            event.setCancelled(true);
            playerRef.sendMessage(Message.raw("§c[Region] §fInteraction blocked in region §e" + blocked.getName() + "§f."));
        }
    }

    @SuppressWarnings("unchecked")
    private PlayerRef resolveByRef(Ref<EntityStore> entityRef) {
        try {
            for (PlayerRef p : Universe.get().getPlayers()) {
                if (entityRef.equals(p.getReference())) return p;
            }
        } catch (Exception ignored) {}
        return null;
    }
}
