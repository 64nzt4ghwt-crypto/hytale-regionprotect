package com.howlstudio.regionprotect;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class RegionManager {

    private final Path dataDir;
    // name → Region
    private final Map<String, Region> regions = new ConcurrentHashMap<>();
    // Selection tool: player → two corners being set
    private final Map<UUID, int[][]> selections = new ConcurrentHashMap<>(); // uuid → {{x1,y1,z1},{x2,y2,z2}}

    public RegionManager(Path dataDir) {
        this.dataDir = dataDir;
        load();
    }

    public Region createRegion(String name, UUID worldUuid, int x1, int y1, int z1, int x2, int y2, int z2) {
        Region r = new Region(name, worldUuid, x1, y1, z1, x2, y2, z2);
        regions.put(name.toLowerCase(), r);
        save();
        return r;
    }

    public boolean deleteRegion(String name) {
        boolean removed = regions.remove(name.toLowerCase()) != null;
        if (removed) save();
        return removed;
    }

    public Region getRegion(String name) { return regions.get(name.toLowerCase()); }

    public Collection<Region> getAllRegions() { return Collections.unmodifiableCollection(regions.values()); }

    /** Regions containing this point, sorted by priority descending. */
    public List<Region> getRegionsAt(UUID worldUuid, int x, int y, int z) {
        return regions.values().stream()
            .filter(r -> Objects.equals(r.getWorldUuid(), worldUuid) && r.contains(x, y, z))
            .sorted(Comparator.comparingInt(Region::getPriority).reversed())
            .collect(Collectors.toList());
    }

    public List<Region> getRegionsAtXZ(UUID worldUuid, int x, int z) {
        return regions.values().stream()
            .filter(r -> Objects.equals(r.getWorldUuid(), worldUuid) && r.containsXZ(x, z))
            .sorted(Comparator.comparingInt(Region::getPriority).reversed())
            .collect(Collectors.toList());
    }

    /** Check if flag is denied at this position for this player. Returns the highest-priority blocking region, or null if allowed. */
    public Region isDeniedAt(UUID worldUuid, int x, int y, int z, Region.Flag flag, UUID playerUuid) {
        for (Region r : getRegionsAt(worldUuid, x, y, z)) {
            if (r.isDenied(flag, playerUuid)) return r;
        }
        return null;
    }

    // --- Selection tool ---
    public void setPos1(UUID uuid, int x, int y, int z) {
        int[][] sel = selections.computeIfAbsent(uuid, k -> new int[2][3]);
        sel[0] = new int[]{x, y, z};
    }
    public void setPos2(UUID uuid, int x, int y, int z) {
        int[][] sel = selections.computeIfAbsent(uuid, k -> new int[2][3]);
        sel[1] = new int[]{x, y, z};
    }
    public int[][] getSelection(UUID uuid) { return selections.get(uuid); }
    public boolean hasFullSelection(UUID uuid) {
        int[][] sel = selections.get(uuid);
        return sel != null && sel[0] != null && sel[1] != null;
    }
    public void clearSelection(UUID uuid) { selections.remove(uuid); }

    @SuppressWarnings("unchecked")
    private void load() {
        Path file = dataDir.resolve("regions.dat");
        if (!Files.exists(file)) return;
        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(file))) {
            regions.putAll((Map<String, Region>) ois.readObject());
        } catch (Exception ignored) {}
    }

    public void save() {
        try {
            Files.createDirectories(dataDir);
            try (ObjectOutputStream oos = new ObjectOutputStream(
                Files.newOutputStream(dataDir.resolve("regions.dat")))) {
                oos.writeObject(new HashMap<>(regions));
            }
        } catch (IOException ignored) {}
    }
}
