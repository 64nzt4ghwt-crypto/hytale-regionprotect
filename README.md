# RegionProtect for Hytale

Admin-defined named regions with configurable protection flags. Protect your spawn, create PvP arenas, or establish peaceful zones.

## Commands

| Command | Description |
|---------|-------------|
| `/region pos1 [x y z]` | Set selection corner 1 (or use current position) |
| `/region pos2 [x y z]` | Set selection corner 2 |
| `/region define <name>` | Create region from selection |
| `/region delete <name>` | Remove a region |
| `/region flag <name> <flag> <allow\|deny>` | Set a flag |
| `/region info <name>` | Show region details |
| `/region list` | List all regions |
| `/region addmember <name> <player>` | Add member (bypasses flags) |
| `/region removemember <name> <player>` | Remove member |
| `/region priority <name> <number>` | Set priority (higher = checked first) |

## Flags

| Flag | Description |
|------|-------------|
| `BUILD` | Block placement and breaking |
| `INTERACT` | Block use (chests, doors, etc.) |
| `PVP` | Player vs player combat |
| `ENTER` | Player entry |

## Examples

```
# Spawn protection
/region pos1 -50 0 -50
/region pos2 50 256 50
/region define spawn
/region flag spawn BUILD deny
/region flag spawn INTERACT deny

# PvP arena (allow PvP explicitly)
/region define arena
/region flag arena PVP allow

# Peaceful town
/region define town
/region flag town PVP deny
```

## Features
- Multiple overlapping regions with priority ordering
- Member whitelist per region (bypass all flags)
- Persistent storage across restarts
- Compatible with LandClaim plugin (different use cases)
