# BreweryJobsBridge

讓 [BreweryX](https://github.com/BreweryTeam/BreweryX) 的釀酒也能練 [Jobs Reborn](https://github.com/Zrips/Jobs) 的職業：玩家在封瓶台把酒封好的那一刻，依配方和品質給釀造師（Brewer）錢、Jobs 點數和職業經驗。

A small Paper plugin that pays the Jobs Reborn **Brewer** job (money, points and exp) when a player seals a BreweryX brew at the sealing table.

## 功能

- **封瓶時給一次：** 監聽 BreweryX 的 `BrewModifyEvent`（類型 SEAL）。每瓶酒封好後會在物品上做記號，同一瓶不會再給。
- **只給做成的酒：** 必須對上某個配方，品質（0～10 星）低於 `min-quality` 不給；用 `/brew static` 做出的靜態酒不給。
- **只給釀造師：** 玩家當下要有 Jobs 的 Brewer 職業（職業名稱可改）。
- **金額：** 配方金額 × 星數/10 × (1 + 1% × (等級 − 1))。
- **點數：** 金額 × `points-ratio`。
- **經驗：** 配方經驗 × 星數/10。配方沒指定經驗時用「配方金額 × `exp-ratio`」。經驗不隨等級加成，和 Jobs 預設 brewer.yml 的公式一致。
- **經驗多也不會被吃掉：** 一次給很多經驗時會分段加，每升一等都跑 Jobs 自己的升等流程。
- **每人每天上限：** 預設 64 瓶或 10,000 元，到了就停。重置時間和時區可設定（預設早上 4 點、Asia/Taipei）。
- **防刷：** 預設創造／旁觀模式封瓶不給；每瓶有金額上限，防止設定多打一個 0。
- **設定檢查：** 負數、超出範圍或打錯時區，會在後台警告並改用預設值。

## 需求

| 項目 | 版本 |
| --- | --- |
| 伺服器 | Paper 或相容分支（plugin.yml `api-version: 1.21`），Java 21 以上 |
| BreweryX | 3.7.1（要開封瓶台功能） |
| Jobs Reborn | 5.2.6.5 |
| HuskSync | 選用，跨伺服器共用每日上限時才需要 |

其他版本沒測過，BreweryX 或 Jobs 改 API 後可能失效。

## 安裝

1. 把 `BreweryJobsBridge-<版本>.jar` 放進 `plugins/`。
2. 確認 BreweryX 和 Jobs 都已安裝，重啟伺服器。
3. 依需要修改 `plugins/BreweryJobsBridge/config.yml`，再用 `/breweryjobs reload` 套用。

### 跨伺服器共用每日上限

每日紀錄存在玩家自己的 PersistentDataContainer（key `breweryjobsbridge:daily`，內容是「日期|瓶數|金額」）。如果你的網路用 HuskSync 同步玩家資料，並在 HuskSync 的 `config.yml` 開啟：

```yaml
features:
  persistent_data: true
```

紀錄就會跟著玩家換伺服器，各伺服器共用同一個上限。不用 HuskSync 時，每台伺服器各自計算。

## 設定

主要設定如下，完整說明見 `config.yml` 的註解。

| 設定 | 預設 | 說明 |
| --- | --- | --- |
| `enabled` | `true` | 總開關 |
| `job` | `Brewer` | Jobs 的職業名稱 |
| `min-quality` | `5` | 低於這個星數不給 |
| `quality-scale` | `true` | 金額和經驗依星數比例縮放 |
| `level-bonus-per-level` | `0.01` | 每升一等，錢和點數多 1% |
| `exp-ratio` / `points-ratio` | `1.0` | 經驗、點數相對金額的倍率 |
| `max-per-bottle` | `1000` | 每瓶（10 星、1 等）的金額和經驗上限 |
| `ignore-creative` | `true` | 創造／旁觀模式不給 |
| `daily-limit.bottles` / `money` | `64` / `10000` | 每人每天上限，0 代表不限 |
| `daily-limit.reset-hour` / `timezone` | `4` / `Asia/Taipei` | 每日重置時間 |
| `recipes.<配方 id>` | 46 個預設配方 | 各配方 10 星、1 等的金額，可另加 `exp` |

沒列在 `recipes` 的配方，會用 `fallback-formula` 依煮的時間、蒸餾次數、熟成年數和難度估算。

## 指令和權限

| 指令 | 權限 | 說明 |
| --- | --- | --- |
| `/breweryjobs`（別名 `/bjobs`） | 不需要 | 查自己今天封了幾瓶、領了多少 |
| `/breweryjobs reload` | `breweryjobs.admin`（預設 OP） | 重新載入設定 |

## 已知限制

- **還沒在正式伺服器實測：** 目前只通過 22 項邏輯測試（用模擬 Jobs 升等規則的假類別）。
- **複製 bug 只能靠每日上限擋：** 如果伺服器有能複製未封瓶酒的 bug，每個複製品都能各領一次，只受每日上限限制。
- **當機或回滾可能多領：** 伺服器當機或管理員回滾玩家存檔時，每日計數會倒回上次存檔，但已付的錢不一定跟著倒回，所以同一瓶可能再封再領，最多多領一份當天上限。
- **Jobs 加成不適用：** 插件直接呼叫 Jobs 付款，不經過 Jobs 的 boost；封瓶也不算 Jobs 每日任務的進度。

## 編譯

不需要 Maven 或 Gradle。`stubs/` 裡是只有方法簽名的空殼類別，只用來編譯；執行時用伺服器上真正的 Bukkit、BreweryX 和 Jobs 類別。這些簽名都對照過 Jobs 5.2.6.5 和 BreweryX 3.7.1 的 jar。

```sh
javac --release 21 -d build/stubs $(find stubs -name '*.java')
javac --release 21 -encoding UTF-8 -cp build/stubs -d build/classes $(find src/main/java -name '*.java')
cp src/main/resources/* build/classes/
mkdir -p dist && (cd build/classes && jar cf ../../dist/BreweryJobsBridge-1.1.0.jar .)
```

邏輯測試（`test-fake/` 是模擬 Jobs 行為的假類別）：

```sh
javac --release 21 -encoding UTF-8 -d build/test $(find test-fake -name '*.java') \
  src/main/java/tw/lunworld/breweryjobs/BreweryJobsBridge.java test/LogicTest.java
java -cp build/test LogicTest
```

## 授權

[MIT](LICENSE) © 2026 TW527E
