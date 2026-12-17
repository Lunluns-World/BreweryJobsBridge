package org.bukkit.configuration;
public interface ConfigurationSection {
 java.util.Set<String> getKeys(boolean deep);
 int getInt(String p); int getInt(String p, int d);
 double getDouble(String p); double getDouble(String p, double d);
 String getString(String p); String getString(String p, String d);
 boolean getBoolean(String p); boolean getBoolean(String p, boolean d);
 boolean contains(String p); boolean isConfigurationSection(String p);
 ConfigurationSection getConfigurationSection(String p);
 void set(String p, Object v);
}
