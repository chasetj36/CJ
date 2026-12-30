# B1-02 云端学府公共视觉变量与验收

基于 [B1-01](B1-01-baseline.md) 的当前工作区，不用 HEAD 回填。唯一正式改动为 [app.css](../../src/main/webapp/assets/css/app.css) 的 :root、既有间距与折叠断点、受限标题选择器、普通输入边框与焦点色。保留原有加载顺序、全部旧变量名与字体栈。未加框架、全局元素覆盖、脚本或业务改动。交付另含本文、[测量记录](B1-02-preview/metrics.json) 和下方十张 PNG。target/b102 为本轮临时副本、旧 CSS 和测试工具，不用于部署。

## 变量索引

参照 [A5](../prototypes/A3-A5-preview/heGhd.png) 与 [A2](../prototypes/A2-preview/ElaNV.png)。根变量 21 → 70，新增 49 个。下表省略 CSS 前缀 --。间距、标题、普通输入边框使用等值替换；控制高度仅定义。

用途及变量|原值|本轮值及依据
---|---|---
brand / brand-600 / brand-soft|104FE8 / 0A41C9 / EAF1FF|不变，依次为主色、已有悬停、浅底
navy / text|14265C / 172749|152858，text 引用 navy
bg / card|F2F6FC / FFFFFF|F1F5FC / FFFFFF
text-2 / muted|536580 / 61728D|共用 586F8F
line / line-2|E4EAF4 / F1F5FB|E5ECF6 / F1F5FB
green-fg / green-bg|1B7A3D / E4F4E7|007C66 / ECF6F4
amber-fg / amber-bg|8A5C0B / FBF0D8|A56300 / FFF8EC
red / red-bg|D93A3A / 无|C63543 / FDF0F1
border / focus-border|普通输入 D9E1EE / brand|保持等值，边框与分割线分开
placeholder / disabled-fg / disabled-bg|原来各控件单独定义|前两项引用 muted，底色 F4F7FC，预留

A5 明确列出六种语义色、浅蓝和分隔线。输入示例浅底 F4F7FC、禁用示例 E5ECF6 配辅助色；禁用浅底按表单与按钮语境分别预留 disabled-bg 和 line。A5 没有独立交互态色板，焦点、悬停沿用 A1。状态浅底参照稿中低透明度填充，改用不透明浅色控制对比度。按 sRGB 估算成功、待处理、危险前景对各自底色约 4.68、4.54、4.74 比 1，辅助文字对页面底色 4.70 比 1。仅适用于这些组合，不能推及半透明禁用态。

### 文字与尺寸（px）

- font 保留 Microsoft YaHei、PingFang SC 等系统回退。type-page 28 / type-page-small 22 已接入 .shell .main h1，沿用 ≤720。A5 展示标题 30 不应用到业务页。预留 type-subtitle 15、type-card / type-dialog 20、type-body / type-label 16、type-table 15、type-hint / type-badge 14、type-stat 28。weight-normal / medium / bold 为 400 / 600 / 700，稿中常规与粗体为主。登录标题及特殊数字保持原规则。
- radius 16 → 14（已引用处生效），radius-sm 10 保留。预留 radius-banner 18、control 9（输入与按钮）、badge 7、menu 10、dialog 22、login 28、avatar 50%（均带 radius- 前缀）。A2 登录控件自身圆角 10。
- shadow 普通 0/1/2 蓝灰 5%；预留 shadow-hover 0/5/18、shadow-overlay 0/8/24、shadow-dialog 0/18/48、shadow-login 0/18/56。依次为横移、纵移、模糊。未修改特定弹窗、登录卡或增加玻璃效果。
- space-4/8/12/16/18/20/22/24/28/32/36 对应同名像素。page-gap 默认 36，≤1349、1050、820、620 依次为 28、22、18、12。sidebar-w 232，sidebar-compact 84，抽屉态占位 0。断点未增加。
- 预留 control-login 54、control-field 48、control-action 42、control-filter 44、control-compact 32、control-score 30。未改变现有按钮和输入框的高度。B1-01 的 30 是公共基础值，workspace.css 覆盖后实测桌面 37、窄屏 32，两版一致。后续单独评估触控与表格密度，不批量压缩。

## 本轮验证

Chrome 无头模式，使用 Playwright 仅在浏览器内拦截请求，从当前 webapp 文件提供页面，api 返回合成数据，未连正式服务。相同 HTML 和脚本分别加载修改前备份与本轮 CSS，每组高度 940，宽度 1440、1280、1080、900、768、480、390、320。登录、学生首页、教师看板、我的课程、工作台、教务工作台、更正审批空列表、三端账号、学生首次改密、学生报告，共 12 场景 × 8 宽度 × 前后两版。测量字段见 JSON，closed 为 Escape 后 aria-expanded 值。

页面|修改前 1440|修改后 1440
---|---|---
学生首页|[前](B1-02-preview/student-before.png)|[后](B1-02-preview/student-after.png)
教师看板|[前](B1-02-preview/dashboard-before.png)|[后](B1-02-preview/dashboard-after.png)
我的课程|[前](B1-02-preview/courses-before.png)|[后](B1-02-preview/courses-after.png)
课程工作台|[前](B1-02-preview/workspace-before.png)|[后](B1-02-preview/workspace-after.png)
教务工作台|[前](B1-02-preview/registrar-before.png)|[后](B1-02-preview/registrar-after.png)

- 工作台模拟 3 人，包含 0 和未录入。首次模拟缺少 displayName、decimalPlaces、教务 members/entered，补齐测试数据后重跑，未改业务逻辑。
- 静态核对 CSS 无回退值的 var 引用，--done 和 --first 由 registrar-home.js 动态写入，其余有 CSS 定义。报告页使用独立 grade-report.css，未引入 app.css。检查范围包括根背景、正文计算色、卡片与分隔线令牌、可见文字按钮宽度和视口内可用按钮中心命中，不代表每行文字或所有状态逐像素检查。
- 独立副本 target/b102 中在 CSS 落笔前运行 mvn -o -Dtest=CourseSettingsTest,SheetServiceTest,CommunicationServiceTest test，22 通过，失败/错误/跳过均 0。仅 Java 非数据库基线，不验证 CSS。A1 的 85 项为历史记录，未重复计入。

### 结果与边界

192 条记录中整页横溢、按钮文本超宽、按钮中心遮挡、可见 undefined/NaN 和控制台错误均为 0。96 对布局指标（间距、标题、侧栏、分数框高度）无差异。9 个含导航的页面在 320 下打开抽屉后 Esc 关闭；我的课程 1440 折叠 84、恢复 232。业务壳背景 F1F5FC、正文 152858、卡片变量 FFFFFF、分隔线变量 E5ECF6。登录等专用样式仍有 14265C 文字，独立报告背景 F2F5FA，不强制同步。

具备进入 B1-03 的基础样式条件。本轮不含真实身份校验、数据库集成、带数据审批、打印分页、试算和分页交互、跨浏览器复验。旧页面局部硬编码、禁用透明度和长文本仍需分组件验证。未更改 HTML、JavaScript、Java、数据库或原型，未提交推送。

