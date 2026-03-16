package com.howlstudio.regionprotect;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * /region <define|delete|flag|info|list|addmember|removemember|pos1|pos2>
 */
public class RegionCommand extends AbstractPlayerCommand {

    private final RegionManager manager;

    public RegionCommand(RegionManager manager) {
        super("region", "[Staff] Manage world regions. Usage: /region <define|delete|flag|info|list|pos1|pos2|addmember|removemember>");
        this.manager = manager;
    }

    @Override
    protected void execute(CommandContext ctx, Store<EntityStore> store, Ref<EntityStore> ref,
                           PlayerRef playerRef, World world) {
        UUID uuid = playerRef.getUuid();
        if (uuid == null) return;

        String input = ctx.getInputString().trim();
        String[] parts = input.split("\\s+");
        String sub = parts.length > 1 ? parts[1].toLowerCase() : "list";
        UUID worldUuid = playerRef.getWorldUuid();

        switch (sub) {

            // /region define <name>  — uses current selection
            case "define" -> {
                if (parts.length < 3) { playerRef.sendMessage(Message.raw("§cUsage: /region define <name>")); return; }
                String name = parts[2].toLowerCase();
                if (!manager.hasFullSelection(uuid)) {
                    playerRef.sendMessage(Message.raw("§c[Region] §fNo selection! Use §e/region pos1§f and §e/region pos2§f first."));
                    return;
                }
                int[][] sel = manager.getSelection(uuid);
                Region r = manager.createRegion(name, worldUuid,
                    sel[0][0], sel[0][1], sel[0][2],
                    sel[1][0], sel[1][1], sel[1][2]);
                manager.clearSelection(uuid);
                playerRef.sendMessage(Message.raw("§a[Region] §fRegion §e" + name + " §fdefined! Size: §e" + r.formatSize()
                    + " §f@ " + r.formatCorners()));
            }

            // /region pos1  — set pos1 to current player position
            // /region pos1 <x> <y> <z>  — set explicitly
            case "pos1", "pos2" -> {
                int pos = sub.equals("pos1") ? 1 : 2;
                int x, y, z;
                if (parts.length >= 5) {
                    try { x = Integer.parseInt(parts[2]); y = Integer.parseInt(parts[3]); z = Integer.parseInt(parts[4]); }
                    catch (NumberFormatException e) { playerRef.sendMessage(Message.raw("§cInvalid coordinates.")); return; }
                } else {
                    // Use player's current position from Transform
                    var transform = playerRef.getTransform();
                    if (transform == null || transform.getPosition() == null) {
                        playerRef.sendMessage(Message.raw("§c[Region] Cannot get position.")); return;
                    }
                    x = (int) transform.getPosition().getX();
                    y = (int) transform.getPosition().getY();
                    z = (int) transform.getPosition().getZ();
                }
                if (pos == 1) manager.setPos1(uuid, x, y, z);
                else manager.setPos2(uuid, x, y, z);
                playerRef.sendMessage(Message.raw("§a[Region] §fPos" + pos + " set to §e(" + x + ", " + y + ", " + z + ")§f."));
            }

            // /region delete <name>
            case "delete", "remove" -> {
                if (parts.length < 3) { playerRef.sendMessage(Message.raw("§cUsage: /region delete <name>")); return; }
                if (manager.deleteRegion(parts[2])) {
                    playerRef.sendMessage(Message.raw("§a[Region] §fRegion §e" + parts[2] + " §fdeleted."));
                } else {
                    playerRef.sendMessage(Message.raw("§c[Region] §fRegion not found: §e" + parts[2]));
                }
            }

            // /region flag <name> <flag> <allow|deny>
            case "flag" -> {
                if (parts.length < 5) {
                    playerRef.sendMessage(Message.raw("§cUsage: /region flag <name> <BUILD|INTERACT|PVP|ENTER> <allow|deny>"));
                    return;
                }
                Region r = manager.getRegion(parts[2]);
                if (r == null) { playerRef.sendMessage(Message.raw("§c[Region] Region not found: §e" + parts[2])); return; }
                try {
                    Region.Flag flag = Region.Flag.valueOf(parts[3].toUpperCase());
                    String value = parts[4].toLowerCase();
                    r.setFlag(flag, value);
                    manager.save();
                    playerRef.sendMessage(Message.raw("§a[Region] §e" + r.getName() + " §f→ §e" + flag + " §f= §e" + value));
                } catch (IllegalArgumentException e) {
                    playerRef.sendMessage(Message.raw("§cUnknown flag. Valid: BUILD, INTERACT, PVP, ENTER"));
                }
            }

            // /region info <name>
            case "info" -> {
                if (parts.length < 3) { playerRef.sendMessage(Message.raw("§cUsage: /region info <name>")); return; }
                Region r = manager.getRegion(parts[2]);
                if (r == null) { playerRef.sendMessage(Message.raw("§c[Region] Region not found: §e" + parts[2])); return; }
                playerRef.sendMessage(Message.raw("§6§l--- Region: " + r.getName() + " ---"));
                playerRef.sendMessage(Message.raw("§7Size: §e" + r.formatSize() + " §7| §7Corners: §e" + r.formatCorners()));
                playerRef.sendMessage(Message.raw("§7Priority: §e" + r.getPriority() + " §7| Members: §e" + r.getMembers().size()));
                if (r.getFlags().isEmpty()) {
                    playerRef.sendMessage(Message.raw("§7Flags: §enone §7(default: all allowed)"));
                } else {
                    r.getFlags().forEach((flag, val) ->
                        playerRef.sendMessage(Message.raw("  §e" + flag + " §7= §f" + val)));
                }
            }

            // /region list
            case "list" -> {
                Collection<Region> all = manager.getAllRegions();
                playerRef.sendMessage(Message.raw("§6§l--- Regions (" + all.size() + ") ---"));
                if (all.isEmpty()) playerRef.sendMessage(Message.raw("§7No regions defined yet."));
                all.forEach(r -> playerRef.sendMessage(Message.raw(
                    "  §e" + r.getName() + " §7" + r.formatSize() + " §7flags: §f" + r.getFlags().size())));
            }

            // /region addmember <region> <player>
            case "addmember" -> {
                if (parts.length < 4) { playerRef.sendMessage(Message.raw("§cUsage: /region addmember <region> <player>")); return; }
                Region r = manager.getRegion(parts[2]);
                if (r == null) { playerRef.sendMessage(Message.raw("§c[Region] Region not found.")); return; }
                PlayerRef target = Universe.get().getPlayerByUsername(parts[3], NameMatching.EXACT);
                UUID targetUuid = target != null ? target.getUuid() : UUID.nameUUIDFromBytes(parts[3].getBytes());
                r.addMember(targetUuid);
                manager.save();
                playerRef.sendMessage(Message.raw("§a[Region] §f" + parts[3] + " §aadded to §e" + r.getName() + "§a."));
            }

            // /region removemember <region> <player>
            case "removemember" -> {
                if (parts.length < 4) { playerRef.sendMessage(Message.raw("§cUsage: /region removemember <region> <player>")); return; }
                Region r = manager.getRegion(parts[2]);
                if (r == null) { playerRef.sendMessage(Message.raw("§c[Region] Region not found.")); return; }
                PlayerRef target = Universe.get().getPlayerByUsername(parts[3], NameMatching.EXACT);
                UUID targetUuid = target != null ? target.getUuid() : UUID.nameUUIDFromBytes(parts[3].getBytes());
                r.removeMember(targetUuid);
                manager.save();
                playerRef.sendMessage(Message.raw("§a[Region] §f" + parts[3] + " §aremoved from §e" + r.getName() + "§a."));
            }

            // /region priority <name> <number>
            case "priority" -> {
                if (parts.length < 4) { playerRef.sendMessage(Message.raw("§cUsage: /region priority <name> <number>")); return; }
                Region r = manager.getRegion(parts[2]);
                if (r == null) { playerRef.sendMessage(Message.raw("§c[Region] Region not found.")); return; }
                try { r.setPriority(Integer.parseInt(parts[3])); manager.save();
                    playerRef.sendMessage(Message.raw("§a[Region] §e" + r.getName() + " §fpriority set to §e" + parts[3]));
                } catch (NumberFormatException e) { playerRef.sendMessage(Message.raw("§cInvalid priority number.")); }
            }

            default -> playerRef.sendMessage(Message.raw(
                "§cUsage: /region <define|delete|flag|info|list|pos1|pos2|addmember|removemember|priority>"));
        }
    }
}
