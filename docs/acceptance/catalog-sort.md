# 1 / 2 · 默认排序与分页稳定性

**FR-03 / AC-03-12** · 上新时间倒序，同一时间按花束 ID 升序 · 每页 10 条

## 准备数据

在已导入 `database/schema.sql` 和 `database/migration_v2.sql` 的独立 MySQL 8 测试库执行。先确认 `employee` 至少有一条商家记录、名称前缀 `FR03SORT-` 未被使用，且 `flower.id` 的 910101–910114 均空闲。两页执行期间保持数据不变。

```sql
SET @merchant_id = (SELECT MIN(id) FROM employee);
INSERT INTO flower (id, name, price, stock, status, merchant_id, listed_at)
WITH RECURSIVE fixture(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM fixture WHERE n < 14
)
SELECT 910100 + n, CONCAT('FR03SORT-', n), 99.00,
       CASE WHEN n = 14 THEN 0 ELSE 3 END,
       CASE WHEN n = 13 THEN 'OFF_SHELF' ELSE 'ON_SHELF' END,
       @merchant_id, '2026-12-10 09:00:00.000000'
FROM fixture;
```

910101–910112 均可见。910113 已下架，910114 已上架但余量为 0。以下各组响应均应排除这两项。

## 读取并核对

启动后端后，按第 1 页、第 2 页的顺序连续读取三轮。以下为 Git Bash 命令。

```bash
for round in 1 2 3; do
  curl -fsS 'http://localhost:9091/flower/search?keyword=FR03SORT-&page=1'
  curl -fsS 'http://localhost:9091/flower/search?keyword=FR03SORT-&page=2'
done
```

| 页 | `data.list[*].id` 预期顺序（下列三位数均在前面加 910） |
| --- | --- |
| 1 | 101 → 102 → 103 → 104 → 105 → 106 → 107 → 108 → 109 → 110 |
| 2 | 111 → 112 |

每次返回 `code = "200"`、`total = 12`、`pageSize = 10`、`pages = 2`，`pageNum` 等于请求页码。每轮合并两页应恰有 12 个不同 ID，三轮顺序完全一致。显式传 `sort=newest` 时结果也相同。

**本次实测（2026-12-12）**　Spring Boot 3.3.1、MySQL 8.0.36，隔离接口端口 33319。默认排序连续三轮与显式 `newest` 均通过：第一页 910101–910110，第二页 910111–910112。每轮共 12 条，无重复、无遗漏。

<!-- pagebreak -->

# 2 / 2 · 价格排序与跨页同价

**FR-03 排序回归** · 价格有升降两种方向，同价始终按花束 ID 升序

## 调整同一组数据

完成第 1 页用例后，将可见记录设置为两档价格。同档花束的上新时间各不相同，且 ID 越大越新，用来检出错误地以时间作为次排序键的实现。

```sql
UPDATE flower
SET price = CASE WHEN MOD(id, 2) = 1 THEN 80.00 ELSE 120.00 END,
    listed_at = TIMESTAMPADD(SECOND, id - 910100, '2026-12-10 09:00:00')
WHERE id BETWEEN 910101 AND 910112 AND name LIKE 'FR03SORT-%';
```

```bash
for sort in price_asc price_desc newest; do
  for page in 1 2; do
    curl -fsS "http://localhost:9091/flower/search?keyword=FR03SORT-&sort=$sort&page=$page"
  done
done
```

## 核对两页结果

| 排序 | 第 1 页 ID 尾三位，按返回顺序 | 第 2 页 ID 尾三位 |
| --- | --- | --- |
| `price_asc` | 101, 103, 105, 107, 109, 111, 102, 104, 106, 108 | 110, 112 |
| `price_desc` | 102, 104, 106, 108, 110, 112, 101, 103, 105, 107 | 109, 111 |
| `newest` | 112, 111, 110, 109, 108, 107, 106, 105, 104, 103 | 102, 101 |

升序先出 80 元组，降序先出 120 元组。跨页的同价组仍按 ID 升序；`newest` 按不同时间倒序。各排序都应返回 `code = "200"`、`total = 12`，第 1 页 10 条、第 2 页 2 条；两页合计无重复或遗漏。

**本次实测（2026-12-12）**　`price_asc`、`price_desc`、`newest` 两页全部通过，实际 ID 顺序与上表一致。每页的页码、总数与页数同时核对通过。

完成后仅在本轮独立测试库清理夹具。

```sql
DELETE FROM flower
WHERE id BETWEEN 910101 AND 910114 AND name LIKE 'FR03SORT-%';
```

依据 [需求验收及排序规则](https://github.com/Longqc666/243-25-project/blob/main/requirements/requirements.md#L47-L59)。
