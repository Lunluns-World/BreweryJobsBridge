package com.gamingmesh.jobs;
public final class Jobs extends org.bukkit.plugin.java.JavaPlugin {
 public static PlayerManager PM=new PlayerManager(); public static com.gamingmesh.jobs.container.Job JOB=new com.gamingmesh.jobs.container.Job();
 public static com.gamingmesh.jobs.economy.BufferedEconomy EC=new com.gamingmesh.jobs.economy.BufferedEconomy();
 public static PlayerManager getPlayerManager(){return PM;}
 public static com.gamingmesh.jobs.container.Job getJob(String n){return n.equalsIgnoreCase("Brewer")?JOB:null;}
 public static com.gamingmesh.jobs.economy.BufferedEconomy getEconomy(){return EC;} }
