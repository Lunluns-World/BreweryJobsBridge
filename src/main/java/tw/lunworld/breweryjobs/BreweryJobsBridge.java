package tw.lunworld.breweryjobs;

import com.dre.brewery.Brew;
import com.dre.brewery.api.events.brew.BrewModifyEvent;
import com.dre.brewery.recipe.BRecipe;
import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.container.CurrencyType;
import com.gamingmesh.jobs.container.Job;
import com.gamingmesh.jobs.container.JobProgression;
import com.gamingmesh.jobs.container.JobsPlayer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 封瓶時給釀造師錢和經驗：BreweryX 的酒在封瓶台封好那一刻，
 * 依配方和星數，透過 Jobs 付錢、點數和職業經驗。每瓶只算一次。
 *
 * 每日上限存在玩家自己的 PersistentDataContainer。跨伺服器的網路如果用 HuskSync
 * 並開啟 persistent_data，紀錄會跟著玩家同步，各伺服器共用同一個上限，不用另外寫檔。
 */
public final class BreweryJobsBridge extends JavaPlugin implements Listener {

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Taipei");
    private static final int MAX_LEVEL_STEPS = 64;

    private NamespacedKey paidKey;   // 酒上的記號
    private NamespacedKey dailyKey;  // 玩家身上的「日期|瓶數|金額」

    private boolean enabled;
    private String jobName;
    private int minQuality;
    private boolean qualityScale;
    private double levelBonusPerLevel;
    private double expRatio;
    private double pointsRatio;
    private double maxPerBottle;
    private boolean ignoreCreative;
    private double fbBase, fbCook, fbDistill, fbAge, fbDifficulty;
    private final Map<String, double[]> recipePay = new HashMap<>(); // id -> {money, exp}，NaN = 沒指定
    private int dailyMaxBottles;
    private double dailyMaxMoney;
    private int resetHour;
    private ZoneId zone = DEFAULT_ZONE;
    private String msgPaid, msgLowQuality, msgDailyCap;

    @Override
    public void onEnable() {
        paidKey = new NamespacedKey(this, "jobs_paid");
        dailyKey = new NamespacedKey(this, "daily");
        saveDefaultConfig();
        loadSettings();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("已啟用，職業 " + jobName + "，配方 " + recipePay.size() + " 個");
    }

    private void loadSettings() {
        reloadConfig();
        FileConfiguration c = getConfig();
        enabled = c.getBoolean("enabled", true);
        jobName = c.getString("job", "Brewer");
        minQuality = clampInt("min-quality", c.getInt("min-quality", 5), 0, 10);
        qualityScale = c.getBoolean("quality-scale", true);
        levelBonusPerLevel = nonNeg("level-bonus-per-level", c.getDouble("level-bonus-per-level", 0.01), 0.01);
        expRatio = nonNeg("exp-ratio", c.getDouble("exp-ratio", 1.0), 1.0);
        pointsRatio = nonNeg("points-ratio", c.getDouble("points-ratio", 1.0), 1.0);
        maxPerBottle = nonNeg("max-per-bottle", c.getDouble("max-per-bottle", 1000), 1000);
        ignoreCreative = c.getBoolean("ignore-creative", true);
        fbBase = nonNeg("fallback-formula.base", c.getDouble("fallback-formula.base", 5), 5);
        fbCook = nonNeg("fallback-formula.per-cooking-minute", c.getDouble("fallback-formula.per-cooking-minute", 1.5), 1.5);
        fbDistill = nonNeg("fallback-formula.per-distill-run", c.getDouble("fallback-formula.per-distill-run", 8), 8);
        fbAge = nonNeg("fallback-formula.per-age-year", c.getDouble("fallback-formula.per-age-year", 4), 4);
        fbDifficulty = nonNeg("fallback-formula.per-difficulty", c.getDouble("fallback-formula.per-difficulty", 3), 3);
        dailyMaxBottles = (int) nonNeg("daily-limit.bottles", c.getInt("daily-limit.bottles", 64), 64);
        dailyMaxMoney = nonNeg("daily-limit.money", c.getDouble("daily-limit.money", 10000), 10000);
        resetHour = clampInt("daily-limit.reset-hour", c.getInt("daily-limit.reset-hour", 4), 0, 23);
        String tz = c.getString("daily-limit.timezone", "Asia/Taipei");
        try {
            zone = ZoneId.of(tz);
        } catch (DateTimeException ex) {
            getLogger().warning("daily-limit.timezone「" + tz + "」不正確，改用 Asia/Taipei");
            zone = DEFAULT_ZONE;
        }
        msgPaid = c.getString("messages.paid", "");
        msgLowQuality = c.getString("messages.low-quality", "");
        msgDailyCap = c.getString("messages.daily-cap", "");

        recipePay.clear();
        ConfigurationSection rs = c.getConfigurationSection("recipes");
        if (rs != null) {
            for (String id : rs.getKeys(false)) {
                double money = rs.contains(id + ".money") ? rs.getDouble(id + ".money") : Double.NaN;
                double exp = rs.contains(id + ".exp") ? rs.getDouble(id + ".exp") : Double.NaN;
                if (money < 0 || exp < 0) {
                    getLogger().warning("recipes." + id + " 有負數，當成 0（不給）");
                    if (money < 0) money = 0;
                    if (exp < 0) exp = 0;
                }
                recipePay.put(id.toLowerCase(Locale.ROOT), new double[]{money, exp});
            }
        }
    }

