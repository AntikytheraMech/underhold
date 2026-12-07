package org.bukkit.configuration.file;
import java.util.List;
public abstract class FileConfiguration {
    public FileConfigurationOptions options() { return null; }
    public List<String> getStringList(String path) { return null; }
    public boolean getBoolean(String path, boolean def) { return def; }
    public long getLong(String path, long def) { return def; }
}
