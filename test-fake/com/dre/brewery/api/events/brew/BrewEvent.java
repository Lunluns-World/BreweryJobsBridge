package com.dre.brewery.api.events.brew;
public abstract class BrewEvent extends org.bukkit.event.Event { public com.dre.brewery.Brew b; public org.bukkit.inventory.meta.ItemMeta m;
 public com.dre.brewery.Brew getBrew(){return b;} public org.bukkit.inventory.meta.ItemMeta getItemMeta(){return m;} }
