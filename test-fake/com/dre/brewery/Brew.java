package com.dre.brewery;
public class Brew { public int q; public boolean st; public com.dre.brewery.recipe.BRecipe r;
 public boolean isSealed(){return true;} public boolean isStatic(){return st;}
 public int getQuality(){return q;} public byte getDistillRuns(){return 0;} public float getAgeTime(){return 0;}
 public com.dre.brewery.recipe.BRecipe getCurrentRecipe(){return r;} }
