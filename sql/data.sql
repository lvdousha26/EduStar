USE edu_star;

INSERT IGNORE INTO sys_role (id, role_name) VALUES
(1, 'TEACHER'),
(2, 'STUDENT');

INSERT IGNORE INTO user (id, username, password, real_name, phone, email, avatar_url, status, last_login_time, create_time, update_time) VALUES
(1,  'teacher_admin',   '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统教师',     '13800000001', 'admin@edustar.com',      NULL, 1, '2026-01-15 08:00:00', '2025-12-01 09:00:00', '2026-01-15 08:00:00'),
(2,  'teacher_zhang',   '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '张教授',       '13800000002', 'zhang@edustar.com',      NULL, 1, '2026-01-15 09:30:00', '2025-12-02 10:00:00', '2026-01-15 09:30:00'),
(3,  'teacher_chen',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '陈老师',       '13800000003', 'chen@edustar.com',       NULL, 1, '2026-01-14 16:45:00', '2025-12-03 08:30:00', '2026-01-14 16:45:00'),
(4,  'teacher_liu',     '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '刘老师',       '13800000004', 'liu@edustar.com',        NULL, 1, '2026-01-13 10:00:00', '2025-12-04 11:00:00', '2026-01-13 10:00:00'),
(5,  'student_li',      '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '李同学',       '13800000005', 'li@edustar.com',         NULL, 1, '2026-01-15 10:15:00', '2025-12-05 13:00:00', '2026-01-15 10:15:00'),
(6,  'student_wang',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '王同学',       '13800000006', 'wang@edustar.com',       NULL, 1, '2026-01-14 14:00:00', '2025-12-06 14:00:00', '2026-01-14 14:00:00'),
(7,  'student_zhao',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '赵同学',       '13800000007', 'zhao@edustar.com',       NULL, 1, '2026-01-13 11:20:00', '2025-12-07 15:00:00', '2026-01-13 11:20:00'),
(8,  'student_qian',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '钱同学',       '13800000008', 'qian@edustar.com',       NULL, 1, '2026-01-12 09:00:00', '2025-12-08 16:00:00', '2026-01-12 09:00:00'),
(9,  'student_sun',     '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '孙同学',       '13800000009', 'sun@edustar.com',        NULL, 0, NULL,                    '2025-12-09 10:00:00', '2025-12-09 10:00:00'),
(10, 'student_zhou',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '周同学',       '13800000010', 'zhou@edustar.com',       NULL, 1, '2026-01-10 15:30:00', '2025-12-10 09:00:00', '2026-01-10 15:30:00');

INSERT IGNORE INTO user_role (id, user_id, role_id) VALUES
(1,  1,  1),   -- teacher_admin → TEACHER
(2,  2,  1),   -- teacher_zhang → TEACHER
(3,  3,  1),   -- teacher_chen  → TEACHER
(4,  4,  1),   -- teacher_liu   → TEACHER
(5,  5,  2),   -- student_li    → STUDENT
(6,  6,  2),   -- student_wang  → STUDENT
(7,  7,  2),   -- student_zhao  → STUDENT
(8,  8,  2),   -- student_qian  → STUDENT
(9,  9,  2),   -- student_sun   → STUDENT（禁用）
(10, 10, 2);   -- student_zhou  → STUDENT

INSERT IGNORE INTO announcement (id, title, content, publisher_id, scope, class_id, status, create_time, update_time) VALUES
(1, '关于期末考试安排的通知', '各位同学：\n\n本学期期末考试将于2026年1月20日至1月25日进行，请同学们提前做好复习准备。\n\n具体考试安排如下：\n- 1月20日：数据结构\n- 1月22日：操作系统\n- 1月25日：计算机网络\n\n请携带学生证准时参加考试。\n\n教务处\n2026年1月10日', 2, 'ALL', NULL, 1, '2026-01-10 09:00:00', '2026-01-10 09:00:00'),
(2, '软件工程1班实验课调课通知', '软件工程1班的同学请注意：\n\n原定于1月16日（周四）下午的实验课因故调整至1月17日（周五）上午9:00-11:30，地点不变（实验楼A302）。\n\n请相互转告，按时参加。\n\n张教授\n2026年1月12日', 2, 'CLASS', 1, 1, '2026-01-12 14:00:00', '2026-01-12 14:00:00'),
(3, '寒假课程资源开放通知', '各位同学：\n\n寒假期间（1月27日-2月20日），平台所有课程资源将继续开放访问。\n\n推荐寒假学习计划：\n1. 回顾本学期薄弱知识点\n2. 预习下学期课程内容\n3. 参与闯关学习挑战，赢取金币奖励\n\n祝大家寒假愉快！\n\n计算机智慧教育平台\n2026年1月15日', 1, 'ALL', NULL, 1, '2026-01-15 08:00:00', '2026-01-15 08:00:00');

INSERT IGNORE INTO file_metadata (id, original_name, stored_name, file_type, file_size, url, uploader_id, uploader_name, business_type, business_id, version, deleted, create_time, update_time) VALUES
(1, 'Git代码管理规范.md','60691600b9fa499bb6b38bc284d3653d.md','text/markdown',6051,'/files/60691600b9fa499bb6b38bc284d3653d.md',5,'李同学','homework',12345,1,0,'2026-07-03 16:19:03','2026-07-03 16:19:03');

-- ============================================================
-- 论坛示例数据
-- ============================================================
INSERT IGNORE INTO forum_post (id, title, content, author_id, category, is_pinned, is_deleted, like_count, comment_count, view_count, create_time, update_time) VALUES
(1, '数据结构期末复习资料整理',
 '# 数据结构期末复习资料\n\n## 一、重点章节\n\n### 1. 线性表\n- 顺序表与链表的区别\n- 单链表、双向链表、循环链表\n\n### 2. 栈与队列\n- 栈：先进后出（FILO）\n- 队列：先进先出（FIFO）\n- 循环队列的判空/判满条件\n\n### 3. 树与二叉树\n- 二叉树的四种遍历方式\n- 哈夫曼树与哈夫曼编码\n\n```c\n// 二叉树中序遍历非递归实现\nvoid inorder(TreeNode* root) {\n    Stack* s = createStack();\n    TreeNode* p = root;\n    while (p || !isEmpty(s)) {\n        if (p) {\n            push(s, p);\n            p = p->left;\n        } else {\n            p = pop(s);\n            printf("%d ", p->val);\n            p = p->right;\n        }\n    }\n}\n```\n\n## 二、常见考点\n\n1. **时间复杂度分析**：重点掌握快排、归并、堆排序\n2. **图的遍历**：DFS与BFS的递归/非递归实现\n3. **最短路径**：Dijkstra算法、Floyd算法\n\n大家加油复习！有疑问可以在评论区交流。',
 2, 'study', 1, 0, 28, 4, 156, '2026-01-10 08:30:00', '2026-01-13 16:20:00'),

(2, '分享我的Python学习路线，从入门到进阶',
 '## 我的Python学习路线\n\n### 第一阶段：基础语法（2周）\n- 变量、数据类型、运算符\n- 条件判断（if/elif/else）\n- 循环（for/while）\n- 函数定义与调用\n\n### 第二阶段：数据结构（2周）\n- 列表、元组、字典、集合\n- 列表推导式\n- 字符串常用操作\n\n### 第三阶段：面向对象（1周）\n- 类与对象\n- 继承与多态\n- 魔术方法\n\n### 第四阶段：常用库（2周）\n```python\n# NumPy 基础\nimport numpy as np\narr = np.array([1, 2, 3, 4, 5])\nprint(arr.mean(), arr.std())\n\n# Pandas 数据处理\nimport pandas as pd\ndf = pd.read_csv(''data.csv'')\nprint(df.describe())\n```\n\n> 学习贵在坚持，每天写一点代码比一次性看很多教程更有效！\n\n大家有其他好的学习资源也欢迎分享~',
 5, 'share', 0, 0, 15, 2, 89, '2026-01-12 14:20:00', '2026-01-14 09:15:00'),

(3, '求助：非递归遍历二叉树到底怎么理解？',
 '最近在学二叉树遍历，递归写法很好理解，但用栈实现的非递归遍历一直搞不明白。\n\n特别是**中序遍历的非递归实现**，看了好几篇文章还是似懂非懂。\n\n```java\n// 这部分为什么要先一直往左走？\nwhile (curr != null || !stack.isEmpty()) {\n    while (curr != null) {\n        stack.push(curr);\n        curr = curr.left;\n    }\n    curr = stack.pop();\n    // 访问节点\n    curr = curr.right;\n}\n```\n\n有没有大佬能**通俗地讲一下**这个过程？感激不尽！',
 6, 'question', 0, 0, 8, 3, 67, '2026-01-13 10:00:00', '2026-01-13 18:30:00');

INSERT IGNORE INTO forum_comment (id, post_id, parent_id, reply_to_user_id, author_id, content, is_deleted, like_count, create_time) VALUES
-- 帖子1的评论
(1, 1, NULL, NULL, 5, '太有用了！正好在复习数据结构，整理得很清晰 👍', 0, 5, '2026-01-10 10:00:00'),
(2, 1, NULL, NULL, 6, '补充一下：Dijkstra算法也是常考点，建议也加上', 0, 3, '2026-01-10 11:30:00'),
(3, 1, 2, 6, 2, '@王同学 好建议，我已经补充到原文了。另外Floyd算法考得少一些，可以选看。', 0, 4, '2026-01-10 14:00:00'),
(4, 1, NULL, NULL, 7, '哈夫曼编码那块还是有点模糊，有大佬能再讲讲吗？', 0, 1, '2026-01-12 09:00:00'),
-- 帖子2的评论
(5, 2, NULL, NULL, 6, '总结得很棒！请问你大概花多长时间完成了这四个阶段？', 0, 2, '2026-01-12 16:00:00'),
(6, 2, 5, 6, 5, '@王同学 大概两个月左右，每天2-3小时，周末多一些。关键是坚持写代码，光看教程没用~', 0, 3, '2026-01-12 17:30:00'),
-- 帖子3的评论
(7, 3, NULL, NULL, 2, '递归的本质是**函数调用栈**，非递归就是**手动用Stack模拟**这个过程。\n\n你可以把递归想象成“让JVM替你压栈”，非递归就是“你自己来管理这个栈”。\n\n核心思路：\n1. 先一直往左走，走过的节点全部压栈\n2. 走到头了，弹出栈顶（此时就是最左下的节点），访问它\n3. 然后转向它的右子树，对右子树重复这个过程', 0, 7, '2026-01-13 11:00:00'),
(8, 3, 7, 2, 6, '@张教授 感谢讲解！这么一说清楚多了，原来就是手动模拟递归栈的过程。我再消化消化。', 0, 2, '2026-01-13 12:00:00'),
(9, 3, NULL, NULL, 5, '建议画图跟着走一遍，纸上画树+压栈出栈的过程，比只看代码快得多', 0, 3, '2026-01-13 15:00:00');

