import com.dre.brewery.*; import com.dre.brewery.recipe.*; import com.dre.brewery.api.events.brew.*;
import com.gamingmesh.jobs.*; import com.gamingmesh.jobs.container.*;
import org.bukkit.*; import org.bukkit.persistence.*; import org.bukkit.inventory.meta.*; import org.bukkit.entity.*;
import org.bukkit.configuration.file.FileConfiguration;
import tw.lunworld.breweryjobs.BreweryJobsBridge;
import java.util.*;
public class LogicTest {
 static class PDC implements PersistentDataContainer { Map<Object,Object> m=new HashMap<>();
  public <P,C> boolean has(NamespacedKey k, PersistentDataType<P,C> t){return m.containsKey(k);}
  @SuppressWarnings("unchecked") public <P,C> C get(NamespacedKey k, PersistentDataType<P,C> t){return (C)m.get(k);}
  public <P,C> void set(NamespacedKey k, PersistentDataType<P,C> t, C v){m.put(k,v);} }
 static class Meta implements ItemMeta { PDC p=new PDC(); public PersistentDataContainer getPersistentDataContainer(){return p;} }
 static class Pl implements Player { PDC p=new PDC(); GameMode gm=GameMode.SURVIVAL; List<String> msgs=new ArrayList<>();
  public void sendMessage(String s){msgs.add(s);} public boolean hasPermission(String s){return true;} public String getName(){return "t";}
  public UUID getUniqueId(){return UUID.randomUUID();} public PersistentDataContainer getPersistentDataContainer(){return p;} public GameMode getGameMode(){return gm;} }
 static int fails=0; static void check(String n, boolean ok){System.out.println((ok?"OK   ":"FAIL ")+n); if(!ok)fails++;}
 static BRecipe rec(String id,int cook,int dr,int age,int diff){BRecipe r=new BRecipe();r.id=id;r.cook=cook;r.dr=(byte)dr;r.age=age;r.diff=diff;return r;}
 static BrewModifyEvent ev(Player p, BRecipe r, int q){Brew b=new Brew();b.q=q;b.r=r;BrewModifyEvent e=new BrewModifyEvent();e.b=b;e.m=new Meta();e.p=p;return e;}
 public static void main(String[] a) throws Exception {
  FileConfiguration c=new FileConfiguration(); c.set("recipes.whiskey.money",129); c.set("recipes.coffee.money",17); c.set("recipes.bad.money",-5);
  c.set("daily-limit.timezone","Mars/Nowhere"); c.set("min-quality",99);
  org.bukkit.plugin.java.JavaPlugin.CFG=c;
  BreweryJobsBridge pl=new BreweryJobsBridge(); pl.onEnable();
  // min-quality 99 -> 夾到 10
  JobsPlayer jp=new JobsPlayer(); Jobs.PM.jp=jp; Pl p=new Pl();
  BrewModifyEvent e=ev(p,rec("whiskey",10,2,18,7),9); pl.onSeal(e);
  check("min-quality 夾到 10：9 星不給", Jobs.EC.money==0);
  c.set("min-quality",5); c.set("daily-limit.timezone","Asia/Taipei"); pl.onCommand(p,null,"x",new String[]{"reload"});
  e=ev(p,rec("whiskey",10,2,18,7),10); pl.onSeal(e);
  check("10 星 1 等威士忌給 129 元: "+Jobs.EC.money, Jobs.EC.money==129);
  check("點數 129: "+Jobs.EC.points, Jobs.EC.points==129);
  check("經驗 129 分段升等 level="+jp.pr.level+" exp="+jp.pr.exp+" ups="+Jobs.PM.ups, jp.pr.level>=3 && Jobs.PM.ups==jp.pr.level-1);
  double totalNeed=0; for(int L=1;L<jp.pr.level;L++) totalNeed+=10*L+4*L*L; check("經驗總量沒丟: "+(totalNeed+jp.pr.exp), Math.abs(totalNeed+jp.pr.exp-129)<1e-9);
  double before=Jobs.EC.money; pl.onSeal(e); check("同一瓶再封一次不給", Jobs.EC.money==before);
  e=ev(p,rec("whiskey",10,2,18,7),5); pl.onSeal(e); check("剛好 5 星給 round(129*0.5*(1+0.01*(L-1)))", Jobs.EC.money-before==Math.round(129*0.5*(1+0.01*(jp.pr.level-1))));
  before=Jobs.EC.money; e=ev(p,rec("whiskey",10,2,18,7),4); pl.onSeal(e); check("4 星不給", Jobs.EC.money==before);
  e=ev(p,null,10); pl.onSeal(e); check("沒配方不給", Jobs.EC.money==before);
  e=ev(p,rec("bad",1,0,0,1),10); pl.onSeal(e); check("負數配方當 0 不給", Jobs.EC.money==before);
  int lv=jp.pr.level; e=ev(p,rec("unknown_x",10,2,18,7),10); pl.onSeal(e); check("沒列的配方用公式 129*(等級加成): +"+(Jobs.EC.money-before), Jobs.EC.money-before==Math.round(129*(1+0.01*(lv-1))));
  before=Jobs.EC.money; p.gm=GameMode.CREATIVE; e=ev(p,rec("whiskey",10,2,18,7),10); pl.onSeal(e); check("創造模式不給", Jobs.EC.money==before); p.gm=GameMode.SURVIVAL;
  jp.in=false; e=ev(p,rec("whiskey",10,2,18,7),10); pl.onSeal(e); check("不是釀造師不給", Jobs.EC.money==before); jp.in=true;
  e=ev(p,rec("whiskey",10,2,18,7),10); e.b.st=true; pl.onSeal(e); check("靜態酒不給", Jobs.EC.money==before);
  e=ev(null,rec("whiskey",10,2,18,7),10); pl.onSeal(e); check("沒有玩家不給", Jobs.EC.money==before);
  e=ev(p,rec("whiskey",10,2,18,7),10); e.t=BrewModifyEvent.Type.AGE; pl.onSeal(e); check("不是封瓶不給", Jobs.EC.money==before);
  // 每日上限：存在玩家 PDC，換一台（新 plugin 實例）也讀得到
  String daily=(String)p.p.m.values().iterator().next(); check("玩家身上的紀錄: "+daily, daily.split("\\|").length==3);
  BreweryJobsBridge other=new BreweryJobsBridge(); other.onEnable();
  for(int i=0;i<200;i++){ other.onSeal(ev(p,rec("whiskey",10,2,18,7),10)); }
  String d2=(String)p.p.m.values().iterator().next(); String[] f=d2.split("\\|");
  check("上限：金額不超過 10000: "+d2, Double.parseDouble(f[2])<=10000);
  check("上限：瓶數不超過 64: "+f[1], Double.parseDouble(f[1])<=64);
  // 換日：把日期改成昨天
  p.p.m.replaceAll((k,v)->"2000-01-01|64|10000"); before=Jobs.EC.money; other.onSeal(ev(p,rec("coffee",2,0,0,3),10)); check("換日後重新計算", Jobs.EC.money>before);
  // 滿等
  jp.pr.level=200; jp.pr.exp=0; before=Jobs.EC.money; p.p.m.clear(); other.onSeal(ev(p,rec("coffee",2,0,0,3),10)); check("200 等：錢照給、經驗不加 exp="+jp.pr.exp+" +$"+(Jobs.EC.money-before), jp.pr.exp==0 && Jobs.EC.money-before==Math.round(17*(1+0.01*199)));
  // 100 等以上邊界
  jp.pr.level=150; jp.pr.exp=0; before=Jobs.EC.money; other.onSeal(ev(p,rec("coffee",2,0,0,3),10)); check("150 等 +$"+(Jobs.EC.money-before)+" 經驗 "+jp.pr.exp, Jobs.EC.money-before==Math.round(17*2.49) && jp.pr.exp==17);
  System.out.println(fails==0?"ALL PASS":"FAILS "+fails);
 }
}
