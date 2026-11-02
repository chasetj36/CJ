/* ==========================================================================
   绩枢 · 原型演示数据
   --------------------------------------------------------------------------
   本文件是纯前端演示数据，用于在浏览器里看到完整界面。
   接入后端时，把各页面里引用 MOCK 的地方换成 fetch 接口即可，页面结构不用动。

   数据来源与已知差异（重要，接入后端前需与数据库对齐）：
   1. 教师看板的「录入进度 / 未录 / 不及格」按原型 S25 的显示值原样保留：
      JAVA-WEB 75%、未录 1；而 S15 课程工作台里同一门课是 4 人 2 条未录入（50%）。
      两处原型本身不一致，这里同时保留，等数据接口定稿后以真实值为准。
   2. 学生端原型 S23 展示的课程是 OS-PRIN 操作系统原理（任课教师李娜），
      而当前数据库种子数据中李娜任教的是 NET-SEC。接入后端时需统一其一。
   ========================================================================== */

window.MOCK = {

  teacher: { name: '张伟', login: 'zhangwei', role: 'teacher' },
  student: { name: '陈晓阳', no: '2026010101', cls: '软工2501班', login: '2026010101', role: 'student' },

  greeting: {
    title: '你好，张老师',
    sub: '今天有 2 门课还有学生成绩未录入。'
  },

  stats: [
    { icon: '3', tone: 'blue', label: '本人课程', sub: '全部由您创建，其他教师看不到' },
    { icon: '2', tone: 'amber', label: '待录入课程', sub: '还有学生未录入成绩' },
    { icon: '2', tone: 'green', label: '已确认成绩单', sub: '另有 2 个草稿成绩单' }
  ],

  /* 课程一览：表格行，数值取自原型 S25 的显示值 */
  courseOverview: [
    {
      code: 'JAVA-WEB', name: 'JavaWeb应用开发', glyph: 'grid',
      meta: 'JavaWeb应用开发 · 软工2501班',
      progress: 75, total: 4, missing: 1, failed: 2,
      sheets: [{ cls: '软工2501班', status: 'draft', done: 3, total: 4 }]
    },
    {
      code: 'DB-PRIN', name: '数据库原理', glyph: 'db',
      meta: '数据库原理 · 软工2501班 · 软工2502班',
      progress: 60, total: 5, missing: 2, failed: 1,
      sheets: [
        { cls: '软工2501班', status: 'draft', done: 0, total: 2 },
        { cls: '软工2502班', status: 'confirmed', done: 3, total: 3 }
      ]
    },
    {
      code: 'DATA-STR', name: '数据结构', glyph: 'bars',
      meta: '数据结构 · 软工2501班',
      progress: 100, total: 2, missing: 0, failed: 0,
      sheets: [{ cls: '软工2501班', status: 'confirmed', done: 2, total: 2 }]
    }
  ],

  pending: [
    { code: 'JavaWeb应用开发', hint: '还差 1 人未录入' },
    { code: '数据库原理', hint: '还差 2 人未录入' }
  ],

  /* 班级与学生目录 */
  classes: [
    { id: 1, name: '软工2501班', count: 7 },
    { id: 2, name: '软工2502班', count: 6 },
    { id: 3, name: '软工2503班', count: 2 },
    { id: 4, name: '软工2404班', count: 0 }
  ],

  students: {
    1: [
      { no: '2026010101', name: '陈晓阳', cls: '软工2501班' },
      { no: '2026010102', name: '林思远', cls: '软工2501班' },
      { no: '2026010103', name: '王雨桐', cls: '软工2501班' },
      { no: '2026010104', name: '赵子墨', cls: '软工2501班' },
      { no: '2026010105', name: '孙嘉怡', cls: '软工2501班' },
      { no: '2026010106', name: '周浩然', cls: '软工2501班' },
      { no: '2026010107', name: '吴欣悦', cls: '软工2501班' }
    ],
    2: [
      { no: '2026010201', name: '郑嘉豪', cls: '软工2502班' },
      { no: '2026010202', name: '黄思琪', cls: '软工2502班' },
      { no: '2026010203', name: '徐子涵', cls: '软工2502班' },
      { no: '2026010204', name: '何俊杰', cls: '软工2502班' },
      { no: '2026010205', name: '马晓彤', cls: '软工2502班' },
      { no: '2026010206', name: '罗天宇', cls: '软工2502班' }
    ],
    3: [
      { no: '2026010301', name: '谢明轩', cls: '软工2503班' },
      { no: '2026010302', name: '高雨晴', cls: '软工2503班' }
    ],
    4: []
  },

  /* 我的课程（教师端） */
  myCourses: [
    {
      code: 'JAVA-WEB', name: 'JavaWeb应用开发', glyph: 'grid', members: 4,
      sheets: [{ cls: '软工2501班', status: 'draft' }]
    },
    {
      code: 'DB-PRIN', name: '数据库原理', glyph: 'db', members: 5,
      sheets: [
        { cls: '软工2501班', status: 'draft' },
        { cls: '软工2502班', status: 'confirmed' }
      ]
    },
    {
      code: 'DATA-STR', name: '数据结构', glyph: 'bars', members: 2,
      sheets: [{ cls: '软工2501班', status: 'confirmed' }]
    }
  ],

  /* 课程工作台：对齐原型 S15 */
  workspace: {
    code: 'JAVA-WEB',
    name: 'JavaWeb应用开发',
    memberClass: '软工2501班',
    members: [
      { no: '2026010101', name: '陈晓阳' },
      { no: '2026010102', name: '林思远' },
      { no: '2026010103', name: '王雨桐' },
      { no: '2026010104', name: '赵子墨' }
    ],
    sheet: {
      cls: '软工2501班',
      status: 'draft',
      maxScore: 100,
      decimals: 1,
      rows: [
        { no: '2026010101', name: '陈晓阳', score: null, editing: false },
        { no: '2026010102', name: '林思远', score: 0, editing: false },
        { no: '2026010103', name: '王雨桐', score: 59.9, editing: false },
        { no: '2026010104', name: '赵子墨', score: 60, editing: true }
      ]
    }
  },

  /* 学生端：对齐原型 S23 */
  studentResult: {
    code: 'OS-PRIN',
    name: '操作系统原理',
    teacher: '李娜',
    publishedAt: '2026-10-12',
    score: '90.0'
  },

  studentCourses: [
    {
      code: 'JAVA-WEB', name: 'JavaWeb应用开发', teacher: '张伟',
      joinedAt: '2026-09-01', published: false,
      statusText: '未公布', hint: '最终确认后在此公布'
    },
    {
      code: 'OS-PRIN', name: '操作系统原理', teacher: '李娜',
      joinedAt: '2026-09-01', published: true,
      statusText: '已公布', hint: '成绩见上方成绩单'
    }
  ]
};