    private int clampInt(String path, int v, int min, int max) {
        if (v < min || v > max) {
            int fixed = Math.max(min, Math.min(max, v));
            getLogger().warning(path + " = " + v + " 超出 " + min + "~" + max + "，改用 " + fixed);
            return fixed;
        }
        return v;
    }

    private double nonNeg(String path, double v, double def) {
        if (v < 0 || Double.isNaN(v) || Double.isInfinite(v)) {
            getLogger().warning(path + " = " + v + " 不正確，改用預設 " + def);
            return def;
        }
        return v;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSeal(BrewModifyEvent e) {
        if (!enabled || e.getType() != BrewModifyEvent.Type.SEAL) return;
        Player player = e.getPlayer();
        if (player == null) return;
        if (ignoreCreative && (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR)) return;
        Brew brew = e.getBrew();
        ItemMeta meta = e.getItemMeta();
        if (brew == null || meta == null || brew.isStatic()) return;

        PersistentDataContainer itemPdc = meta.getPersistentDataContainer();
        if (itemPdc.has(paidKey, PersistentDataType.BYTE)) return; // 這瓶已經給過

        BRecipe recipe = brew.getCurrentRecipe();
        if (recipe == null) return; // 沒做成任何配方（步驟沒對上，例如還沒熟成）

        Job job = Jobs.getJob(jobName);
        if (job == null) return;
        JobsPlayer jp = Jobs.getPlayerManager().getJobsPlayer(player);
        if (jp == null || !jp.isInJob(job)) return;
        JobProgression prog = jp.getJobProgression(job);
        if (prog == null) return;

        int quality = brew.getQuality();
        String recipeName = color(recipe.getName(quality));
        if (quality < minQuality) {
            send(player, msgLowQuality, recipeName, quality, 0, 0);
            return;
        }

        double[] base = basePay(recipe);
        if (base[0] <= 0 && base[1] <= 0) return;

        int level = prog.getLevel();
        double q = qualityScale ? quality / 10.0 : 1.0;
        // 跟 brewer.yml 的公式一樣：收入和點數每等 +1%，經驗不隨等級變（max-jobs 1，所以 numjobs 那項是 0）
        double money = Math.round(base[0] * q * (1.0 + levelBonusPerLevel * Math.max(0, level - 1)));
        double exp = Math.round(base[1] * q);

        double[] t = readDaily(player);
        if ((dailyMaxBottles > 0 && t[0] >= dailyMaxBottles) || (dailyMaxMoney > 0 && t[1] >= dailyMaxMoney)) {
            send(player, msgDailyCap, recipeName, quality, 0, 0);
            return;
        }
        if (dailyMaxMoney > 0 && money > 0 && t[1] + money > dailyMaxMoney) {
            double ratio = (dailyMaxMoney - t[1]) / money;
            money = Math.floor(dailyMaxMoney - t[1]);
            exp = Math.floor(exp * ratio);
        }

        // 先做記號和計數，再付款：就算付款那步出錯，也不會讓同一瓶重複領
        itemPdc.set(paidKey, PersistentDataType.BYTE, (byte) 1);
        writeDaily(player, t[0] + 1, t[1] + money);

        double points = Math.round(money * pointsRatio);
        Map<CurrencyType, Double> pay = new EnumMap<>(CurrencyType.class);
        if (money > 0) pay.put(CurrencyType.MONEY, money);
        if (points > 0) pay.put(CurrencyType.POINTS, points);
        if (!pay.isEmpty()) Jobs.getEconomy().pay(jp, pay);

        giveExp(jp, job, prog, exp);
        send(player, msgPaid, recipeName, quality, money, exp);
    }

    /** Jobs 的 addExperience 一次最多升 1 等，經驗多的時候分段加，每升一等都跑 Jobs 的升等流程 */
    private void giveExp(JobsPlayer jp, Job job, JobProgression prog, double exp) {
        double left = exp;
        for (int i = 0; i < MAX_LEVEL_STEPS && left > 0; i++) {
            int level = prog.getLevel();
            if (level >= job.getMaxLevel(jp)) return; // 滿等不再加經驗（跟 Jobs 一樣，錢照給）
            double need = prog.getMaxExperience() - prog.getExperience();
            double add = need > 0 ? Math.min(left, need) : left;
            boolean up = prog.addExperience(add);
            left -= add;
            if (up) {
                Jobs.getPlayerManager().performLevelUp(jp, job, level);
                continue;
            }
            // 沒升等：剛好差一點沒滿，把剩下的一次加完就結束
            if (left > 0 && prog.addExperience(left)) {
                Jobs.getPlayerManager().performLevelUp(jp, job, level);
            }
            return;
        }
    }

    /** {money, exp}，10 星、1 等時的金額 */
    private double[] basePay(BRecipe r) {
        double[] v = null;
        if (r.getId() != null) v = recipePay.get(r.getId().toLowerCase(Locale.ROOT));
        if (v == null && r.getRecipeName() != null) v = recipePay.get(r.getRecipeName().toLowerCase(Locale.ROOT));
        double money = (v != null && !Double.isNaN(v[0])) ? v[0]
                : Math.round(fbBase + fbCook * r.getCookingTime() + fbDistill * r.getDistillruns()
                        + fbAge * r.getAge() + fbDifficulty * r.getDifficulty());
        double exp = (v != null && !Double.isNaN(v[1])) ? v[1] : money * expRatio;
        return new double[]{Math.min(money, maxPerBottle), Math.min(exp, maxPerBottle)};
    }

    private String todayKey() {
        return LocalDateTime.now(zone).minusHours(resetHour).toLocalDate().toString();
    }

    /** 讀玩家身上的今日紀錄，日期不是今天就當 0 */
    private double[] readDaily(Player p) {
        String raw = p.getPersistentDataContainer().get(dailyKey, PersistentDataType.STRING);
        if (raw != null) {
            String[] parts = raw.split("\\|");
            if (parts.length == 3 && parts[0].equals(todayKey())) {
                try {
                    return new double[]{Double.parseDouble(parts[1]), Double.parseDouble(parts[2])};
                } catch (NumberFormatException ignored) { }
            }
        }
        return new double[]{0, 0};
    }

    private void writeDaily(Player p, double bottles, double money) {
        p.getPersistentDataContainer().set(dailyKey, PersistentDataType.STRING,
                todayKey() + "|" + fmt(bottles) + "|" + fmt(money));
    }

    private void send(Player p, String tpl, String recipe, int q, double money, double exp) {
        if (tpl == null || tpl.isEmpty()) return;
        p.sendMessage(color(tpl.replace("{recipe}", recipe == null ? "" : recipe)
                .replace("{stars}", String.valueOf(q))
                .replace("{money}", fmt(money))
                .replace("{exp}", fmt(exp))));
    }

    private static String fmt(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.format(Locale.ROOT, "%.1f", d);
    }

    private static String color(String s) {
        return s == null ? "" : s.replaceAll("&([0-9a-fk-orA-FK-OR])", "\u00a7$1");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("breweryjobs.admin")) {
                sender.sendMessage("§c沒有權限");
                return true;
            }
            loadSettings();
            sender.sendMessage("§a已重新載入 BreweryJobsBridge，配方 " + recipePay.size() + " 個");
            return true;
        }
        if (sender instanceof Player p) {
            double[] t = readDaily(p);
            sender.sendMessage(color("&d[釀造師] &f今天封瓶 &e" + fmt(t[0]) + "/" + dailyMaxBottles
                    + " &f瓶，收入 &a$" + fmt(t[1]) + "/" + fmt(dailyMaxMoney)));
            return true;
        }
        sender.sendMessage("/breweryjobs reload");
        return true;
    }
}
