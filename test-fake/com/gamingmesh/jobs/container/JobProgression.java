package com.gamingmesh.jobs.container;
// 模擬 Jobs：一次最多升 1 等，升等時扣掉該等所需經驗；leveling = 10*L + 4*L*L
public class JobProgression { public int level=1; public double exp=0;
 public int getLevel(){return level;} public double getExperience(){return exp;}
 public int getMaxExperience(){return 10*level+4*level*level;}
 public boolean addExperience(double d){exp+=d; if(level<200 && exp>=getMaxExperience()){exp-=getMaxExperience();level++;return true;} return false;} }
