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

-- ============================================================
-- 课程与章节
-- ============================================================
INSERT IGNORE INTO course (id, name, teacher_id, description, credits, hours, tags, status, student_count, rating) VALUES
(1, '数据结构', 2, '本课程系统讲解常见数据结构及其算法实现，包括线性表、栈与队列、树与二叉树、图论、排序算法等核心内容，培养学生编程思维和算法分析能力。', 4, 64, '数据结构,算法,编程', 1, 48, 4.5),
(2, '程序设计基础（C语言）', 3, '面向大一新生的编程入门课程，从零开始学习C语言基础语法、程序控制结构、函数、数组与指针，通过大量编程练习打下扎实的编程基础。', 3, 48, 'C语言,编程入门', 1, 32, 4.2),
(3, '计算机网络', 4, '系统讲授计算机网络体系结构和各层协议原理，涵盖物理层、数据链路层、网络层、传输层和应用层的核心技术，结合Wireshark实验深入理解网络协议。', 3, 48, '网络,协议,TCP/IP', 1, 36, 4.0);

INSERT IGNORE INTO course_chapter (id, course_id, chapter_name, sort_order, content, video_url) VALUES
(1, 1, '线性表', 1, '线性表是最基本、最简单、最常用的一种数据结构。线性表中数据元素之间是一对一的关系。', NULL),
(2, 1, '栈与队列', 2, '栈是一种后进先出（LIFO）的线性表，队列是一种先进先出（FIFO）的线性表。', NULL),
(3, 1, '树与二叉树', 3, '树形结构是一类重要的非线性数据结构。其中以二叉树最为常用。', NULL),
(4, 2, 'C语言基础', 1, 'C语言是一种通用的、面向过程的编程语言，广泛应用于系统软件与应用软件的开发。', NULL),
(5, 2, '程序控制结构', 2, '程序有三种基本结构：顺序结构、选择结构和循环结构。', NULL),
(6, 3, '网络体系结构', 1, '网络体系结构是指通信系统的整体设计，为网络硬件、软件、协议、存取控制和拓扑提供标准。', NULL),
(7, 3, '传输层协议', 2, '传输层为应用进程提供端到端的逻辑通信服务，是网络体系结构中的关键层次。', NULL);

INSERT IGNORE INTO course_level (id, chapter_id, level_name, sort_order, prerequisite_level_id, required_stars, coin_reward) VALUES
(1, 1, '顺序表基础', 1, NULL, 0, 10),
(2, 1, '链表操作', 2, 1, 1, 15),
(3, 1, '线性表综合应用', 3, 2, 2, 20),
(4, 2, '栈的实现', 1, 3, 1, 10),
(5, 2, '队列与循环队列', 2, 4, 1, 15),
(6, 3, '二叉树遍历', 1, 5, 2, 15),
(7, 3, '二叉搜索树', 2, 6, 1, 20),
(8, 4, '变量与数据类型', 1, NULL, 0, 5),
(9, 4, '输入输出', 2, 8, 1, 10),
(10, 5, '条件判断', 1, 9, 1, 10),
(11, 5, '循环结构', 2, 10, 1, 15),
(12, 6, 'OSI模型', 1, NULL, 0, 10),
(13, 6, 'TCP/IP协议栈', 2, 12, 1, 15),
(14, 7, 'TCP协议详解', 1, 13, 2, 20);

