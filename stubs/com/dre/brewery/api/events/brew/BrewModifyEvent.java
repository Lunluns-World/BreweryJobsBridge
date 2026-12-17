package com.dre.brewery.api.events.brew;
public class BrewModifyEvent extends BrewEvent {
 public enum Type { CREATE, FILL, DISTILL, AGE, UNLABEL, STATIC, SEAL, UNKNOWN }
 public Type getType(){return null;} public org.bukkit.entity.Player getPlayer(){return null;} public boolean isCancelled(){return false;}
}
