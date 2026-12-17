package org.bukkit.plugin.java;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.command.*;
public abstract class JavaPlugin implements org.bukkit.plugin.Plugin, CommandExecutor {
 public static FileConfiguration CFG;
 public JavaPlugin(){}
 public FileConfiguration getConfig(){return CFG;}
 public void saveDefaultConfig(){} public void reloadConfig(){}
 public java.io.File getDataFolder(){return new java.io.File("/tmp");}
 public java.util.logging.Logger getLogger(){return java.util.logging.Logger.getLogger("t");}
 public void onEnable(){} public void onDisable(){}
 public boolean onCommand(CommandSender s, Command c, String l, String[] a){return false;}
}
