package org.bukkit.entity;
public interface Player extends org.bukkit.command.CommandSender {
 java.util.UUID getUniqueId();
 org.bukkit.persistence.PersistentDataContainer getPersistentDataContainer();
 org.bukkit.GameMode getGameMode();
}
