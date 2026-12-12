-- 本地演示数据。演示账号密码已保存为 BCrypt 哈希。
-- 不要在生产环境执行，也不要把真实账号密码写进本文件。
USE `FlowerShopSystem`;

INSERT INTO `admin` (`username`, `password`, `name`, `role`)
SELECT 'BOSS', '$2a$10$l1kQHG92kKctSi5OKGlNBenAj9cifaXSiPr/2fHkABio2j3N7TEaa', '花店老板', 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM `admin` WHERE `username` = 'BOSS');

INSERT INTO `employee` (`username`, `password`, `name`, `sex`, `roly`, `salary`, `role`)
SELECT 'staff', '$2a$10$docTfuaRfIONl7jEytcVi.N0kfHw0OyGObv8i5lXt/d4qYmtPYk5W', '店员', '女', '店员', 5000.00, 'EMPLOYEE'
WHERE NOT EXISTS (SELECT 1 FROM `employee` WHERE `username` = 'staff');

INSERT INTO `customer` (`username`, `password`, `name`, `phone`, `address`, `role`)
SELECT 'customer', '$2a$10$sfhCxwG1QQH4qco4x2JXDuQcijt99cs.zJw5U.PxVP5XM5qXMLw0O', '演示顾客', '13800000000', '演示地址', 'CUSTOMER'
WHERE NOT EXISTS (SELECT 1 FROM `customer` WHERE `username` = 'customer');

INSERT INTO `flower` (`name`, `stock`, `meaning`, `image`, `price`)
SELECT '红玫瑰', 50, '热烈的爱', '', 99.00
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '红玫瑰');

INSERT INTO `flower` (`name`, `stock`, `meaning`, `image`, `price`)
SELECT '白玫瑰', 30, '纯洁与尊敬', '', 89.00
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '白玫瑰');

INSERT INTO `flower` (`name`, `stock`, `meaning`, `image`, `price`)
SELECT '向日葵', 20, '沉默的爱与阳光', '', 69.00
WHERE NOT EXISTS (SELECT 1 FROM `flower` WHERE `name` = '向日葵');
