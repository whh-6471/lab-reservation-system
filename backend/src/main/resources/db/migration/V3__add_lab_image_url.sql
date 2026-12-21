-- ============================================================
-- Flyway V3：实验室封面图片
-- 通过上传接口保存的图片 URL 存入 lab_info.image_url，
-- 前端用它显示实验室列表和详情页的封面图。
-- ============================================================
ALTER TABLE lab_info
    ADD COLUMN image_url VARCHAR(255) DEFAULT NULL COMMENT '实验室封面图 URL';
