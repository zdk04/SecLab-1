-- Non-destructive demo teacher data for the teacher dashboard.
-- This script creates a demo teacher/admin account and points it at the existing
-- SecLab Demo Class used by seed-demo-scoreboard-data.sql.
-- It does not delete, truncate, reset, or rebuild any historical data.

CREATE DATABASE IF NOT EXISTS `userservice`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

INSERT INTO `userservice`.`class` (`class_name`, `class_detail`, `is_end`)
SELECT 'SecLab Demo Class', 'Demo class for teacher dashboard and scoreboard data', 0
WHERE NOT EXISTS (
  SELECT 1 FROM `userservice`.`class` WHERE `class_name` = 'SecLab Demo Class'
);

SET @teacher_demo_class_id := (
  SELECT `class_id`
  FROM `userservice`.`class`
  WHERE `class_name` = 'SecLab Demo Class'
  ORDER BY `class_id`
  LIMIT 1
);

INSERT INTO `userservice`.`user` (
  `user_student_number`,
  `user_password`,
  `user_name`,
  `user_gender`,
  `user_academy`,
  `user_email`,
  `user_tel`,
  `user_image`,
  `class_id_class_id`,
  `is_admin`,
  `is_deleted`,
  `create_time`
)
SELECT
  'teacher_demo',
  '13c78700203b4e09d8b1f260e463e4ac',
  'SecLab Demo Teacher',
  2,
  'SecLab Demo',
  NULL,
  NULL,
  NULL,
  @teacher_demo_class_id,
  b'1',
  0,
  NOW(6)
WHERE NOT EXISTS (
  SELECT 1
  FROM `userservice`.`user`
  WHERE `user_student_number` = 'teacher_demo'
);

SET @teacher_demo_user_id := (
  SELECT `user_id`
  FROM `userservice`.`user`
  WHERE `user_student_number` = 'teacher_demo'
  LIMIT 1
);

UPDATE `userservice`.`class`
SET `admin_id` = COALESCE(`admin_id`, @teacher_demo_user_id),
    `class_detail` = COALESCE(`class_detail`, 'Demo class for teacher dashboard and scoreboard data')
WHERE `class_id` = @teacher_demo_class_id;
