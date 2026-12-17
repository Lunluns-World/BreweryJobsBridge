package com.gamingmesh.jobs.container;
public class JobsPlayer { public boolean in=true; public JobProgression pr=new JobProgression();
 public boolean isInJob(Job j){return in;} public JobProgression getJobProgression(Job j){return in?pr:null;} public void setSaved(boolean b){} }
