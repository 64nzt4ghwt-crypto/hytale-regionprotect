package com.howlstudio.regionprotect;

import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

/**
 * RegionProtect — Admin-defined world regions with configurable protection flags.
 *
 * Unlike LandClaim (player-owned grief protection), RegionProtect is for
 * server admins to define named zones with specific rules.
 *
 * Example uses:
 *   - Spawn protection: /region flag spawn BUILD deny
 *   - PvP arena: /region flag arena PVP allow
 *   - Peaceful zone: /region flag town PVP deny
 *   - Admin build area: /region flag construction BUILD deny  (prevents non-members building)
 *
 * Flags:
 *   BUILD    — allow/deny block placement and breaking
 *   INTERACT — allow/deny block use (chests, doors, etc.)
 *   PVP      — allow/deny player vs player combat
 *   ENTER    — allow/deny entry
 *
 * Commands:
 *   /region pos1 [x y z]              — set selection corner 1
 *   /region pos2 [x y z]              — set selection corner 2
 *   /region define <name>             — create region from selection
 *   /region delete <name>             — remove region
 *   /region flag <name> <flag> <val>  — set flag (allow/deny)
 *   /region info <name>               — show region details
 *   /region list                      — list all regions
 *   /region addmember <name> <player> — add bypass member
 *   /region removemember <name> <player>
 *   /region priority <name> <num>     — set priority (higher = first check)
 */
public final class RegionProtectPlugin extends JavaPlugin {

    private RegionManager manager;

    public RegionProtectPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        System.out.println("[RegionProtect] Loading...");

        manager = new RegionManager(getDataDirectory());

        CommandManager.get().register(new RegionCommand(manager));
        new RegionListener(manager).register();

        System.out.println("[RegionProtect] Ready! "
            + manager.getAllRegions().size() + " region(s) loaded.");
    }

    @Override
    protected void shutdown() {
        if (manager != null) {
            manager.save();
            System.out.println("[RegionProtect] Saved and stopped.");
        }
    }
}
