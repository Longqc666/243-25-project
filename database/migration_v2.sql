-- MySQL 8.0.16+. Apply after database/schema.sql with application writers stopped.
-- Keep legacy rows and columns. Legacy flowers require explicit ownership and publication.
USE `FlowerShopSystem`;

-- One ALTER per table keeps the guard and that table's complete v2 shape together.
-- A retry after an interrupted run skips an already completed ALTER.
SET @migration_v2_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = 'flower' AND column_name = 'merchant_id'),
    'DO 0',
    'ALTER TABLE `flower`
        ADD COLUMN `merchant_id` int NULL,
        ADD COLUMN `status` varchar(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT ''OFF_SHELF'',
        ADD COLUMN `category` varchar(64) NULL,
        ADD COLUMN `occasion` varchar(128) NULL,
        ADD COLUMN `color` varchar(64) NULL,
        ADD COLUMN `festival` varchar(128) NULL,
        ADD COLUMN `earliest_delivery_date` date NULL,
        ADD COLUMN `listed_at` datetime(6) NULL,
        ADD COLUMN `version` bigint unsigned NOT NULL DEFAULT 0,
        ADD CONSTRAINT `fk_flower_merchant` FOREIGN KEY (`merchant_id`) REFERENCES `employee` (`id`),
        ADD CONSTRAINT `ck_flower_status` CHECK (`status` IN (''OFF_SHELF'', ''ON_SHELF'')),
        ADD CONSTRAINT `ck_flower_listed_fields` CHECK (`status` <> ''ON_SHELF'' OR (`stock` IS NOT NULL AND `stock` >= 0 AND `price` IS NOT NULL AND `price` > 0 AND `merchant_id` IS NOT NULL AND `listed_at` IS NOT NULL)),
        ADD INDEX `idx_flower_catalog_listed` (`status`, `listed_at`, `id`),
        ADD INDEX `idx_flower_catalog_price` (`status`, `price`, `listed_at`, `id`)'
);
PREPARE migration_v2_stmt FROM @migration_v2_sql;
EXECUTE migration_v2_stmt;
DEALLOCATE PREPARE migration_v2_stmt;

SET @migration_v2_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = 'orders' AND column_name = 'order_no'),
    'DO 0',
    'ALTER TABLE `orders`
        ADD COLUMN `order_no` varchar(64) NULL,
        ADD COLUMN `total_amount` decimal(12,2) NULL,
        ADD COLUMN `delivery_date` date NULL,
        ADD COLUMN `fulfillment_type` varchar(32) NULL,
        ADD COLUMN `created_at` datetime(6) NULL,
        ADD COLUMN `cancelled_at` datetime(6) NULL,
        ADD COLUMN `idempotency_key` varbinary(128) NULL,
        ADD COLUMN `cancel_idempotency_key` varbinary(128) NULL,
        ADD CONSTRAINT `ck_orders_v2_header` CHECK (
            `order_no` IS NULL OR (
                `customerId` IS NOT NULL AND `status` IS NOT NULL AND `status` IN (''VALID'', ''CANCELLED'', ''COMPLETED'')
                AND `total_amount` IS NOT NULL AND `total_amount` >= 0 AND `delivery_date` IS NOT NULL
                AND `fulfillment_type` IS NOT NULL AND `created_at` IS NOT NULL AND `idempotency_key` IS NOT NULL
                AND ((`status` = ''CANCELLED'' AND `cancelled_at` IS NOT NULL AND `cancel_idempotency_key` IS NOT NULL)
                    OR (`status` <> ''CANCELLED'' AND `cancelled_at` IS NULL AND `cancel_idempotency_key` IS NULL))
            )
        ),
        ADD UNIQUE KEY `uk_orders_order_no` (`order_no`),
        ADD UNIQUE KEY `uk_orders_customer_create_key` (`customerId`, `idempotency_key`),
        ADD UNIQUE KEY `uk_orders_customer_cancel_key` (`customerId`, `cancel_idempotency_key`),
        ADD INDEX `idx_orders_customer_created` (`customerId`, `created_at`, `id`)'
);
PREPARE migration_v2_stmt FROM @migration_v2_sql;
EXECUTE migration_v2_stmt;
DEALLOCATE PREPARE migration_v2_stmt;

CREATE TABLE IF NOT EXISTS `order_item` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `order_id` int NOT NULL,
    `flower_id` int NOT NULL,
    `flower_name_snapshot` varchar(255) NOT NULL,
    `unit_price_snapshot` decimal(10,2) NOT NULL,
    `quantity` int NOT NULL,
    `amount` decimal(12,2) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_item_order` (`order_id`),
    CONSTRAINT `fk_order_item_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
    CONSTRAINT `fk_order_item_flower` FOREIGN KEY (`flower_id`) REFERENCES `flower` (`id`),
    CONSTRAINT `ck_order_item_quantity` CHECK (`quantity` BETWEEN 1 AND 99),
    CONSTRAINT `ck_order_item_amount` CHECK (`unit_price_snapshot` > 0 AND `amount` = `unit_price_snapshot` * `quantity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `stock_change` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `flower_id` int NOT NULL,
    `order_id` int NULL,
    `change_type` varchar(16) NOT NULL,
    `delta` int NOT NULL,
    `before_qty` int NOT NULL,
    `after_qty` int NOT NULL,
    `operator_id` int NOT NULL,
    `reason` varchar(255) NULL,
    `created_at` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stock_change_order_type` (`order_id`, `change_type`),
    KEY `idx_stock_change_flower_time` (`flower_id`, `created_at`),
    CONSTRAINT `fk_stock_change_flower` FOREIGN KEY (`flower_id`) REFERENCES `flower` (`id`),
    CONSTRAINT `fk_stock_change_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
    CONSTRAINT `ck_stock_change_qty` CHECK (`before_qty` >= 0 AND `after_qty` >= 0 AND `after_qty` = `before_qty` + `delta`),
    CONSTRAINT `ck_stock_change_type` CHECK (
        (`change_type` = 'RESERVE' AND `order_id` IS NOT NULL AND `delta` < 0)
        OR (`change_type` = 'RELEASE' AND `order_id` IS NOT NULL AND `delta` > 0)
        OR (`change_type` = 'ADJUST' AND `order_id` IS NULL AND `delta` <> 0)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `order_status_log` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `order_id` int NOT NULL,
    `from_status` varchar(16) NULL,
    `to_status` varchar(16) NOT NULL,
    `operator_id` int NOT NULL,
    `created_at` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_status_log_transition` (`order_id`, `to_status`),
    CONSTRAINT `fk_order_status_log_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
    CONSTRAINT `ck_order_status_log_transition` CHECK (
        (`from_status` IS NULL AND `to_status` = 'VALID')
        OR (`from_status` IS NOT NULL AND `from_status` = 'VALID' AND `to_status` = 'CANCELLED')
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
