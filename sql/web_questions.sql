-- Web全栈开发 闯关题目（每关1-2题）
-- 编码: UTF-8

-- ==================== Level 14: HTML标签基础 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(14, 'SINGLE_CHOICE', 'HTML中哪个标签用于定义段落？', '<p>', '<div>', '<span>', '<br>', 'A', '<p>标签定义段落，<div>是块级容器。', 1),
(14, 'FILL_BLANK', '用于创建超链接的标签是____。', NULL, NULL, NULL, NULL, 'a', '<a>标签通过href属性指定链接地址。', 2);

-- ==================== Level 15: CSS选择器与盒模型 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(15, 'SINGLE_CHOICE', '选择class为"box"的元素使用什么选择器？', '#box', '.box', 'box', '*box', 'B', '.box选择class，#box选择id，*是通配符。', 1),
(15, 'FILL_BLANK', '设置元素内边距的CSS属性是____。', NULL, NULL, NULL, NULL, 'padding', 'padding控制内容与边框之间的间距。', 2);

-- ==================== Level 16: Flex与Grid布局 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(16, 'SINGLE_CHOICE', 'Flex中justify-content控制哪个方向对齐？', '交叉轴', '主轴', '垂直方向', '层叠方向', 'B', 'justify-content控制主轴对齐，align-items控制交叉轴。', 1),
(16, 'FILL_BLANK', 'Grid布局定义列使用____属性。', NULL, NULL, NULL, NULL, 'grid-template-columns', 'grid-template-columns定义网格列，如：1fr 2fr 1fr。', 2);

-- ==================== Level 17: 基础语法与数据类型 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(17, 'SINGLE_CHOICE', 'typeof null的结果是什么？', '"null"', '"undefined"', '"object"', '"boolean"', 'C', '这是JS历史遗留bug，判定null应用=== null。', 1),
(17, 'FILL_BLANK', 'ES6声明常量的关键字是____。', NULL, NULL, NULL, NULL, 'const', 'const声明常量不可重新赋值，let声明可变变量。', 2);

-- ==================== Level 18: DOM操作与事件 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(18, 'SINGLE_CHOICE', '通过ID获取DOM元素用什么方法？', 'getElementByClass', 'querySelectorAll', 'getElementById', 'getElementByTag', 'C', 'document.getElementById("id")通过ID获取单个元素。', 1),
(18, 'FILL_BLANK', '为元素添加事件监听使用____方法。', NULL, NULL, NULL, NULL, 'addEventListener', 'addEventListener可绑定多个处理函数，优于onclick属性。', 2);

-- ==================== Level 19: 异步编程 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(19, 'SINGLE_CHOICE', 'Promise对象代表什么？', '同步操作的结果', '异步操作的最终完成或失败', '一个定时器', '一个回调函数', 'B', 'Promise有三种状态：pending、fulfilled、rejected。', 1),
(19, 'FILL_BLANK', 'async函数内使用____等待Promise完成。', NULL, NULL, NULL, NULL, 'await', 'await暂停函数执行直到Promise完成，只能在async内使用。', 2);

-- ==================== Level 20: 组件基础 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(20, 'SINGLE_CHOICE', 'Vue3中创建响应式数据使用什么函数？', 'data()', 'ref()', 'computed()', 'mounted()', 'B', 'ref()创建响应式引用，reactive()创建响应式对象。', 1),
(20, 'FILL_BLANK', '父组件向子组件传数据用____。', NULL, NULL, NULL, NULL, 'props', 'props是父传子的单向通道，子传父用emit触发事件。', 2);

-- ==================== Level 21: 路由与状态管理 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(21, 'SINGLE_CHOICE', '哪个组件用于渲染匹配的路由？', '<router-link>', '<router-view>', '<router-page>', '<router-outlet>', 'B', '<router-view>是路由出口，<router-link>用于导航。', 1),
(21, 'FILL_BLANK', 'Pinia中定义store用____函数。', NULL, NULL, NULL, NULL, 'defineStore', 'Pinia是Vue3官方推荐的状态管理库，替代Vuex。', 2);

-- ==================== Level 22: 组合式API ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(22, 'SINGLE_CHOICE', 'computed相比普通函数的优势是？', '执行速度更快', '结果会被缓存', '支持异步', '不需要返回值', 'B', 'computed基于响应式依赖缓存，依赖不变不重新计算。', 1),
(22, 'FILL_BLANK', 'Vue3用____函数监听数据变化。', NULL, NULL, NULL, NULL, 'watch', 'watch(source, callback)监听变化执行副作用。', 2);

-- ==================== Level 23: SpringBoot基础 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(23, 'SINGLE_CHOICE', 'SpringBoot启动类用什么注解？', '@SpringBoot', '@SpringBootApplication', '@Application', '@MainApplication', 'B', '@SpringBootApplication包含@Configuration、@EnableAutoConfiguration、@ComponentScan。', 1),
(23, 'FILL_BLANK', 'Spring管理对象的方式称为____。', NULL, NULL, NULL, NULL, 'IoC', 'IoC控制反转，DI依赖注入是其实现方式。', 2);

-- ==================== Level 24: 数据库与MyBatis-Plus ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(24, 'SINGLE_CHOICE', 'BaseMapper提供什么功能？', '分页查询', '内置CRUD方法', '缓存管理', '事务管理', 'B', '继承BaseMapper<T>自动获得insert/update/deleteById等。', 1),
(24, 'FILL_BLANK', 'MyBatis防注入的占位符是____。', NULL, NULL, NULL, NULL, '#{}', '#{}预编译安全防注入，${}是字符串拼接有风险。', 2);

-- ==================== Level 25: RESTful API设计 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(25, 'SINGLE_CHOICE', '获取资源列表用哪个HTTP方法？', 'POST', 'GET', 'PUT', 'DELETE', 'B', 'GET查询、POST创建、PUT更新、DELETE删除。', 1),
(25, 'FILL_BLANK', 'Spring中REST控制器用____注解。', NULL, NULL, NULL, NULL, 'RestController', '@RestController = @Controller + @ResponseBody，返回JSON。', 2);

-- ==================== Level 26: 前后端联调 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(26, 'SINGLE_CHOICE', 'JWT令牌放在请求头的哪个字段？', 'Content-Type', 'Authorization', 'Cookie', 'X-Token', 'B', 'Authorization: Bearer <token>，后端从此头提取验证。', 1),
(26, 'FILL_BLANK', '跨域问题____在哪一端配置。', NULL, NULL, NULL, NULL, '后端', 'CORS需后端配置允许的源，SpringBoot用@CrossOrigin。', 2);

-- ==================== Level 27: 项目部署 ====================
INSERT INTO edu_star.level_question (level_id, question_type, stem, option_a, option_b, option_c, option_d, correct_answer, explanation, sort_order) VALUES
(27, 'SINGLE_CHOICE', 'Vue项目部署前执行什么命令？', 'npm start', 'npm run build', 'npm run dev', 'npm install', 'B', 'npm run build打包生成dist目录，部署到Nginx。', 1),
(27, 'FILL_BLANK', 'SpringBoot通常打包为____格式。', NULL, NULL, NULL, NULL, 'jar', '打包为可执行jar内嵌Tomcat，java -jar运行。', 2);
