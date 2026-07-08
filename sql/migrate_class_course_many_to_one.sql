-- 班级与课程：一对一 → 多对一（同一课程可开设多个班级）
ALTER TABLE class DROP FOREIGN KEY fk_class_course;
ALTER TABLE class DROP INDEX uk_class_course, ADD INDEX idx_class_course (course_id), ADD CONSTRAINT fk_class_course FOREIGN KEY (course_id) REFERENCES course (id);
