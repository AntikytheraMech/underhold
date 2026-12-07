package org.bukkit.plugin.java;
import java.io.File;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
public abstract class JavaPlugin implements Plugin, CommandExecutor, TabCompleter {
    public void onEnable() {}
    public void saveDefaultConfig() {}
    public void reloadConfig() {}
    public void saveConfig() {}
    public FileConfiguration getConfig() { return null; }
    public Logger getLogger() { return null; }
    public Server getServer() { return null; }
    public File getDataFolder() { return null; }
    @Override public String getName() { return null; }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) { return false; }
    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) { return null; }
}
