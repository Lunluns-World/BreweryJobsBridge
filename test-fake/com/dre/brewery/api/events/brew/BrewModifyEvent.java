package com.dre.brewery.api.events.brew;
public class BrewModifyEvent extends BrewEvent { public enum Type { CREATE, FILL, DISTILL, AGE, UNLABEL, STATIC, SEAL, UNKNOWN }
 public Type t=Type.SEAL; public org.bukkit.entity.Player p;
 public Type getType(){return t;} public org.bukkit.entity.Player getPlayer(){return p;} public boolean isCancelled(){return false;} }
