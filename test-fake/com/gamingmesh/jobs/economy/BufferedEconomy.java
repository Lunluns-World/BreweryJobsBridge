package com.gamingmesh.jobs.economy;
import com.gamingmesh.jobs.container.CurrencyType;
public class BufferedEconomy { public double money, points;
 public void pay(com.gamingmesh.jobs.container.JobsPlayer p, java.util.Map<CurrencyType, Double> m){money+=m.getOrDefault(CurrencyType.MONEY,0d);points+=m.getOrDefault(CurrencyType.POINTS,0d);} }