INSERT IGNORE INTO level_question (id, level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(1, 1, 'SINGLE_CHOICE', '在顺序表中，访问第i个元素的时间复杂度是？', 'O(n)', 'O(1)', 'O(log n)', 'O(n^2)', 'B', '顺序表支持随机访问，通过下标可以直接访问任意位置的元素，时间复杂度为O(1)。', 1),
(2, 1, 'SINGLE_CHOICE', '顺序表插入元素时，最坏情况下需要移动多少个元素？', '0个', '1个', 'n个', 'n-1个', 'C', '在表头插入元素时，需要将n个元素全部后移一位，时间复杂度为O(n)。', 2),
(3, 2, 'SINGLE_CHOICE', '在单链表中删除p所指结点的后继结点，需要执行哪个操作？', 'p = p->next', 'p->next = p->next->next', 'p->next = NULL', 'free(p->next)', 'B', '将p的后继指针指向后继的后继，即可跳过被删除的结点。', 1),
(4, 2, 'SINGLE_CHOICE', '带头结点的单链表head为空的条件是？', 'head == NULL', 'head->next == NULL', 'head->next == head', 'head != NULL', 'B', '带头结点的单链表，头结点的next指针为空时，链表为空。', 2),
(5, 4, 'SINGLE_CHOICE', '栈的特点是？', '先进先出', '先进后出', '随机存取', '按值存取', 'B', '栈(Stack)是一种LIFO的数据结构，即后进先出。', 1),
(6, 4, 'SINGLE_CHOICE', '表达式 a*(b+c)-d 的后缀表达式（逆波兰式）是？', 'abc+*d-', 'abc*+d-', 'ab+c*d-', 'abc+d*-', 'A', '中缀转后缀：a*(b+c)-d 转为 abc+*d-', 2),
(7, 6, 'SINGLE_CHOICE', '二叉树的中序遍历序列中，根节点位于？', '序列最前', '序列最后', '左右子树之间', '不确定', 'C', '中序遍历顺序为：左子树 -> 根节点 -> 右子树。', 1),
(8, 6, 'SINGLE_CHOICE', '深度为k的完全二叉树最多有多少个结点？', '2^k', '2^k - 1', '2^(k-1)', '2^k + 1', 'B', '深度为k的完全二叉树最多有2^k - 1个结点（满二叉树）。', 2),
(9, 8, 'SINGLE_CHOICE', 'C语言中，int类型通常占几个字节？', '2', '4', '8', '1', 'B', '在大多数现代编译器中，int类型占4个字节（32位）。', 1),
(10, 8, 'FILL_BLANK', 'C语言中，用关键字 _____ 定义常量。', NULL, NULL, NULL, NULL, 'const', 'const关键字用于定义不可修改的常量变量。', 2),
(11, 10, 'SINGLE_CHOICE', 'int x=5; if(x>3) x+=2; else x-=2; 执行后x的值是？', '3', '5', '7', '10', 'C', 'x=5>3为真，执行x+=2，x变为7。', 1),
(12, 10, 'SINGLE_CHOICE', 'switch语句中，每个case分支结束通常需要什么语句？', 'continue', 'break', 'return', 'exit', 'B', 'break用于跳出switch语句，防止穿透到下一个case。', 2),
(13, 12, 'SINGLE_CHOICE', 'OSI参考模型共有几层？', '5', '4', '7', '8', 'C', 'OSI参考模型分为7层：物理层、数据链路层、网络层、传输层、会话层、表示层、应用层。', 1),
(14, 12, 'SINGLE_CHOICE', '路由器工作在OSI的哪一层？', '物理层', '数据链路层', '网络层', '传输层', 'C', '路由器根据IP地址进行分组转发，工作在网络层（第三层）。', 2);

-- ============================================================
-- 班级
-- ============================================================
INSERT IGNORE INTO class (id, course_id, teacher_id, class_name, invite_code) VALUES
(1, 1, 2, '数据结构1班', 'ABC123'),
(2, 2, 3, '程序设计1班', 'DEF456'),
(3, 3, 4, '计算机网络1班', 'GHI789');

INSERT IGNORE INTO user_class (user_id, class_id) VALUES
(5, 1), (6, 1), (7, 1),
(8, 2), (10, 2),
(5, 3), (8, 3);

-- ============================================================
-- Banner
-- ============================================================
INSERT IGNORE INTO banner (id, image_url, title, subtitle, button_text, button_link, bg_color, sort_order, is_active) VALUES
(1, '/uploads/banners/dev-banner-1.jpg', '新学期编程挑战赛', '参与闯关挑战，赢取丰厚金币奖励', '立即挑战', '/student/challenges', 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', 1, 1),
(2, '/uploads/banners/dev-banner-2.jpg', 'AI编程助手全新上线', '智能代码分析，实时学习建议', '立即体验', '/student/home', 'linear-gradient(135deg, #11998e 0%, #38ef7d 100%)', 2, 1),
(3, '/uploads/banners/dev-banner-3.jpg', '数据结构精品课程', '系统学习数据结构与算法，构建编程核心能力', '开始学习', '/student/courses', 'linear-gradient(135deg, #fc4a1a 0%, #f7b733 100%)', 3, 0);

-- ============================================================
-- OJ题目
-- ============================================================
INSERT IGNORE INTO oj_problem (id, title, description, input_description, output_description, hint, difficulty, tags, time_limit_ms, memory_limit_kb, teacher_id, is_public) VALUES
(1, 'A+B Problem', '输入两个整数 A 和 B，输出它们的和。', '一行，两个整数 A 和 B，以空格分隔。', '一个整数，即 A+B 的结果。', '使用 scanf 读取输入，printf 输出结果。', 'EASY', '入门,基础', 1000, 65536, 2, 1),
(2, '判断闰年', '输入一个年份，判断该年份是否为闰年。闰年判断规则：能被4整除但不能被100整除，或者能被400整除。', '一个正整数 year (1 <= year <= 9999)。', '如果是闰年输出 YES，否则输出 NO。', '注意区分能整除和不能整除的条件组合。', 'EASY', '条件判断', 1000, 65536, 2, 1),
(3, '斐波那契数列', '计算斐波那契数列的第 n 项。F(1)=1, F(2)=1, F(n)=F(n-1)+F(n-2) (n>2)', '一个正整数 n (1 <= n <= 30)。', '斐波那契数列第 n 项的值。', '可以用迭代或递归方法解决。', 'MEDIUM', '循环,递归', 1000, 65536, 2, 1);

-- ============================================================
-- 作业
-- ============================================================
INSERT IGNORE INTO homework (id, title, content, class_id, teacher_id, deadline) VALUES
(1, '线性表编程练习', '1. 实现一个顺序表的基本操作（插入、删除、查找）\n2. 实现一个单链表的逆置操作\n3. 比较两种实现的时间复杂度\n\n提交格式: 提交 .c 源代码文件', 1, 2, '2026-07-30 23:59:59'),
(2, 'C语言循环编程练习', '1. 使用 for 循环输出乘法口诀表\n2. 使用 while 循环判断一个数是否为素数\n3. 使用循环嵌套打印图案\n\n提交说明: 每个题目一个 .c 源文件', 2, 3, '2026-07-25 23:59:59');

