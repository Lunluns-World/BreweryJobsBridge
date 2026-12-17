package com.gamingmesh.jobs;
public class PlayerManager { public com.gamingmesh.jobs.container.JobsPlayer jp; public int ups;
 public com.gamingmesh.jobs.container.JobsPlayer getJobsPlayer(org.bukkit.entity.Player p){return jp;}
 public void performLevelUp(com.gamingmesh.jobs.container.JobsPlayer p, com.gamingmesh.jobs.container.Job j, int old){ups++;} }
