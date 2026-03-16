package com.howlstudio.regionprotect;

import java.io.Serializable;
import java.util.*;

/** An admin-defined named region with configurable flags. */
public class Region implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Flag {
        BUILD,     // allow/deny block place+break
        INTERACT,  // allow/deny block use interactions
        PVP,       // allow/deny player vs player damage
        ENTER,     // allow/deny player entry
        GREET      // message shown on entry
    }

    private final String name;
    private final UUID worldUuid;
    private int x1, y1, z1, x2, y2, z2;
    private int priority;

    private final Map<Flag, String> flags = new LinkedHashMap<>(); // flag → "allow"/"deny"/text
    private String greetMessage;

    // Whitelisted players (bypass flag restrictions)
    private final Set<UUID> members = new HashSet<>();
    private final Set<UUID> owners = new HashSet<>();

    public Region(String name, UUID worldUuid, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.name = name.toLowerCase();
        this.worldUuid = worldUuid;
        setCorners(x1, y1, z1, x2, y2, z2);
        this.priority = 0;
    }

    private void setCorners(int x1, int y1, int z1, int x2, int y2, int z2) {
        this.x1 = Math.min(x1, x2); this.x2 = Math.max(x1, x2);
        this.y1 = Math.min(y1, y2); this.y2 = Math.max(y1, y2);
        this.z1 = Math.min(z1, z2); this.z2 = Math.max(z1, z2);
    }

    public boolean contains(int x, int y, int z) {
        return x >= x1 && x <= x2 && y >= y1 && y <= y2 && z >= z1 && z <= z2;
    }

    public boolean containsXZ(int x, int z) {
        return x >= x1 && x <= x2 && z >= z1 && z <= z2;
    }

    public boolean isMember(UUID uuid) { return members.contains(uuid) || owners.contains(uuid); }
    public boolean isOwner(UUID uuid) { return owners.contains(uuid); }
    public void addMember(UUID uuid) { members.add(uuid); }
    public void addOwner(UUID uuid) { owners.add(uuid); }
    public void removeMember(UUID uuid) { members.remove(uuid); owners.remove(uuid); }

    /** Returns true if the action is DENIED (blocked). */
    public boolean isDenied(Flag flag, UUID playerUuid) {
        if (isMember(playerUuid)) return false; // members bypass
        String val = flags.get(flag);
        return "deny".equalsIgnoreCase(val);
    }

    public void setFlag(Flag flag, String value) { flags.put(flag, value); }
    public String getFlag(Flag flag) { return flags.get(flag); }
    public Map<Flag, String> getFlags() { return Collections.unmodifiableMap(flags); }

    public String getName() { return name; }
    public UUID getWorldUuid() { return worldUuid; }
    public int getX1() { return x1; } public int getX2() { return x2; }
    public int getY1() { return y1; } public int getY2() { return y2; }
    public int getZ1() { return z1; } public int getZ2() { return z2; }
    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
    public Set<UUID> getMembers() { return Collections.unmodifiableSet(members); }
    public Set<UUID> getOwners() { return Collections.unmodifiableSet(owners); }

    public String formatSize() {
        return (x2-x1+1) + "×" + (y2-y1+1) + "×" + (z2-z1+1);
    }
    public String formatCorners() {
        return "(" + x1 + "," + y1 + "," + z1 + ") → (" + x2 + "," + y2 + "," + z2 + ")";
    }
}
