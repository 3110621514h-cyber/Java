CREATE DATABASE IF NOT EXISTS `mybatis_db` DEFAULT CHARACTER SET utf8mb4;
USE `mybatis_db`;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `after_sales`;
DROP TABLE IF EXISTS `purchase_item`;
DROP TABLE IF EXISTS `purchase_order`;
DROP TABLE IF EXISTS `supplier_product`;
DROP TABLE IF EXISTS `product`;
DROP TABLE IF EXISTS `supplier`;
DROP TABLE IF EXISTS `customer`;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE `customer` (
  `customer_id` INT NOT NULL AUTO_INCREMENT,
  `customer_name` VARCHAR(100) NOT NULL,
  `phone` VARCHAR(30),
  PRIMARY KEY (`customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `supplier` (
  `supplier_id` INT NOT NULL AUTO_INCREMENT,
  `supplier_name` VARCHAR(100) NOT NULL,
  `phone` VARCHAR(30),
  PRIMARY KEY (`supplier_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `product` (
  `product_id` INT NOT NULL AUTO_INCREMENT,
  `product_name` VARCHAR(200) NOT NULL,
  `specification` VARCHAR(200),
  PRIMARY KEY (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `supplier_product` (
  `supplier_id` INT NOT NULL,
  `product_id` INT NOT NULL,
  `supply_price` DECIMAL(12,2),
  PRIMARY KEY (`supplier_id`, `product_id`),
  FOREIGN KEY (`supplier_id`) REFERENCES `supplier` (`supplier_id`),
  FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `purchase_order` (
  `order_id` INT NOT NULL AUTO_INCREMENT,
  `customer_id` INT NOT NULL,
  `ordered_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`order_id`),
  FOREIGN KEY (`customer_id`) REFERENCES `customer` (`customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `purchase_item` (
  `item_id` INT NOT NULL AUTO_INCREMENT,
  `order_id` INT NOT NULL,
  `supplier_id` INT NOT NULL,
  `product_id` INT NOT NULL,
  `quantity` INT NOT NULL,
  `unit_price` DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (`item_id`),
  FOREIGN KEY (`order_id`) REFERENCES `purchase_order` (`order_id`),
  FOREIGN KEY (`supplier_id`, `product_id`) REFERENCES `supplier_product` (`supplier_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `after_sales` (
  `after_sales_id` INT NOT NULL AUTO_INCREMENT,
  `item_id` INT NOT NULL,
  `service_supplier_id` INT NOT NULL,
  `description` VARCHAR(500) NOT NULL,
  `status` VARCHAR(30) NOT NULL DEFAULT 'pending',
  PRIMARY KEY (`after_sales_id`),
  FOREIGN KEY (`item_id`) REFERENCES `purchase_item` (`item_id`),
  FOREIGN KEY (`service_supplier_id`) REFERENCES `supplier` (`supplier_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO `customer` (`customer_name`, `phone`) VALUES
('张三', '13800000001'), ('李四', '13900000002');
INSERT INTO `supplier` (`supplier_name`, `phone`) VALUES
('华南电子供应商', '0755-10000001'), ('北方数码供应商', '010-20000002');
INSERT INTO `product` (`product_name`, `specification`) VALUES
('无线键盘', 'KB-100'), ('蓝牙耳机', 'BT-200'), ('显示器', '24英寸');
INSERT INTO `supplier_product` VALUES
(1, 1, 89.00), (1, 2, 159.00), (2, 2, 145.00), (2, 3, 799.00);
INSERT INTO `purchase_order` (`customer_id`) VALUES (1), (2);
INSERT INTO `purchase_item` (`order_id`, `supplier_id`, `product_id`, `quantity`, `unit_price`) VALUES
(1, 1, 1, 2, 99.00), (1, 1, 2, 1, 179.00),
(2, 2, 2, 1, 169.00), (2, 2, 3, 1, 899.00);
INSERT INTO `after_sales` (`item_id`, `service_supplier_id`, `description`, `status`) VALUES
(2, 1, '耳机左侧无声音', 'pending'), (4, 2, '显示器出现闪屏', 'processing');
