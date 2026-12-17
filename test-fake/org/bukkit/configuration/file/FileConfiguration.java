package org.bukkit.configuration.file;
import java.util.*;
public class FileConfiguration implements org.bukkit.configuration.ConfigurationSection {
 public final Map<String,Object> m=new LinkedHashMap<>(); String pre="";
 public FileConfiguration(){} FileConfiguration(Map<String,Object> m,String pre){ this.m.putAll(m); this.pre=pre; }
 Object g(String p){return m.get(pre+p);}
 public Set<String> getKeys(boolean d){Set<String> s=new LinkedHashSet<>();for(String k:m.keySet()) if(k.startsWith(pre)){String r=k.substring(pre.length());s.add(r.split("\\.")[0]);}return s;}
 public int getInt(String p){return getInt(p,0);} public int getInt(String p,int d){Object o=g(p);return o==null?d:((Number)o).intValue();}
 public double getDouble(String p){return getDouble(p,0);} public double getDouble(String p,double d){Object o=g(p);return o==null?d:((Number)o).doubleValue();}
 public String getString(String p){return getString(p,null);} public String getString(String p,String d){Object o=g(p);return o==null?d:o.toString();}
 public boolean getBoolean(String p){return getBoolean(p,false);} public boolean getBoolean(String p,boolean d){Object o=g(p);return o==null?d:(Boolean)o;}
 public boolean contains(String p){if(g(p)!=null)return true;for(String k:m.keySet())if(k.startsWith(pre+p+"."))return true;return false;}
 public boolean isConfigurationSection(String p){return contains(p)&&g(p)==null;}
 public org.bukkit.configuration.ConfigurationSection getConfigurationSection(String p){return contains(p)?new FileConfiguration(m,pre+p+"."):null;}
 public void set(String p,Object v){m.put(pre+p,v);}
 public void save(java.io.File f){}
}
