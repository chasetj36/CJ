# B2 云端学府登录页验收

通过 pen.dev 读取 A2-login.pen 的 ElaNV，采用 A2-art/2.png。正式文件为 src/main/webapp 下 index.html、assets/academy.webp、assets/css/login.css、assets/js/login.js。保留原认证接口、原图和 B1 公共样式。

| 自检角度 | 实测与判断 |
|---|---|
| UI/UX | [左定稿、右正式](B2-preview/compare.png)。首版卡片高 587px，调整底部留白后，[1920×1080](B2-preview/live.png) 卡片位于 (1264,248)，464×584，Logo 和主标题起点与定稿取整一致。玻璃底略偏蓝，手机保留品牌并省略重复标题 |
| 前端 | 原图 1672×941，2,150,386 字节。Chrome WebP 质量 90/96 分别为 268,684/426,414 字节，采用 96，减少约 80%。背景 cover，按比例调整焦点。动效支持减少动态效果。大屏仍受原始像素限制 |
| 答辩演示 | [1366×768](B2-preview/login1366.png) 首屏可操作，入口和品牌清晰。差异在校园构图与三端统一入口。演示前建议确认浏览器未保留旧登录会话 |

[Chrome 数据](B2-preview/checks.json) 为 DPR 1，CSS 视口与截图同尺寸。2560×1440、1920×1080、1440×900、1366×768、1280×720、1024×768、768×1024、[390×844](B2-preview/login390.png)、[320×568](B2-preview/login320.png) 共 9 组无水平溢出，按钮在首屏。另测 320×315 可滚动到按钮，未使用真实手机软键盘。

19772 隔离 MySQL 测试通过学生、教师、教务登录退出、首次改密后进入学生首页、空字段拦截、错误口令、连续触发单次提交和模拟断网恢复。控制台仅记录预期 401 与模拟断网。验证口令切换、Enter、帮助弹窗 Escape 回焦和演示区折叠。

[帮助](B2-preview/help.png) · [演示账号](B2-preview/demo.png) · [登录失败](B2-preview/failure.png) · [首次改密](B2-preview/first.png)

Maven 85 项通过，失败、错误、跳过均为 0。最终 WAR SHA-256 为 DC0614E6EB61B61FB72E760EF599B5A01DD3948235A2E36A0A0B47F1441838FC。部署前核对 WAR 中网页资源。原部署备份在 C:/Users/21839/.gradekeeper/backups/B2-20261228-210259。沿用原 Context，仅更新四个文件及项目 WAR。8080 实际页面与 [六项资源核验](B2-preview/deployment.json) 通过，未对原库执行写入测试。可进入 B3。
