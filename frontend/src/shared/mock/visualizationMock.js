export const dashboardMock = {
  // 首页推荐 / 分类 / 配色
  home: {
    recommendTabs: ['最受欢迎', '最近上新', '与你匹配'],
    trendTabs: ['数据结构', 'AI热门', '编程实战'],
    categories: [
      { icon: 'Monitor', label: '编程', color: '#409eff' },
      { icon: 'Cpu', label: 'AI', color: '#67c23a' },
      { icon: 'DataBoard', label: '数据', color: '#e6a23c' },
      { icon: 'Finished', label: '数学', color: '#f56c6c' },
      { icon: 'Connection', label: '网络', color: '#909399' },
      { icon: 'Brush', label: '设计', color: '#8e44ad' },
      { icon: 'Notebook', label: '英语', color: '#2ecc71' },
    ],
    colorPool: [
      'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
      'linear-gradient(135deg, #11998e 0%, #38ef7d 100%)',
      'linear-gradient(135deg, #fc4a1a 0%, #f7b733 100%)',
      'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
      'linear-gradient(135deg, #e040fb 0%, #ff6e40 100%)',
      'linear-gradient(135deg, #00bfa5 0%, #546e7a 100%)',
      'linear-gradient(135deg, #2e7d32 0%, #1565c0 100%)',
      'linear-gradient(135deg, #e65100 0%, #ff6d00 100%)',
      'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
      'linear-gradient(135deg, #fa709a 0%, #fee140 100%)',
      'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
      'linear-gradient(135deg, #fccb90 0%, #d57eeb 100%)',
    ],
  },

  // 管理端首页大屏图表数据
  dashboard: {
    monthlyUsers: [48, 54, 61, 73, 68, 86, 92, 101, 96, 108, 117, 124],
    dailyActive: [92, 108, 113, 125, 131, 127, 142, 148, 153, 149, 160, 168, 176, 172, 165, 171, 183, 190, 188, 177, 169, 174, 180, 186, 192, 197, 201, 198, 204, 210],
    paidVsFree: [
      { value: 356, name: '已付费' },
      { value: 924, name: '未付费' },
    ],
    classDistribution: [
      { name: '一班', value: 86 },
      { name: '二班', value: 74 },
      { name: '三班', value: 92 },
      { name: '四班', value: 63 },
      { name: '五班', value: 47 },
    ],
    weeklyStats: [
      { label: '总注册趋势', value: 1280, color: '#4f46e5' },
      { label: 'AI 付费率', value: 27.8, color: '#ef4444' },
      { label: '课程完成率', value: 74.2, color: '#10b981' },
      { label: '活跃留存', value: 61.4, color: '#f59e0b' },
    ],
  },

  // 课程知识图谱
  visualization: {
    graphNodes: [
      { name: '数组', value: 10, category: 0 },
      { name: '链表', value: 20, category: 1 },
      { name: '栈/队列', value: 28, category: 1 },
      { name: '二叉树', value: 45, category: 2 },
      { name: '图论', value: 70, category: 2 },
      { name: '排序', value: 18, category: 0 },
    ],
    graphLinks: [
      { source: '数组', target: '链表', value: '前置依赖' },
      { source: '数组', target: '栈/队列', value: '前置依赖' },
      { source: '链表', target: '二叉树', value: '延伸关联' },
      { source: '栈/队列', target: '二叉树', value: '延伸关联' },
      { source: '二叉树', target: '图论', value: '前置依赖' },
      { source: '数组', target: '排序', value: '并列关联' },
    ],
  },

  // 学习热力图
  heatmap: {
    student: [
      { date: '2026-06-01', count: 0 }, { date: '2026-06-02', count: 1 }, { date: '2026-06-03', count: 2 },
      { date: '2026-06-04', count: 3 }, { date: '2026-06-05', count: 1 }, { date: '2026-06-06', count: 4 },
      { date: '2026-06-07', count: 2 }, { date: '2026-06-08', count: 3 }, { date: '2026-06-09', count: 1 },
      { date: '2026-06-10', count: 4 }, { date: '2026-06-11', count: 2 }, { date: '2026-06-12', count: 3 },
      { date: '2026-06-13', count: 1 }, { date: '2026-06-14', count: 4 }, { date: '2026-06-15', count: 2 },
      { date: '2026-06-16', count: 3 }, { date: '2026-06-17', count: 2 }, { date: '2026-06-18', count: 1 },
      { date: '2026-06-19', count: 0 }, { date: '2026-06-20', count: 4 }, { date: '2026-06-21', count: 3 },
      { date: '2026-06-22', count: 2 }, { date: '2026-06-23', count: 4 }, { date: '2026-06-24', count: 1 },
      { date: '2026-06-25', count: 3 }, { date: '2026-06-26', count: 4 }, { date: '2026-06-27', count: 2 },
      { date: '2026-06-28', count: 1 }, { date: '2026-06-29', count: 4 }, { date: '2026-06-30', count: 3 },
      { date: '2026-07-01', count: 2 },
    ],
    home: [
      { date: '2026-06-01', count: 1 }, { date: '2026-06-02', count: 2 }, { date: '2026-06-03', count: 1 },
      { date: '2026-06-04', count: 3 }, { date: '2026-06-05', count: 2 }, { date: '2026-06-06', count: 4 },
      { date: '2026-06-07', count: 3 }, { date: '2026-06-08', count: 4 }, { date: '2026-06-09', count: 2 },
      { date: '2026-06-10', count: 3 }, { date: '2026-06-11', count: 2 }, { date: '2026-06-12', count: 4 },
      { date: '2026-06-13', count: 1 }, { date: '2026-06-14', count: 4 }, { date: '2026-06-15', count: 3 },
      { date: '2026-06-16', count: 2 }, { date: '2026-06-17', count: 4 }, { date: '2026-06-18', count: 3 },
      { date: '2026-06-19', count: 1 }, { date: '2026-06-20', count: 4 }, { date: '2026-06-21', count: 2 },
      { date: '2026-06-22', count: 3 }, { date: '2026-06-23', count: 1 }, { date: '2026-06-24', count: 4 },
      { date: '2026-06-25', count: 2 }, { date: '2026-06-26', count: 3 }, { date: '2026-06-27', count: 4 },
      { date: '2026-06-28', count: 1 }, { date: '2026-06-29', count: 3 }, { date: '2026-06-30', count: 4 },
      { date: '2026-07-01', count: 2 },
    ],

    // 给 HeatmapView 的 fallback 用
    fallbackCycleBase: [0, 18, 35, 58, 82, 110, 132],
    fallbackAddSteps: [0, 6, 12, 18, 24],
    fallbackSubtractSteps: [0, 4, 8],
  },

  // 学习成绩
  grades: {
    subjects: [
      { subject: '程序设计基础', score: 92, max: 100 },
      { subject: '数据结构', score: 85, max: 100 },
      { subject: '算法分析', score: 78, max: 100 },
      { subject: '计算机网络', score: 88, max: 100 },
      { subject: '操作系统', score: 73, max: 100 },
      { subject: '数据库原理', score: 90, max: 100 },
    ],
    scoreDistribution: [
      { range: '90-100', count: 8 },
      { range: '80-89', count: 14 },
      { range: '70-79', count: 10 },
      { range: '60-69', count: 5 },
      { range: '<60', count: 3 },
    ],
    monthlyAvg: [76, 78, 80, 79, 82, 85, 83, 87, 88, 86, 90, 89],
    courseRanking: [
      { course: '程序设计基础', rank: 3, total: 45 },
      { course: '数据结构', rank: 8, total: 45 },
      { course: '算法分析', rank: 12, total: 45 },
      { course: '计算机网络', rank: 6, total: 45 },
      { course: '操作系统', rank: 15, total: 45 },
      { course: '数据库原理', rank: 4, total: 45 },
    ],
  },

  // 个人中心动态
  profile: {
    activities: [
      { content: '完成《二叉树遍历》闯关，获得 120 金币', time: '今天 14:20' },
      { content: '在论坛发布学习心得，获得 30 经验', time: '今天 12:10' },
      { content: '参加 AI 练习对话，累计 18 分钟', time: '今天 09:45' },
      { content: '完成《算法基础》作业，得分 96 分', time: '昨天 20:18' },
    ],
  },
}