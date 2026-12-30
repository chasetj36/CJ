# B1 公共组件使用指南

基线见 [验收记录](B1-06-acceptance.md) 和 [文件清单](B1-06-preview/baseline.json)。

- 先加载 assets/css/app.css，业务 CSS 限定页面范围。颜色使用 --brand、--navy、--bg、--card、--text、--muted、--border、--line。阴影按 --shadow、--shadow-hover、--shadow-overlay、--shadow-dialog 分级。
- 导航复用 assets/js/app.js 的身份初始化、侧栏和 APP.breadcrumbs。展开 232px，折叠 84px。沿用 APP.renderNotices 和 APP.approvalCount，禁止用菜单可见性代替服务端权限。
- btn 搭配 btn-primary 主操作、btn-ghost 辅助、btn-soft 快捷、btn-text 轻操作、btn-danger 危险确认。纯图标沿用 SVG 与 aria-label。普通操作 --control-action，表格用 btn-sm。
- input 使用表单 field，普通 48px、筛选 42px。工作台沿用 grade-table 的 37/32px 录分框。禁用、只读由业务状态决定，错误同时提供文字和 aria-invalid。
- chip 搭配 chip-done、chip-blue、chip-draft、chip-danger、chip-plain。已暂存与已确认分别显示，零分有效。
- app.js 内用 showModal，跨模块资料批准调用 GKFeedback.confirmCorrection(字段名, 记录, 批准回调)。复杂表格保留原生 dialog 和可滚动区域。关闭不触发批准，提交期间禁用重复操作。
- GKFeedback.toast(文本, 类型) 支持 success、info、warning、error。重要错误留在表单内。按钮设置 aria-busy 后在完成时复位。列表区分加载、空集合、无匹配、无权限、读取失败。只重试读取，写入不明先核实。
- 后续改动前核对清单，修改后复测三端入口、低屏和窄屏。复用已验收的事件、ID 和 data 属性。
