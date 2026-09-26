package de.presti.trollv4.utils.server;

import org.bukkit.Bukkit;

import de.presti.trollv4.utils.server.versions.ServerSoftware;

public class ServerInfo {

    public static ServerSoftware serverSoftware = ServerSoftware.UNKNOWN;
    public static int versionId;

    public static String getMcVersion() {
        String version = Bukkit.getVersion();
        if (version.contains("MC:")) {
            return version.split("MC:")[1].replaceAll(" ", "").replaceAll("\\)", "");
        }

        // Fallback, getBukkitVersion() looks like "26.1.2-R0.1-SNAPSHOT".
        return Bukkit.getBukkitVersion().split("-")[0];
    }

    public static void checkForServerSoftware() {

        String version = Bukkit.getVersion().split("\\(MC")[0].toLowerCase();
        String serverName = Bukkit.getServer().getName().toLowerCase();
        for (ServerSoftware sv : ServerSoftware.values()) {
            String name = sv.name().toLowerCase();
            if (version.contains(sv.name().toLowerCase()) || serverName.contains(name)) {
                serverSoftware = sv;
                break;
            }
        }
    }

    public static String getServerSoftware() {
        return getServerSoftwareEnum().name();
    }

    public static ServerSoftware getServerSoftwareEnum() {
        return serverSoftware;
    }

    public static String getNMSVersion() {
        return Bukkit.getVersion();
    }

    /**
     * Returns the minor version for legacy versions (1.8.8 -> 8, 1.21.11 -> 21).
     * Since Minecraft switched to year based versions (26.1, 26.2, ...) the major version is returned instead
     * (26.2 -> 26), which is always higher than any legacy id so existing checks like aboveOrEqual(21) still work.
     */
    public static int getVersionId() {
        if (versionId == 0) {
            String[] split = getMcVersion().split("\\.");
            int major = parseLeadingInt(split[0]);

            versionId = major == 1 && split.length > 1 ? parseLeadingInt(split[1]) : major;
        }

        return versionId;
    }

    // Handles suffixes like "26.1-pre1" or "26.1-rc-1".
    private static int parseLeadingInt(String value) {
        int end = 0;
        while (end < value.length() && Character.isDigit(value.charAt(end))) {
            end++;
        }

        return end == 0 ? 0 : Integer.parseInt(value.substring(0, end));
    }

    public static boolean supportOldPackets() {
        return getVersionId() < 16;
    }

    public static boolean is(int version) {
        return getVersionId() == version;
    }

    public static boolean belowOrEqual(int version) {
        return getVersionId() <= version;
    }

    public static boolean aboveOrEqual(int version) {
        return getVersionId() >= version;
    }

    public static boolean below(int version) {
        return getVersionId() < version;
    }

    public static boolean above(int version) {
        return getVersionId() > version;
    }
}
