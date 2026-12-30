# A1 三端视觉基线

教师、学生、教务共用独立账号设置菜单和底部账号快捷入口，当前页只高亮菜单。账号卡使用蓝色渐变头像。主内容标题在宽度不超过 720 px 时为 22 px，其余为 28 px。

隔离 MySQL、Tomcat 和 Chrome 验收。教师 7 个入口（含指定课程）、学生 4 个、教务 6 个，各测 1440、1280、1080、900、768、480、390、320 px，视口高度 940 px。136 组标题字号符合规则，均无整页横向溢出，实测标题与按钮无重叠，当前导航唯一，账号菜单和底部入口均存在。390 px 下 17 个入口均可展开菜单并用 Escape 关闭。三端账号卡头像渐变一致。Maven 测试 85 项全部通过。

[测量明细](metrics.json) · [修改前记录](../a1-roles/README.md) · [本轮六个文件的 SHA256](SHA256SUMS)

| 角色 | 首页 | 账号设置 |
| --- | --- | --- |
| 教师 | [桌面](teacher-dashboard-1440.png) · [手机](teacher-dashboard-390.png) | [桌面](teacher-account-1440.png) · [手机](teacher-account-390.png) |
| 学生 | [桌面](student-my-grades-1440.png) · [手机](student-my-grades-390.png) | [桌面](student-account-1440.png) · [手机](student-account-390.png) |
| 教务 | [桌面](registrar-registrar-1440.png) · [手机](registrar-registrar-390.png) | [桌面](registrar-account-1440.png) · [手机](registrar-account-390.png) |

记录用于后续视觉回归对比。未覆盖所有浏览器、极端长度的课程名、打印页与全部弹窗。登录页动效留待下一轮。
