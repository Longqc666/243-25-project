-- v2 演示数据：可售花束（ON_SHELF）与一条售罄样本
-- 前提：已执行 database/schema.sql、database/migration_v2.sql、database/seed_dev.sql
-- 可重复执行：按 name 判重；颜色取值见 README「字段值域」；旧花束（seed_dev.sql 那 3 条）保持 OFF_SHELF 不动。
USE `FlowerShopSystem`;

INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '红玫瑰·经典款', 20, '热烈的爱', '', 199.00, e.id, 'ON_SHELF', '玫瑰', '表白', '红色', '情人节', CURDATE() + INTERVAL 1 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '红玫瑰·经典款');

INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '白玫瑰·简约', 12, '纯洁与尊敬', '', 159.00, e.id, 'ON_SHELF', '玫瑰', '道歉', '白色', NULL, CURDATE() + INTERVAL 1 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '白玫瑰·简约');

INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '粉玫瑰·限定款', 5, '初恋与告白', '', 139.00, e.id, 'ON_SHELF', '玫瑰', '表白', '粉色', '情人节', CURDATE() + INTERVAL 1 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '粉玫瑰·限定款');

INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '蓝玫瑰·静谧', 8, '无法言说的爱', '', 179.00, e.id, 'ON_SHELF', '玫瑰', '纪念日', '蓝色', NULL, CURDATE() + INTERVAL 2 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '蓝玫瑰·静谧');

INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '紫罗兰·暮光', 6, '永恒的守候', '', 149.00, e.id, 'ON_SHELF', '紫罗兰', '生日', '紫色', NULL, CURDATE() + INTERVAL 2 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '紫罗兰·暮光');

INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '橙玫瑰·暖阳', 9, '温暖与热情', '', 119.00, e.id, 'ON_SHELF', '玫瑰', '祝福', '橙色', NULL, CURDATE() + INTERVAL 1 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '橙玫瑰·暖阳');

INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '向日葵·阳光', 5, '沉默的爱与阳光', '', 129.00, e.id, 'ON_SHELF', '向日葵', '祝福', '黄色', NULL, CURDATE() + INTERVAL 1 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '向日葵·阳光');

-- 售罄样本：已上架但库存为 0，检索不返回、详情显示 SOLD_OUT，用于演示状态区分
INSERT INTO `flower`
    (`name`, `stock`, `meaning`, `image`, `price`, `merchant_id`, `status`, `category`, `occasion`, `color`, `festival`, `earliest_delivery_date`, `listed_at`, `version`)
SELECT '红玫瑰·典藏款', 0, '热烈的爱与珍藏', '', 299.00, e.id, 'ON_SHELF', '玫瑰', '纪念日', '红色', '情人节', CURDATE() + INTERVAL 3 DAY, NOW(6), 0
FROM (SELECT `id` FROM `employee` WHERE `username` = 'staff' LIMIT 1) e
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '红玫瑰·典藏款');
