# 修复验收总结报告（总览）

- 汇总日期：2026-11-28
- 数据来源：`docs/修复计划.md`、`docs/功能测试报告/`（G01–G33 共 33 份 + README + 99-复核意见）、`docs/修复验收报告/`（B01–B15 验收、冒烟-验收、99-复核意见、复核复验、screenshots/）、`git log`（本机实测）
- 本报告为只读汇总：所有数字均出自上述文档原文或本次实际执行的 `git log`/`grep`/`find` 结果，未做任何推算填充。

---

## 1. 修复概况

| 项 | 数值 | 出处 |
|---|---|---|
| 输入问题规模 | 功能测试 33 份报告登记 **178 项**问题；99-复核意见判定 **167 成立 + 11 调整/存疑** | docs/功能测试报告/README.md、99-复核意见.md（引自修复计划 §0） |
| 计划条目 | **159 个计划条目**（计划自述 14 个主条目吸收 19 个同根因编号）+ **15 项暂缓** = **144 项待修** | docs/修复计划.md §0 |
| 批次数 | **15 个批次**（B01–B15；P0×5 = B01–B05，P1×9 = B06–B14，P2×1 = B15）+ 暂缓清单 15 项不进批次 | docs/修复计划.md §1 |
| 修复数（代码实施） | **144/144 全部实施并提交**（其中 3 项已随批次提交但未纳入批次验收报告，见下） | git log 275fa114c..HEAD 各提交「覆盖问题」清单 |
| 首轮验收 | 144 项中 **131 通过 / 10 未通过 / 3 未纳入验收报告（无上机验证记录）** | B01–B15-验收.md 逐份核对 |
| 复核复验（2026-11-28） | 复核员 retestIds 7 项上机复验 **7/7 全部通过**，其中 **G04-03、G08-08（含 G08-09）、G18-01 由未通过转通过**；G06-06、G17-02、G07-04 维持通过 | docs/修复验收报告/复核复验.md |
| 复核复验后最终状态 | **通过 134 / 未通过 7 / 未上机验证 3**（134+7+3=144） | 本表逐项核算 |
| 仍未通过的 7 项 | `G05-02`、`G06-04`（键盘遮挡分支）、`G21-04`（输错码分支）、`G11-05`、`G07-08`（chip 文字点击）、`G09-02`、`G11-04`（正文点按弹堆栈）——其中 G05-02/G06-04 验收后代码又被改动（99-复核意见 §3.1/N8）→ **已于返工轮全部收口转通过，见 §7** | B04/B07/B13/B15-验收.md + 99-复核意见.md §3.1；复测-第1轮-*.md、复验-第2/3轮-*.md |
| 返工轮（2026-11-28 /goal 收口） | 原 7 项未通过 **7/7 转通过**（G05-02/G11-04 复测直接通过；G21-04/G07-08 返工代码复验通过；G06-04/G09-02/G11-05 本轮修复后复验通过）；原 3 项未上机验证 **3/3 补验收通过**（G05-05/G20-04/G20-07）；暂缓 15 项中 6 项复核存疑已处理（5 项回归未复现/重构数据后通过，G27-03 维持留观察）；冒烟 P1 漫画首入翻页观察通过；代码提交 `9badb34b1` | §7；复测-第1轮-R1a/b/c.md、复验-第2轮-R2a/b.md、复验-第3轮-R3/R3b/R3c/R3d.md |
| 暂缓数 | **15 项**（全部 low/medium，理由见 §3）；其中 6 项复核存疑已于返工轮处理（见 §7），余 9 项维持暂缓 | docs/修复计划.md §4；复测-第1轮-*.md |
| 提交数 | **11 个提交**：9 个修复提交（29902a8fb…e50c5b9cf）+ 1 个 chore（252eb4bcc，.ci_tmp 忽略与 compileClassicDebugKotlin 别名任务）+ 1 个返工轮 fix（9badb34b1，G06-04/G11-05/G09-02）；`docs/` 目录整体未入库 | git log + git status |
| 严重度分布（144 项按计划逐条统计） | high **7** / medium **53** / low **84** | docs/修复计划.md §3 各条目标注 |
| 证据规模 | `screenshots/` 共 **989 个文件**（B01–B15 共 920 张 + re-review 27 张 + smoke 42 张，`find` 实测） | docs/修复验收报告/screenshots/ |

未纳入验收报告的 3 项（已修复并提交、无上机验证记录）：

| 编号 | 批次 | 说明 |
|---|---|---|
| G05-05 | B04 | 单章换源后阅读标题与正文错位；提交 `fcf5114ec` 自述「ReadBook 章节标题显示覆盖，主逻辑随阅读提交（25fbedb8e）」，但 `B04-验收.md` 无该条（grep 计数 0，本次实测） |
| G20-04 | B07 | 按键助手长按拖拽排序；提交 `ef05ffd3c` 自述「ItemTouchHelper + ic_drag_handle」，`B07-验收.md` 无该条（grep 计数 0） |
| G20-07 | B07 | 多行代码框惯性滚动；提交自述「滚动门限恢复+选择器下限 2，AppConfig 部分随阅读提交」，`B07-验收.md` 无该条（grep 计数 0） |

---

## 2. 逐批次明细

每行证据列指向批次验收文档对应小节与截图目录；验收结论为「首轮验收（B0X-验收.md）→ 复核复验（如有）」的最终态。

### B01（P0）漫画启动与阅读交互 —— 13 项，13 通过 ✅

验收文档 `B01-验收.md`（13/13 通过）；截图 `screenshots/B01/`（163 张）；提交 `25fbedb8e`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G13-01（含 G14-01、G22-06） | high | 漫画启动崩溃：`activity_manga.xml` CircularProgressIndicator→原生 ProgressBar（36dp，indeterminateTint=@color/primary） | ✅ 通过（冒烟再验通过） | B01-验收.md §G13-01；screenshots/B01/31-38、smoke/14-25 |
| G08-10 | high | EPUB 删除标签失效：`Book.kt:283` delTag `and`→`or`，ReadMenu 勾选态对齐 | ✅ 通过 | B01-验收.md §G08-10（run-as DB 取证） |
| G07-02 | medium | BACK 先收菜单层：`ReadBookActivity` onBackPressedDispatcher 增菜单可见分支 | ✅ 通过 | B01-验收.md §G07-02；49-58 |
| G07-09 | medium | 漫画 S-Pen 遥控：`ReadMangaActivity.onKeyDown` 增 PAGE_UP/PAGE_DOWN 分支 | ✅ 通过 | B01-验收.md §G07-09；40-45 |
| G08-06 | medium | 搜索信息行收起后单击唤回：`SearchMenu.kt:218-225` + `ReadView.cancelSelect` 门控 | ✅ 通过 | B01-验收.md §G08-06；86-91 |
| G08-07 | medium | 退出全文搜索高亮残留：`exitSearchMenu` 清选中/高亮 + 重绘 | ✅ 通过（像素级取证） | B01-验收.md §G08-07；99-107 |
| G07-06 | medium | 禁用书源二次确认+反馈：`ReadBookActivity` alert + `ReadBookViewModel` toast | ✅ 通过 | B01-验收.md §G07-06；76-81 |
| G07-03 | low | 菜单关闭动画吞点击：`ReadMenu` menuOut 动画 clickable 门控 | ✅ 通过（5/5） | B01-验收.md §G07-03；66-67 |
| G07-05 | low | 本地书章节名零反馈：`ReadMenu` 前置 toast（新增 local_book_no_source） | ✅ 通过 | B01-验收.md §G07-05；69-71、112-113 |
| G08-03 | low | 图片样式英文枚举直出：`ReadBookActivity` 改用 img_style_* 字符串资源 | ✅ 通过 | B01-验收.md §G08-03；82-85、124-125 |
| G12-05 | low | 目录返回后自动翻页静默停止：tocActivity 回调恢复 autoPageBeforeToc | ✅ 通过 | B01-验收.md §G12-05；129-143 |
| G29-15 | low | 「最后阅读」目标书已删静默退出：`ReadBookViewModel.initData` toast no_book | ✅ 通过 | B01-验收.md §G29-15；158 |
| G01-05 | low | 崩溃日志备份路径未配置报错：`CrashHandler.kt:154-180` 回退 cache/crash | ✅ 通过（pm clear 后 am crash 实测） | B01-验收.md §G01-05 |

### B02（P0）缓存导出与文件选择 —— 9 项，9 通过 ✅

验收文档 `B02-验收.md`（9/9 通过，passed=9/9）；截图 `screenshots/B02/`（20 张）；提交 `d637c29be`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G17-02 | high | EPUB 导出 100% 失败：从 `0c2917e77^` 恢复 assets/epub 6 个模板文件 | ✅ 通过（复核复验再验通过） | B02-验收.md §1（unzip -t 校验）；re-review/G17-02-*.png |
| G17-03（含 G17-04） | medium | 导出文件名 JS 陷阱 NaN 覆盖：`BookExtensions.kt` 求值校验回落默认模板 + 试算 helper 同口径 | ✅ 通过（13 本互不重复） | B02-验收.md §2；07/08 |
| G17-06 | medium | 自定义 Epub 重选文件夹后静默不导出：`CacheActivity.startExport` 补 -1 分支 | ✅ 通过（26 个分割 epub） | B02-验收.md §3；05/06 |
| G03-03（含 G30-01） | medium | 手动输入目录分区存储必败：`HandleFileActivity` 校验放宽 + 失败指引 | ✅ 通过（两入口同验） | B02-验收.md §6；11/12 |
| G22-03 | medium | 替换规则「导出所选」picker 分支无提示：setResult 时机统一 | ✅ 通过（浅+深） | B02-验收.md §7；13/17/18 |
| G17-01 | low | 缓存停止抛 RejectedExecutionException：onDestroy 延迟关池 | ✅ 通过（grep 计数 0） | B02-验收.md §4；02 |
| G17-05 | low | 导出失败行内消息暴露异常：getExportErrorMsg 友好化（行内友好+日志全栈） | ✅ 通过（专属分支受验收约束未能直现，代码核验+同类实测，验收报告已如实备注） | B02-验收.md §5；10 |
| G22-04 | low | 替换规则删除分组无确认：`GroupManageDialog` 确认框 | ✅ 通过 | B02-验收.md §8；14-16 |
| G15-04 | low | 书签导出文件名悬空空格：`TocViewModel` 正则去尾空格 | ✅ 通过 | B02-验收.md §9；09 |

### B03（P0）规则导入与主键 —— 5 项，5 通过 ✅

验收文档 `B03-验收.md`（5/5 通过）；截图 `screenshots/B03/`（24 张）；提交 `0bde5fa0d`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G16-01（含 G22-01、G25-04、G25-05） | high | 同毫秒主键 REPLACE 覆盖：`ReplaceRule.kt:20` id=0L 交 autoGenerate、`ReplaceAnalyzer` 回落 0L、TXT/TTS 批量导入 id 唯一化 | ✅ 通过（替换 5 条全落库、TXT 8 条全落库、显式 id 不改写、分组导入两条俱在） | B03-验收.md §G16-01；01/03/05/08/09 |
| G16-02（含 G22-02、G25-06） | medium | 导入不去重/标注失效：三个 Import ViewModel 按 name+pattern/name 业务键判重，已有默认不勾、按 id update，汇总 toast | ✅ 通过（浅+深三轮 DB 取证；汇总 toast 帧未捕捉已备注） | B03-验收.md §G16-02；04/10/11/19/20/23 |
| G25-08 | high | readConfig 排版导入假成功：`OnLineImportViewModel` 命中替换否则 add + `ReadBookConfig.save()` | ✅ 通过（落盘+重启存活+不重复） | B03-验收.md §G25-08；12/13/21 |
| G24-01 | medium | 规则网络导入失败零反馈：`ImportTxtTocRuleViewModel` onError 双通道（errorLiveData+toast） | ✅ 通过（4 组合路径实测） | B03-验收.md §G24-01；14/16/18/22 |
| G24-06 | low | 深色下 TXT 规则弹窗与正文同深：`TxtTocRuleDialog` 夜间 surface+描边（像素 Δ≈21） | ✅ 通过 | B03-验收.md §G24-06；15/17 |

### B04（P0）换源搜索与书籍详情 —— 15 项：11 通过 / 3 未通过 / 1 未验收

验收文档 `B04-验收.md`（报告自述 14 项：11 通过、3 不通过；**G05-05 未纳入**）；截图 `screenshots/B04/`（72 张）；提交 `fcf5114ec`（G05-05 主逻辑随 `25fbedb8e`）。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G05-03 | high | 单章换源删源无确认：`ChangeChapterSourceDialog.kt:387-403` 确认框后执行删除 | ✅ 通过 | B04-验收.md §G05-03；17-20 |
| G05-01 | medium | 换源弹窗空态/计数失实：三弹窗 upEmptyMsgView 改 `adapter.getItems().size` | ✅ 通过（浅+深） | B04-验收.md §G05-01；21-23、51/52 |
| G05-02 | medium | 单章换源 BACK 不先收目录面板：onCancel 收面板 | ❌ 首轮不通过（DialogFragment.onCancel 无否决能力，4/4 复现；B04-验收.md §G05-02 已给出按键层否决建议）；**99-复核意见 §3.1：验收后代码又改（`ChangeChapterSourceDialog.kt:145-166` window decorView key listener），无复验记录** | B04-验收.md；screenshots/B04/09、10、63、64 |
| G05-04 | medium | 默认封面写入 `use_default_cover` 脏数据：`ChangeCoverViewModel` 改 coverUrl="" | ✅ 通过（DB 空串，全表字面量计数 0） | B04-验收.md §G05-04；25-27、58、66 |
| G05-05 | low | 单章换源后阅读标题与正文错位：ReadBook 章节标题显示覆盖 | ⚠️ **未纳入验收报告**（无上机验证记录；代码已随 25fbedb8e/fcf5114ec 提交） | fcf5114ec 提交说明；B04-验收.md 无此条 |
| G05-06 | low | 单章换源 ⋮「关闭/刷新列表」死菜单：onMenuItemClick 补两分支 | ✅ 通过 | B04-验收.md §G05-06；07/08 |
| G05-07 | low | 换源间隔滚轮 ±1 偏差：确认前 clearFocus+取 numberPicker.value（落点在共享 `NumberPickerDialog`，99-复核意见 §3 判等价实现） | ✅ 通过（两轮全对） | B04-验收.md §G05-07；28/29 |
| G06-01 | medium | 搜索框 × 清空历史区不刷新：`SearchActivity.kt:212` 早退条件加 isNotBlank | ✅ 通过（浅+深+旋转回归） | B04-验收.md §G06-01；11-15、55 |
| G06-03 | low | 置顶后首次点标题无法收起分类：`ExploreAdapter` exIndex 复位 | ✅ 通过 | B04-验收.md §G06-03；30-33 |
| G06-04 | low | 范围对话框键盘遮挡+BACK 连带关闭：BACK 分支 ✅ 已修；遮挡分支 ❌ ADJUST_RESIZE 未作用到浮窗 | ❌ 整项判不通过（BACK 分支单独通过）；**99-复核意见 §3.1：验收后代码又改（`SearchScopeDialog.kt:95-121` IME padding），无复验记录** | B04-验收.md §G06-04；34/35/56/57 |
| G06-06 | medium | 发现页 HTTP 500 静默吞成「没有更多」：`ExploreShowViewModel` 校验 code !in 200..299 | ✅ 通过（复核复验再验 PASS，含错误堆栈弹窗） | B04-验收.md §G06-06；36-39、53/54；re-review/G06-06-*.png |
| G04-03 | medium | 同名聚合行非文件源变体得空书：`SearchModel.mergeVariant` webFile 变体提升 | ❌ 首轮不通过（聚合行不出现；根因系 B07 发现的 mergeItems 丢返回值回归）→ **复核复验 PASS**（角标 originCount=3、详情来源=文件源、阅读弹 WebFile 导入） | B04-验收.md §G04-03（02/03/61/62）；复核复验.md §6；re-review/G04-03-*.png |
| G04-04 | low | 「上传 WebDav」对本地书静默：菜单可见性收紧 + 未配置 toast | ✅ 通过（WebDav 已配置子分支因无真实环境 cantVerify，报告已备注） | B04-验收.md §G04-04；40、67 |
| G04-02 | low | WebFile 下载失败条目消失：onError 不再 remove，标红可重试 | ✅ 通过（重试成功转本地） | B04-验收.md §G04-02；48-50 |
| G25-09 | medium | 详情页删除书籍无确认（需复测）：复测确认默认有确认框；菜单标题明示开关状态 | ✅ 通过（浅+深） | B04-验收.md §G25-09；41-47、59 |

### B05（P0）主题外观、共享资源与文档同步 —— 12 项，12 通过 ✅

验收文档 `B05-验收.md`（12/12 通过）；截图 `screenshots/B05/`（118 张）；提交 `29902a8fb`（其中 4 项文档修订未入代码提交——`docs/` 未入库）。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G32-01 | high | 主题剪贴板导入静默失效：`ThemeListDialog.kt:74-80` `?: run` 补空剪贴板 toast | ✅ 通过（三态全覆盖；null 分支需 -no-snapshot 冷启动才可触发，报告已记录） | B05-验收.md §G32-01；01/02/20/21/22 |
| G32-02 | medium | 「典雅蓝」被历史值过滤表误杀：`ThemeConfig` 白名单放行 | ✅ 通过（prefs 四色原值+使用中 pill） | B05-验收.md §G32-02；03/23/24 |
| G32-04 | low | 白天深色壁纸无提示：WCAG 相对亮度阈值 0.2 判暗 toast | ✅ 通过 | B05-验收.md §G32-04；07/08 |
| G32-05 | low | 命名/封面弹窗键盘顶起按钮：SOFT_INPUT_ADJUST_RESIZE | ✅ 通过 | B05-验收.md §G32-05；04-06 |
| G01-02 | low | 深色冷启动 splash 闪白：新建 `res/values-night/styles.xml` 覆盖 windowBackground | ✅ 通过（连拍取证；99-复核意见提示该文件需与 values 侧主题同步维护） | B05-验收.md §G01-02；27-29 |
| G11-03（含 G20-03、G22-05） | low | Markdown 围栏/列表未渲染：`ViewExtensions.setMarkdown` 支持代码块与列表 | ✅ 通过（浅+深） | B05-验收.md §G11-03；15/16/17/25 |
| G33-02 | low | 隐私政策 Firebase 表述：assets/privacyPolicy.md 删除 | ✅ 通过 | B05-验收.md §G33-02；10 |
| G33-04 | low | 关于页死入口残留：`AboutFragment` 删三分支 | ✅ 通过 | B05-验收.md §G33-04；09 |
| G33-03 | low | 文档/菜单文案三处不一致：修订 docs/功能点梳理/18（「暂无崩溃日志」等） | ✅ 通过（实拍与文档一致） | B05-验收.md §G33-03；11-13 |
| G11-06 | low | 朗读语速范围文档漂移：修订 06-朗读听书 #16/#17（0~45/0.5~5.0） | ✅ 通过 | B05-验收.md §G11-06；14 |
| G06-05 | low | 文档书架搜索入口口径：修订 03-搜索与发现（toolbar 放大镜） | ✅ 通过 | B05-验收.md §G06-05；18/26 |
| G06-02 | low | 文档 ERROR 分类口径：修订 03-搜索与发现 #28 双路径 | ✅ 通过（DB 注入非法 JSON 实测吻合） | B05-验收.md §G06-02；19 |

### B06（P1）正文处理与图片渲染 —— 5 项：4 通过 / 1 首轮未通过（复核复验转通过）

验收文档 `B06-验收.md`（4 PASS + 1 FAIL）；截图 `screenshots/B06/`（22 张）；提交 `25fbedb8e`（后经 `ReadBook.kt`/`TextFile.kt` 再次修复）。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G08-08（含 G08-09） | medium | 字符集切换立即重编码：setCharset 清缓存+重载。**首轮 FAIL**（`TextFile` 进程级旧实例固化 charset，立即重载仍旧编码；重启后行为正确）→ 修复重写（`ReadBook.kt:902-919` 不清 tocUrl、位置越界才归零；`TextFile.kt:37-42` 编码变化重建实例）→ **复核复验 PASS**（切 UTF-8 立即重载、回切立即恢复、位置合法） | ❌→✅ | B06-验收.md §1（FAIL 证据 01-05）；复核复验.md §1；re-review/G08-08-*.png、G08-09-*.png |
| G07-04（含 G10-01、G08-05） | medium | 正文内嵌本地图片渲染失败占位：`ImageProvider.normalizeLocalPath` + TEXT 分支「[图片]」 | ✅ 通过（复核复验再验 PASS：真实图像渲染+点击预览；附带发现 reSegment 改写 img 引号致失配，记录备查未计入） | B06-验收.md §2；re-review/G07-04-*.png |
| G08-04 | medium | 重新分段吞英文空格：`ContentHelp` RE_FULLWIDTH_SPACE（仅 U+3000） | ✅ 通过 | B06-验收.md §3；08-11 |
| G09-03 | low | 页眉无内容分隔线不可见：`PageView.kt:126` 开关独立生效 | ✅ 通过（含自定义红色） | B06-验收.md §4；15-18 |
| G21-03 | low | 验证码输错正文 HTML 原始页：`ContentProcessor.sanitizeErrorMsg` 剥标签+截断 | ✅ 通过（浅+深） | B06-验收.md §5；19-22 |

### B07（P1）书源管理与调试 —— 17 项：13 通过 / 2 未通过（其中 1 项转通过）/ 2 未验收

验收文档 `B07-验收.md`（报告自述 15 项：13 通过、2 不通过；**G20-04、G20-07 未纳入**）；截图 `screenshots/B07/`（41 张）；提交 `ef05ffd3c`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G19-01 | medium | 首次校验后自动筛选失效不生效：移除依赖 groupMenuLifecycleOwner 的 First 变体 | ✅ 通过 | B07-验收.md §G19-01；19-01 系列 |
| G19-03 | medium | 第二轮批量校验无进度 Snackbar：snackBar 引用 addCallback 管理 | ✅ 通过（连续 3 轮+取消+重进） | B07-验收.md §G19-03；19-03 系列 |
| G18-02 | low | 发现筛选与绿/红点不一致：`BookSourceDao` 补 exploreUrl 非空条件 | ✅ 通过（DB 比对） | B07-验收.md §G18-02；18-02 系列 |
| G18-01 | low | 重复书源无「#」前缀：upSourceName 加 #。**首轮 FAIL**（onCurrentListChanged 仅发 upSourceHost payload，旧行不刷新，混合状态）→ 修复补发 upName → **复核复验 PASS**（开关切换无混合状态/无残留；# 覆盖面按「域名组」口径，N1 更严读法未采纳，已如实记录） | ❌→✅ | B07-验收.md §G18-01（FAIL 证据）；复核复验.md §3；re-review/G18-01-*.png |
| G18-03（含 G19-06） | low | 置顶/置底视口不跟随：pendingScrollOrigin + scrollToPosition | ✅ 通过 | B07-验收.md §G18-03；18-03 系列 |
| G19-02 | low | 校验/分组弹窗 IME 顶起按钮：SOFT_INPUT_ADJUST_PAN | ✅ 通过 | B07-验收.md §G19-02；19-02 系列 |
| G19-04 | low | 添加分组无未分组源静默：addGroup 计数 toast | ✅ 通过（正/负例） | B07-验收.md §G19-04 |
| G19-05 | low | 删除分组/编辑留空无确认：确认框 | ✅ 通过 | B07-验收.md §G19-05 |
| G19-07 | low | 两弹窗按钮文案不一致：统一「确定」 | ✅ 通过（浅+深） | B07-验收.md §G19-07 |
| G20-01 | low | 长按发现 chip 无反应：setOnLongClickListener 放行 | ✅ 通过 | B07-验收.md §G20-01；20-01 系列 |
| G20-02 | low | 调试日志缺字：Debug.kt 改「开始访问目录页」 | ✅ 通过 | B07-验收.md §G20-02 |
| G20-04 | low | 按键助手拖拽排序无效：ItemTouchHelper + ic_drag_handle | ⚠️ **未纳入验收报告**（无上机验证记录；代码已提交） | ef05ffd3c 提交说明；B07-验收.md 无此条 |
| G20-05 | low | 自动缩进文末不生效：`CodeView.kt:92` `dStart <= dest.length` | ✅ 通过 | B07-验收.md §G20-05 |
| G20-07 | low | 多行代码框惯性滚动永不启用：`isContentOverflow` 门限（`ScrollMultiAutoCompleteTextView`；AppConfig 默认 8 为计划外变更，99-复核意见 N4 记录） | ⚠️ **未纳入验收报告**（无上机验证记录；代码已提交） | ef05ffd3c 提交说明；B07-验收.md 无此条 |
| G21-01 | low | 空表单登录弹 Rhino 原始异常：跳过 JS 执行+异常包装 | ✅ 通过（空/正常/错密码三态） | B07-验收.md §G21-01 |
| G21-02（含 G25-02） | medium | 单对象 JSON 导入原始 gson 异常：wrapSingleObject+友好文案 | ✅ 通过（URL/粘贴/非 JSON/数组回归） | B07-验收.md §G21-02 |
| G21-04 | medium | 预加载章节验证码连环弹窗：SourceVerificationHelp 会话级缓存 | ❌ 不通过（**主场景已修**：正确码仅首次弹窗、4 章预加载无弹窗；**输错分支不符**——错误码被当成功缓存 TTL 5 分钟，输错后逐章静默失败无法重输，根因 `SourceVerificationHelp.kt:82-85`）；未复验 | B07-验收.md §G21-04；21-04-a~d |

### B08（P1）协议导入与本地导入 —— 9 项，9 通过 ✅

验收文档 `B08-验收.md`（9/9 通过）；截图 `screenshots/B08/`（32 张）；提交 `0bde5fa0d`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G25-01 | medium | 扫码识别 legado:// 纯文本不路由：`QrCodeActivity.kt:55-69` 前缀判断拉起导入 | ✅ 通过（浅+深；普通文本对照不路由） | B08-验收.md §G25-01；25-01 系列 |
| G25-07 | low | addToBookshelf「确认」语义不符：按钮改「查看详情」（view_details 资源） | ✅ 通过 | B08-验收.md §G25-07；25-07 系列 |
| G25-10 | low | bookSourceUrl 尾斜杠匹配失败：baseUrl 归一化变体匹配 | ✅ 通过（含回归） | B08-验收.md §G25-10；25-10c/d |
| G26-01 | medium | 中断保存位置后重复弹说明框：两记忆键任一非空即已设置 | ✅ 通过（中断态/完整授权/文件关联三场景） | B08-验收.md §G26-01；26-01a/b |
| G26-03 | low | 「已选」计数操作后不复位：clearSelection+刷新 | ✅ 通过 | B08-验收.md §G26-03；26-03 系列 |
| G26-04 | low | storageHelp `**` 原样显示：assets/storageHelp.md 纯文本化（零代码改动） | ✅ 通过 | B08-验收.md §G26-04；26-04a/b |
| G26-05 | low | 本地导入菜单文案不一致：menu_scan_folder 改 @string/scan_folder_menu（「禁用源/删除源」子项涉他批文件未在本批实施，报告已备注） | ✅ 通过 | B08-验收.md §G26-05；26-05a/b |
| G27-01 | medium | 记忆路径 file:// 保存必败：`WebViewActivity` 视为无效记忆重选目录 | ✅ 通过（含 SAF 回归） | B08-验收.md §G27-01；27-01 系列 |
| G27-02 | low | 下载 Snackbar 3 秒消失：LENGTH_INDEFINITE + 8s postDelayed | ✅ 通过（6s 后仍在、DownloadService 启动留痕） | B08-验收.md §G27-02；27-02a/b |

### B09（P1）目录书签与正文搜索 —— 7 项，7 通过 ✅

验收文档 `B09-验收.md`（7/7 通过）；截图 `screenshots/B09/`（53 张）；提交 `25fbedb8e` + 配套补交 `e50c5b9cf`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G15-01 | medium | 目录页搜索放大镜对比度不足：`ic_search_hint` 着色改 on_surface；共享主题库 `primaryTextColor` 暗色判定取反由 `e50c5b9cf` 独立补交 | ✅ 通过（像素对比度 ≈13:1/≈19:1；遗留观察：目录页展开胶囊 hint 放大镜深色下仍偏暗——该处走 SearchView+applyTint，即 e50c5b9cf 所修路径） | B09-验收.md §G15-01；e50c5b9cf 提交说明 |
| G15-02 | low | 反转目录序号滞后：`TocViewModel` 反转重编 index 时同步 durChapterIndex | ✅ 通过（修复前后对照截图）；遗留观察：底部信息条 tvCurrentChapterInfo 反转后仍旧值（记录备查） | B09-验收.md §G15-02；04/05 |
| G15-03 | low | 快速滚动条不可见：`FastScroller` 常显淡滑块+拖动全显+时延 1.5s | ✅ 通过；字母气泡全工程无 SectionIndexer 实现属修复前既有状态（记录备查） | B09-验收.md §G15-03 |
| G15-06（含 G15-07） | medium | 书签搜索不匹配原文+SQL 缺括号：`BookmarkDao.flowSearch` 增 bookText 分支并加括号 | ✅ 通过（含修复前后 SQL 对照） | B09-验收.md §G15-06；07/08/35 |
| G15-08 | medium | 删除书签无二次确认：`BookmarkDialog` alert | ✅ 通过（浅+深） | B09-验收.md §G15-08；10/11/12/33/34 |
| G15-09 | low | 0 结果计数条保留旧值：0 结果分支同步「共 0 条」+占位行 | ✅ 通过 | B09-验收.md §G15-09；14/15/27 |
| G15-10 | low | 替换净化勾选不持久化且需重搜：AppConfig 键+自动重搜 | ✅ 通过（浅+深、正反向） | B09-验收.md §G15-10；16-19、28-30 |

### B10（P1）规则管理页 —— 7 项，7 通过 ✅

验收文档 `B10-验收.md`（7/7 通过）；截图 `screenshots/B10/`（16 张）；提交 `ef05ffd3c`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G08-11 | medium | 起效替换规则 scope 未持久化（需复测）：复测三列正确落库并回显，原报告现象不复现，按文档口径闭环 | ✅ 通过 | B10-验收.md §G08-11；14/15/16 |
| G16-03 | low | 连选与拖拽冲突全表重排：拖拽仅行中部可启动+同号去重 | ✅ 通过（连选 DB 顺序不变、行中拖拽正常换位） | B10-验收.md §G16-03；06/07 |
| G23-01 | medium | 字典规则保存无名称校验：空名拦截+查重 | ✅ 通过（附加发现重名拦截） | B10-验收.md §G23-01；11 |
| G23-02 | medium | 字典规则批量删除无确认：确认框（含所选名） | ✅ 通过 | B10-验收.md §G23-02；13 |
| G24-02 | low | 禁用规则行无降色：alpha 0.45（TXT+字典双 adapter） | ✅ 通过（附带发现：行内开关切换后降色需待重绑才刷新，次要瑕疵已记录） | B10-验收.md §G24-02；01-05 |
| G24-03 | low | 置顶/置底刷新延迟 1-2s：本地重排不等 flow 重查 | ✅ 通过（点击后首个可观测帧同帧重排） | B10-验收.md §G24-03；08/09 |
| G24-05 | low | 批删确认框不显示规则名：列出前 5 条+「等 N 条」 | ✅ 通过 | B10-验收.md §G24-05；10 |

### B11（P1）远程入库与服务磁贴 —— 4 项，4 通过 ✅

验收文档 `B11-验收.md`（4/4 通过）；截图 `screenshots/B11/`（47 张）；提交 `1965417a2`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G28-01 | medium | WebDav 导入 zip 恒「未入库」：`BookDao.hasFile` 放宽 origin 子串匹配（仅非 loc_book 分支） | ✅ 通过（新旧 SQL 对照+重复导入无重复+本地去重回归） | B11-验收.md §G28-01 |
| G26-02 | low | 压缩包行已入库状态跨进入不一致：与 G28-01 同源 | ✅ 通过（连续 3 次进入一致） | B11-验收.md §G26-02 |
| G28-02 | medium | QS 磁贴停止失效/isRun 脱节：WebService.stop 幂等化+serve 重入不重复前台+磁贴重试 | ✅ 通过（curl 000+onDestroy、启停 5 轮全绿、无重复启动日志） | B11-验收.md §G28-02 |
| G28-03 | low | 磁贴无副标题且标题截断：Tile subtitle+「阅读 Web」（Manifest label 改引用 1 行，计划外必要偏差，99-复核意见已认可） | ✅ 通过（浅+深） | B11-验收.md §G28-03 |

### B12（P1）Web 前端与对外 API —— 12 项，12 通过 ✅

验收文档 `B12-验收.md`（12/12 通过）；截图 `screenshots/B12/`（49 张）；提交 `1965417a2`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G29-01 | medium | Web 书架无删除入口：SPA 新增删除按钮+confirm+POST /deleteBook | ✅ 通过（浅+深、curl 回归） | B12-验收.md §G29-01 |
| G29-02 | medium | 书源管理页右侧功能区被裁剪：`.editor` flex 布局修复 | ✅ 通过（A/B 注入对照：溢出 510px→完全在视口内；残留：412px 下工具条「清空」超界 17px 已记录） | B12-验收.md §G29-02 |
| G29-03 | low | 编辑表单自动弹快捷键说明：bundle 初值 J(!0)→J(!1) | ✅ 通过（手动入口可用） | B12-验收.md §G29-03 |
| G29-13（含 G29-05） | medium | Web 主题不跟随 App 日夜：getReadConfig 暴露 appIsNight+四页统一变体 | ✅ 通过（4 轮实测：系统深/浅、App 暗色、theme=6 覆盖优先） | B12-验收.md §G29-13 |
| G29-06 | medium | 传书文件控件超视口：wifi_send.css 布局修复 | ✅ 通过（inputInViewport+上传全流程入库） | B12-验收.md §G29-06 |
| G29-07 | low | 书架页首帧白屏：vue/index.html 加载占位 | ✅ 通过（CDP 拦截 bundle 模拟首帧；残留：Vue 挂载后数据前空白未处理，已记录） | B12-验收.md §G29-07 |
| G29-11 | low | /help/ 无 hash 整页空白：main.js 默认 hash 兜底 #appHelp | ✅ 通过（带 hash 不受影响） | B12-验收.md §G29-11 |
| G29-12 | low | 传书文件选择无 accept：fileTypes 白名单映射 accept | ✅ 通过（accept=.txt,.epub,.umd+前端校验） | B12-验收.md §G29-12 |
| G29-16 | low | 最近阅读显示已删书：挂载时校验并清除+提示 | ✅ 通过 | B12-验收.md §G29-16 |
| G29-08 | medium | saveReplaceRule/deleteReplaceRule 返回 isSuccess:false：成功路径 setData(true) | ✅ 通过（HTTP 层；Web 端无替换规则管理页面，报告已如实说明） | B12-验收.md §G29-08 |
| G29-09 | medium | saveWebReadConfig 整体替换清空配置：字段级合并 | ✅ 通过（仅 fontSize 变化其余保留） | B12-验收.md §G29-09 |
| G29-10 | medium | Provider cover 返回 Bitmap.toString：getCoverBase64 JPEG Base64 | ✅ 通过（解码 84×112 有效 JPEG+/cover 路由回归） | B12-验收.md §G29-10 |

### B13（P1）朗读与音频 —— 6 项：5 通过 / 1 未通过

验收文档 `B13-验收.md`（5 通过 + 1 不通过）；截图 `screenshots/B13/`（19 张）；提交 `1965417a2`（G11-05 键盘锚定部分随主题提交 `29902a8fb`）。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G12-01 | medium | 停止后重播倍速 UI 与实际不符：倍速持久化 audioPlaySpeed | ✅ 通过（心跳取证 1.1x/1.0x 双向+停止态调节生效） | B13-验收.md §G12-01 |
| G12-02 | low | 媒体键 STOP 被映射为暂停：MediaButtonReceiver 增 KEYCODE_MEDIA_STOP 分支 | ✅ 通过（有声+朗读两链路、127/126 回归） | B13-验收.md §G12-02 |
| G12-03 | low | 定时浮层设定后不关闭：applyTimer 末尾 dismiss | ✅ 通过（含关闭芯片回归） | B13-验收.md §G12-03 |
| G11-01 | medium | TTS 源保存无校验：name/url 非空校验 | ✅ 通过（浅+深） | B13-验收.md §G11-01 |
| G11-02 | medium | 删除 TTS 引擎无确认：确认框 | ✅ 通过（浅+深） | B13-验收.md §G11-02 |
| G11-05 | low | TTS 编辑弹窗键盘顶起保存按钮：SOFT_INPUT_ADJUST_PAN | ❌ 不通过（保存按钮可见可点已达成，但弹窗仍随 IME 上移 110px，**键盘弹出前缓存的固定坐标点击仍落空**——原报告口径未消除；复核复验 retestIds 不含此项，未复验） | B13-验收.md §G11-05；10 |

### B14（P1）备份设置与书架分组 —— 13 项，13 通过 ✅

验收文档 `B14-验收.md`（13/13 通过）；截图 `screenshots/B14/`（140 张）；提交 `eff082c49`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G30-03 | medium | 云端同步 GMT 按 +8 误释：`WebDav.kt` 改 ZoneOffset.UTC + lastBackup 移到确认后写 | ✅ 通过（区分性构造 +2h 复现；取消不污染 lastBackup） | B14-验收.md §G30-03；65-68 |
| G30-02 | low | 点备份前两次弹选择文件夹：canWrite=false 重试 300ms×3 再回落 | ✅ 通过（连点 5 次全直接备份） | B14-验收.md §G30-02；71 系列 |
| G30-04 | low | 恢复文件对话框无取消：补 cancelButton | ✅ 通过（浅+深） | B14-验收.md §G30-04；79-81 |
| G31-01 | medium | 直链规则仅校验非空：http/https 前缀校验 | ✅ 通过（非法拦截不关弹窗） | B14-验收.md §G31-01 |
| G31-02 | low | 直链测试弹窗标题 "result"：改 @string/test_result | ✅ 通过 | B14-验收.md §G31-02；93/96 |
| G29-14 | low | 书架快捷方式前台不切 tab：ShortCuts extra + MainActivity onNewIntent | ✅ 通过（前台+冷启双路径） | B14-验收.md §G29-14 |
| G01-01 | medium | 排序菜单后 tv_sort 不即时刷新：抽 upSortLabel() 统一刷新 | ✅ 通过（浅+深） | B14-验收.md §G01-01 |
| G02-01 | low | 首次点未选中标签误弹 toast：仅未选中时 select() | ✅ 通过 | B14-验收.md §G02-01 |
| G02-02 | medium | 分组拖动排序 order 重复/show 回退：写库前重读仅重排 order | ✅ 通过（DB order 唯一、show 无回退） | B14-验收.md §G02-02 |
| G03-01 | low | 单本删除弹窗无取消：补 noButton | ✅ 通过 | B14-验收.md §G03-01 |
| G03-04 | low | 拒绝通知权限无说明：Web 服务开启时 toast | ✅ 通过（拒绝/授权双向） | B14-验收.md §G03-04 |
| G03-05 | low | 所有书签空态空白页：empty_tip 占位 | ✅ 通过（浅+深） | B14-验收.md §G03-05 |
| G25-03（含 G08-01） | medium | 书架列表增删不实时刷新：去 conflate/delay(100)，改 flowWithLifecycleFirst(RESUMED) | ✅ 通过（协议入架即时出现、删除即时移除、连续 10 次增删无丢条目） | B14-验收.md §G25-03 |

### B15（P2）阅读设置弹窗与颜色选择 —— 10 项：7 通过 / 3 未通过

验收文档 `B15-验收.md`（7 通过 + 3 未通过）；截图 `screenshots/B15/`（104 张）；提交 `25fbedb8e`。

| 问题编号（含合并） | 严重度 | 修复要点（文件） | 验收结论 | 证据 |
|---|---|---|---|---|
| G07-01 | low | WebDav 未配置同步动作静默：menu_get_progress/menu_cover_progress 前置 toast | ✅ 通过 | B15-验收.md §G07-01 |
| G07-07 | low | 自定义深色背景无对比度提示：tipLowContrast()（<3f toast） | ✅ 通过（仅改背景触发，已如实记录） | B15-验收.md §G07-07 |
| G07-08 | low | 颜色 chip 点击无效+hex 被输入法改写：chip onClick+cpv_hex inputType | ❌ 不通过（部分）：hex 输入不被改写 ✅、键盘确认可点 ✅；**点 chip 上 hex 文字仍无响应**（TooltipCompat 吞触摸，根因 `BgTextConfigDialog.kt:387`）；未复验 | B15-验收.md §G07-08 |
| G08-02 | low | 日志/起效替换空态无提示：两弹窗空态占位 | ✅ 通过（浅+深） | B15-验收.md §G08-02 |
| G09-02 | low | 配色弹窗状态栏开关无即时效果：开关回调刷新 | ❌ 不通过（Activity 窗口设置不作用于 Dialog 窗口，弹窗内像素零变化；仅关闭后收口）；未复验 | B15-验收.md §G09-02 |
| G09-04 | low | 新增配色空名持久化不一致：空名兜底「文字」四处口径统一 | ✅ 通过（含导出文件名） | B15-验收.md §G09-04 |
| G10-03 | low | 字体目录快捷项前导斜杠：写入/展示统一 SD/Fonts | ✅ 通过（verifyHint「列表非空」因设备无 /SD/Fonts 不可满足，设备限制已如实标注；真实目录对照验证链路可用） | B15-验收.md §G10-03 |
| G10-04 | low | 恢复默认字体落盘延迟：selectFont 后立即 ReadBookConfig.save() | ✅ 通过（立即读文件已空） | B15-验收.md §G10-04 |
| G11-04 | low | 日志条目 linkify 与点按堆栈冲突：分区点击 | ❌ 不通过（部分）：外链劫持消除+长按复制可用 ✅；**点正文仍不弹堆栈**（`item_app_log.xml:28` textIsSelectable 吞触摸；99-复核意见 §3.1：`AppLogDialog.kt:115-144` 验收后又改 OnTouchListener 方案，验收记录未更新）；未复验 | B15-验收.md §G11-04 |
| G32-03 | low | 主色调弹窗首圆显示白色：ColorPreference alpha 归一化 | ✅ 通过（浅+深回显） | B15-验收.md §G32-03 |

---

## 3. 暂缓清单与处理结果（15 项，摘自 docs/修复计划.md §4，action=defer）

"处理结果"栏汇总 2026-11-28/29 返工轮（§7）与遗留项轮（§8）的实际结论；标 ⏳ 者为尚未闭环项。

| 编号 | 严重度 | 暂缓原因（计划原文摘要） | 处理结果 |
|---|---|---|---|
| G01-03 | low | 开关对在线书生效、全本地书架零反馈；是否为本地书补展示需产品决策 | **维持设计**：本地书不产生"更新"，用户 2026-11-28 确认无需改动 |
| G01-04 | low | 等待更新角标正计数依赖在线书源；展示策略需产品决策 | **维持设计**：同上，本地书无待更新概念 |
| G03-02 | low | 复核存疑：仅 1/5 次复现、无代码证据 | ✅ **通过**（§7）：⋮ 菜单首击 12 轮全生效，未复现 |
| G04-01 | medium | 复核存疑：根因表述与代码不符，疑为 mock 数据覆盖 | ✅ **通过**（§7）：mock 重构逐源封面后网格 ≥3 源，刷新稳定 |
| G09-01 | low | 书级 pageAnim 优先属既有设计；改交互规范需产品决策 | ✅ **已实现**（§9，c 方案）：样式弹窗改动画时若书级已显式设置则弹「本书使用独立翻页动画，是否覆盖？」，确认覆盖书级+全局并落库，取消则全不改动回退选中；R5 复验场景 a/b 均通过 |
| G09-05 | low | 简繁菜单加「清空缓存」属新增功能 | ✅ **已实现**（§8）：菜单增第 4 项，R4 复验通过 |
| G10-02 | low | 复核存疑：单次复现与时钟跳变同期 | ✅ **通过**（§7）：3 轮深浅切换 themeMode 恒 "0" |
| G10-05 | low | 章节名不可见疑点未定论 | ✅ **通过**（§7）：浅/深裁剪均可见（PIL std=38.5/43.1） |
| G12-04 | low | 自动翻页面板固定浅色，是否跟随深色待定 | ✅ **已实现**（§8）：改用 surface DayNight，R4 复验浅 #FAF9F7 / 深 #141312 |
| G15-05 | low | 复核存疑：仅 1 次未复现 | ✅ **通过**（§7）：书签搜索清空恢复 10 轮全过 |
| G20-06 | low | 补全下拉需接入词库，属产品决策 | ✅ **已实现**（§8）：CodeView 词库+输入门槛，R4 复验弹候选/插入/空输入不弹 |
| G24-04 | low | 零选态"反选禁用/全选可用"逻辑自洽，启用策略待定 | **维持设计**：已向用户解释语义（反选=全选无意义），用户未要求改动 |
| G27-03 | low | 单次 UI 冻结未复现、无 ANR 日志 | ✅ **受控复现未复现（倾向非应用缺陷）**：低负载隔离实验数百次操作全部即时响应、ANR/FocusEvent 0 命中、主线程全空闲（见《复验-G27-03-受控.md》）；R1b 的唯一 ANR 伴随 system_server 同期 ANR 与 Load 4.83+，属环境混杂。不做代码修复，维持观察项 |
| G29-04 | medium | 订阅源管理页删页或补路由需产品决策 | ✅ **已清理**（§8）：Web SPA rss 路由/API/store/editor 残留全删，`/rssSource` 404，R4 复验通过 |
| G33-01 | low | debug 构建跳崩溃报告属上游有意设计 | **维持设计**：已向用户解释（`BuildConfig.DEBUG` 短路，release 才弹），用户未要求改动 |

---

## 4. 冒烟测试结论与复核意见

### 4.1 冒烟测试（docs/修复验收报告/冒烟-验收.md，2026-11-27）

- 设备 emulator-5554（Android 15/SDK 35），应用全程未重新构建、未重装；截图 `screenshots/smoke/`（42 张，`find` 实测与报告自述一致）。
- **结论：7/7 冒烟项通过；全程 0 次 FATAL EXCEPTION、0 次 ANR**（`adb logcat -b crash -d | grep -c "FATAL EXCEPTION"` → 0）。
  - 7 项：书架加载与书籍打开、阅读翻页/菜单/目录/返回、本地搜索、书源管理页、主题浅↔深切换（应用内+跟随系统）、我的/设置主要入口、**漫画阅读页打开不崩溃（G13-01/G14-01/G22-06 专项）**。
  - 漫画专项含音量键/PAGE_DOWN 翻页（G07-09 修复点）与位置恢复；G07-02（菜单 BACK）修复后行为亦在冒烟中复验通过。
- 新出现 3 条（均非本次修复引入）：
  - **P1**（低，未稳定复现）：漫画首次进入后部分翻页入口无响应，重进即正常，列为观察项（线索：`ReadMangaActivity.scrollPageTo` 的 canScroll 判定时机）。
  - **P2**（低）：本地搜索页回车牵出全网搜索，被前序批次遗留的 G26 测试书源验证码/跳转弹窗打断（遗留测试数据，已取消，进程未崩溃）。
  - **P3**（信息）：G13 mock 书源 ruleContent 在模拟器 DB 被前序批次改写为纯文本规则导致「加载内容失败」，已按 fixture 订正（测试数据订正，非代码改动）。
- 未覆盖（报告 §5 如实声明）：Web 前端/远程书籍/真实 WebDav/扫码/朗读出声/通知与磁贴；漫画域 60 个功能点逐项走查未做（仅冒烟级）。

### 4.2 复核意见（docs/修复验收报告/99-复核意见.md，第 3 轮代码复核，2026-11-27）

- 本轮实际执行：强制全量重编 `:app:compileAppDebugKotlin --rerun-tasks`（BUILD SUCCESSFUL，40 tasks executed）、强制重跑 detekt（通过）、epub 资产 6/6 逐字节 cmp、暂存区一致性、与第 2 轮 diff 逐文件 MD5 比对；**未做任何上机验证（无设备授权）**。
- **第 2 轮 2 个 mustFix 均已解决，本轮无新增 mustFix**：
  - M1 资源入库：epub 6 文件、ic_drag_handle.xml、cpv_dialog_color_picker.xml 已 git add，`.ci_tmp/` 已忽略，垃圾文件已删；
  - M2 setCharset：保留用户目录规则、位置越界才归零（`ReadBook.kt:902-919`），代码层审查通过；存在一个小窗口期（charsetChangedPending 标志被旧排版消费）判非阻断。
- 覆盖面：全计划文件交叉比对，29 个「计划提到但未改动」候选全部有解释（备选实现位置/证据引用/暂缓项），**无新漏改**；`AndroidManifest.xml` 仅 1 行 label 改引用（B11 验收覆盖的可接受偏差）；strings.xml 插入点在文件中部属轻微流程偏差（非阻断）。
- 验收判定分布（§3.1）：9 个验收未通过项，其中 **G04-03、G08-08/G08-09 代码在验收后已被再次修复，G05-02、G06-04 验收后又有改动（N8），均无复验记录，必须重新上机验证**。
- 非阻断 8 项（N1–N8）：重复源 # 覆盖面偏宽、反转目录未落库、RE_QUOTE_GROUP 改写 img 引号+摘要剥离 img 未实现、AppConfig 默认 maxLine=8 计划外变更、ic_drag_handle 硬编码色、预览对象就地改写 id、replaceLeftoverImgTag 替换面偏宽、验收后改动无复验记录。
- 计划外夹带：`app/build.gradle` 的 compileClassicDebugKotlin 别名任务（无害但与计划无关，**建议明确去留**）。
- retestIds = `G08-08、G08-09、G04-03、G06-06、G17-02、G18-01、G07-04` → **已由《复核复验.md》（2026-11-28）全部上机复验通过（7/7）**。
- docs/ 入库（用户 2026-11-28 决策）：全部 .md + 截图入库，截图按"保留视觉证据、压缩体积"取舍——3411 张图经 PNG 调色板量化（128 色、宽 1080→540）由 703MB→155MB（降 78%），文件名/扩展名不变故正文引用无需改动；docs/ 总量 721MB→173MB。

### 4.3 复核复验（docs/修复验收报告/复核复验.md，2026-11-28）

- 对 retestIds 7 项上机复验，**7/7 PASS**（G08-08、G08-09、G04-03、G06-06、G17-02、G18-01、G07-04），截图 `screenshots/re-review/`（27 张，`find` 实测；报告自述 24 张）。
- 其中 **G08-08/G08-09、G04-03、G18-01 三项由首轮未通过转通过**；G06-06、G17-02、G07-04 为已通过项的独立再确认。
- G04-03 复验中清理了一处前序遗留脏数据（books 表同名同作者旧记录）后三轮复现一致，已如实记录为测试数据订正。

---

## 5. 提交记录（git log 实测：275fa114c..HEAD 共 9 个提交，均 2026-11-28）

| # | Hash | 标题 | 覆盖批次 | 覆盖编号 |
|---|---|---|---|---|
| 1 | `29902a8fb` | fix(主题): 主题外观与共享资源修复——剪贴板导入反馈/典雅蓝配色/深色splash/Markdown渲染 | B05 | G32-01/02/04/05、G01-02、G11-03（含 G20-03/G22-05）、G33-02/04；并携带各批次 strings.xml 追加（web_tile_label*、view_details、app_log_empty、scan_folder_menu 等）；G06-02/G06-05/G11-06/G33-03 为 docs/功能点梳理 文档修订（docs/ 未入库，不在代码提交内）；CoverRuleConfigDialog/ThemeConfigFragment 承载 G11-05 键盘锚定部分 |
| 2 | `25fbedb8e` | fix(阅读): 漫画启动崩溃、阅读交互、正文渲染与阅读设置弹窗修复（B01/B06/B09/B15） | B01/B06/B09/B15 | B01：G13-01（含 G14-01/G22-06）、G08-10、G07-02/03/05/06、G08-03/06/07、G12-05、G29-15、G01-05；B06：G08-08（含 G08-09）、G07-04（含 G10-01/G08-05）、G08-04、G09-03、G21-03；B09：G15-01/02/03/06（含 G15-07）/08/09/10；B15：G07-01/07/08、G08-02、G09-02/04、G10-03/04、G11-04、G32-03；另携带 G05-05 支持（ReadBook.kt）与 G20-07 部分（AppConfig） |
| 3 | `d637c29be` | fix(缓存导出): 恢复 epub 模板资产、导出与缓存链路修复（B02） | B02 | G17-02【high】、G17-03（含 G17-04）、G17-06/01/05、G03-03（含 G30-01）、G22-03/04、G15-04；TocViewModel.kt 同时携带 G15-02（主修复随阅读提交） |
| 4 | `0bde5fa0d` | fix(导入): 规则导入主键与去重、协议/本地导入修复（B03/B08） | B03/B08 | B03：G16-01【high】（含 G22-01/G25-04/G25-05）、G16-02（含 G22-02/G25-06）、G25-08、G24-01/06；B08：G25-01/07/10、G26-01/03/04/05、G27-01/02 |
| 5 | `fcf5114ec` | fix(换源): 换源、搜索与书籍详情修复（B04） | B04 | G05-03/01/02/04/05/06/07、G06-01/03/04/06、G04-03/04/02、G25-09（G05-05 主逻辑随 `25fbedb8e` 提交） |
| 6 | `ef05ffd3c` | fix(书源): 书源管理与调试、规则管理页修复（B07/B10） | B07/B10 | B07：G19-01/02/03/04/05/07、G18-01/02/03（含 G19-06）、G20-01/02/04/05/07、G21-01/02（含 G25-02）/04；B10：G08-11、G16-03、G23-01/02、G24-02/03/05；另含 detekt-baseline 同步 |
| 7 | `1965417a2` | fix(web): Web 前端与对外 API、服务磁贴与音频播放修复（B11/B12/B13） | B11/B12/B13 | B11：G28-01/02/03、G26-02；B12：G29-01/02/03/06/07/08/09/10/11/12/13（含 G29-05）/16；B13：G12-01/02/03、G11-01/02/05 |
| 8 | `eff082c49` | fix(备份书架): 备份设置与书架分组修复（B14） | B14 | G30-02/03/04、G31-01/02、G29-14、G01-01、G02-01/02、G03-01/04/05、G25-03（含 G08-01） |
| 9 | `e50c5b9cf` | fix(主题): 修正 primaryTextColor 暗色判定取反——前景色语义错误致目录页搜索放大镜近乎隐形 | B09 配套 | G15-01（B09）的 lib/theme 域配套修复——主修复（ic_search_hint 着色）已随 `25fbedb8e` 提交，本文件为遗漏路径独立补交 |

提交后工作区遗留（`git status --porcelain` 本次实测）：`M  .gitignore`（暂存，新增 `.ci_tmp/` 忽略项）、` M app/build.gradle`（未暂存，新增 compileClassicDebugKotlin 别名任务，99-复核意见建议明确去留）、`?? docs/`（本报告及全部验收文档/截图所在目录，整体未入库）。

---

## 6. 遗留待办（提交前需处理）

1. ~~**7 项未通过项**~~ → **已收口（返工轮 §7）**：G05-02、G06-04、G21-04、G11-05、G07-08、G09-02、G11-04 全部上机复测/复验转通过；G11-05 经三轮根因迭代修复（提交 `9badb34b1`）。
2. ~~**3 项未验收项**~~ → **已补验收（返工轮 §7）**：G05-05、G20-04、G20-07 上机验证全部通过。
3. ~~**docs/ 入库取舍**~~ → **用户 2026-11-28 决策并已执行**：全部 .md + 截图入库，截图压缩（3411 张 703MB→155MB，PNG 128 色量化 + 宽 1080→540），docs/ 总量 721MB→173MB，文件名不变。
4. **app/build.gradle 别名任务去留**（99-复核意见 §2.1）→ 已随 chore 提交 `252eb4bcc` 收口，别名任务保留。
5. ~~冒烟遗留观察项：漫画首次进入部分翻页入口无响应（P1）~~ → **已复测通过（返工轮 §7.1）**：清缓存首入+翻 5 页无崩溃、图片加载与跨章自动加载正常；漫画域 60 个功能点完整补测——**用户 2026-11-29 确认用不到漫画，不再安排；漫画功能本身保留**（修复计划 §5.3）。

---

## 7. 返工轮复测/复验（2026-11-28，处理"待复测/重新修复"项）

处理 §6 遗留待办第 1/2/5 条：7 项未通过、3 项未上机验证、暂缓清单中 6 项复核存疑、冒烟 P1 漫画观察项。执行方式：3 个串行真机复测批次（R1a/R1b/R1c）+ 2 个复验批次（R2a/R2b）+ G11-05 四轮迭代复验（R3/R3b/R3c/R3d），全部独立上机、浅/深双主题。报告：`复测-第1轮-R1a.md`、`复测-第1轮-R1b.md`、`复测-第1轮-R1c.md`、`复验-第2轮-R2a.md`、`复验-第2轮-R2b.md`、`复验-第3轮-R3.md`、`复验-第3轮-R3b.md`、`复验-第3轮-R3c.md`、`复验-第3轮-R3d.md`；截图 `screenshots/round1-复测/`、`round2-复验/`、`round3-复验/`。

### 7.1 结论汇总

| 类别 | 编号 | 处理方式 | 结果 |
|---|---|---|---|
| 未通过 → 通过（复测） | G05-02、G11-04 | 验收后已改代码，本轮直接上机复测 | ✅ 浅/深均通过（BACK 两段式收面板、日志正文点按弹堆栈 TextDialog） |
| 未通过 → 通过（返工代码复验） | G21-04 | ef05ffd3c 返工（正文失败 invalidateResult 作废缓存）此前未上机 | ✅ 输错 9999 失败页后开下一章重新弹码（新 /vc.png）；输对 G214 全程仅 1 次弹码、5 章 code=G214 静默加载 |
| 未通过 → 通过（返工代码复验） | G07-08 | 25fbedb8e 返工（chip 文字/色点/容器 8 处 onClick）此前未上机 | ✅ 浅/深 3 入口（chip hex 文字/色点/text chip）均开取色器；hex 输入不被改写回归通过 |
| 未通过 → 通过（本轮修复后复验） | G06-04 | 实测失败 → 根因定位 → 修复 → 复验 | ✅ R2a：键盘弹出底栏三按钮 top 在键盘上缘之上可点，BACK 两段式保持 |
| 未通过 → 通过（本轮修复后复验） | G09-02 | 同上 | ✅ R3：弹窗内拨动开关 0.9s 内状态栏图标翻转（浅/深、双向）、关闭收口一致 |
| 未通过 → 通过（本轮修复后复验） | G11-05 | 同上（四轮迭代，见 7.2） | ✅ R3d：浅/深 IME 弹出/收起全程 menu_save bounds 恒定，固定坐标保存落库，登录url 滚入可视区可输入 |
| 未上机验证补验收 | G05-05 | 首次上机验证（fcf5114ec/25fbedb8e） | ✅ 深/浅各 2 次单章换源：标题/正文/页脚均「第二章 路上」，DB durChapterIndex=1、origin 保持 |
| 未上机验证补验收 | G20-04 | 首次上机验证（ef05ffd3c） | ✅ 键盘助手条目手柄拖拽 1→6 位即时生效、重开保持、DB serialNo 同步 |
| 未上机验证补验收 | G20-07 | 首次上机验证（ef05ffd3c） | ✅ CodeDialog 固定高度框 55 行溢出后 fling 平滑滚至底部 |
| 暂缓/复核存疑复测 | G03-02 | 书架管理 ⋮ 菜单首击 12 轮回归 | ✅ 未复现 |
| 暂缓/复核存疑复测 | G15-05 | 书签 Tab 搜索清空恢复 10 轮回归 | ✅ 未复现 |
| 暂缓/复核存疑复测 | G10-02 | 跟随系统深浅切换 3 循环 | ✅ 界面均跟随、themeMode 保持 "0"（约 10s 延迟属系统节流） |
| 暂缓/复核存疑复测 | G10-05 | 附加区域开/跟随页面关组合 | ✅ 浅/深 tv_chapter_name 裁剪均可见（PIL std=38.5/43.1 非空白） |
| 暂缓/复核存疑复测 | G04-01 | mock 测试数据重构后复测（见 7.3） | ✅ 首开网格 SRC-A/B/F ≥3 源封面、停止刷新后仍 ≥3、server.log 三条逐源 200 |
| 暂缓/复核存疑复测 | G27-03 | 两次观察（R1b/R2b）+ 受控复现（2026-11-29） | ✅ **受控未复现、倾向非应用缺陷**：低负载隔离数百次操作无冻结、ANR/FocusEvent 0 命中、主线程全空闲；R1b ANR 伴 system_server 同期 ANR 与 Load 4.83+（环境混杂），不做代码修复、维持观察项（详见《复验-G27-03-受控.md》） |
| 冒烟遗留观察 | 漫画首次进入翻页 | 清缓存首入 + 翻 5 页 | ✅ 无崩溃（FATAL=0）、首屏占位→图片成功、跨章自动加载正常 |

### 7.2 本轮代码修复（3 文件，提交 `9badb34b1`）

| 项 | 失败形态（实测） | 根因 | 修复 | 复验 |
|---|---|---|---|---|
| G06-04 | 键盘弹出底栏三按钮被盖（窗口 pan 221px、视图树 ime=0） | 浮窗 Dialog decorFitsSystemWindows=true 时 IME inset 被框架消费用于平移窗口，inset 监听恒拿 0 | SearchScopeDialog API 30+ 改 edge-to-edge（setDecorFitsSystemWindows(false)+ADJUST_NOTHING），按 ime\|systemBars 底部 inset 补根布局 padding；API<30 保留框架 ADJUST_RESIZE | R2a ✅ |
| G09-02 | 弹窗内拨动开关状态栏图标零像素变化（mAppearance 位到达 SystemUI 但 AppearanceRegion 栈 isLight 不翻转） | 状态栏图标 tint 由覆盖状态栏区域的窗口外观决定：80% 高弹窗帧不覆盖状态栏区域，其外观位进不了区域栈；失焦 Activity 的 appearance 请求被系统丢弃 | BgTextConfigDialog 弹窗窗口拉满全屏高（透明窗底、卡片底部锚定视觉不变、内容按 80% 屏封顶），使弹窗窗口覆盖状态栏区域、其外观请求即时驱动 tint | R3 ✅（0.9s 内翻转，视觉回归干净） |
| G11-05 | 弹窗随 IME 整体上移 110px、键盘弹出前固定坐标点击保存落空 | 框架对 Dialog 窗口强制 INSET_PARENT_FRAME_BY_IME 私有标志，WindowLayout 无视 sim=nothing 将共享父帧按 IME 内缩 820px，弹窗随钳位上移（R3c dumpsys 诊断） | HttpTtsEditDialog：弹窗窗口 edge-to-edge；宿主 Activity 窗口与宿主弹窗 SpeakEngineDialog 窗口（childFragmentManager 显示链的 parent window）显示期间固定 ADJUST_NOTHING、onStop 还原；顶部锚定（gravity TOP）——父帧只从底部内缩、上缘恒定，弹窗 top 不动 | R3d ✅ |

G11-05 迭代记录：R2a（宿主 Activity 固定，败——弹窗帧仍随父钳位）→ R3（弹窗 edge-to-edge，败——sim=nothing 已生效仍位移，宿主窗不动）→ R3b（宿主弹窗固定，败——证据收敛：位移源于共享父帧内缩而非兄弟窗口 pan，R3b 兄弟 pan 假设被 R3c 证伪）→ R3c（dumpsys 定位 pfl=INSET_PARENT_FRAME_BY_IME）→ R3d（顶部锚定，通过）。

### 7.3 测试环境变更（不入库，如实记录）

- mock 重构（G04-01 复核存疑所指"测试数据缺陷"）：`.ci_tmp/rereview/rereview_server.py`（:8111/:8112）新增 `/search/{a,b,f}` 逐源搜索路径（响应形态与旧 /search 完全一致，仅 coverUrl 区分）与 `/cover/{a,b,f}.png` 三色封面路由；应用 DB 三源 searchUrl 改写为逐源路径（旧 /search 路由原样保留，不影响已复验的 G04-03/G05-05 路径）
- G21 mock（:8866）重启；G21 两书源与 G21测试书 留存于应用内供后续复验
- 构建版本链：legado_app_3.26.112812 → 112816（G06-04）→ 112817（G09-02+G11-05 v1）→ 112818（G11-05 v2）→ 112819（G11-05 v3 顶部锚定，最终）

---

## 8. 遗留项轮（2026-11-28/29，用户决策项处理与 docs 入库）

用户逐项决策后，对 §3 暂缓清单中可处理项落地。报告：`复验-第4轮-R4.md`；截图 `screenshots/round4-复验/`；代码提交 `04e015ef7`。

### 8.1 已实现并复验通过（4 项，R4 4/4）

| 项 | 改动 | 复验证据 |
|---|---|---|
| G09-05 | ChineseConverter 简繁菜单追加「清空缓存」：清当前书正文缓存（含转换结果）并重载当前章节 | 菜单 4 项、toast「缓存已清空，正文已重新加载」、重进章节正文正常无崩溃 |
| G12-04 | AutoReadDialog 弹层底色由 bottomBackground（阅读主题固定浅色）改为 `surface`（values-night #141312） | 浅采样 #FAF9F7 / 深 #141312 差异明显、文字可读；速度滑块与目录/主菜单/停止按钮正常 |
| G20-06 | CodeView 挂书源/JS 常用关键词词库（20+ 词）并覆盖 `enoughToFilter()`（输入≥1 字符才弹候选） | 输入 `js.`/`java.` 弹候选（含 `java.ajax`）、点选插入成功、空输入不弹全量列表 |
| G29-04 | Web SPA 清 rss 残留：`/rssSource` 路由、getRssSources/saveRssSource API 分支、store/editor 的 rss 判断；重建 dist 同步 assets（保留 loading 占位） | Web 书源页正常可编辑；`#/rssSource` 空白、`/rssSource` 返回 FileNotFound；新 JS 无 rss 端点残留 |

### 8.2 经查证维持设计/未改动的 5 项

- G01-03「显示上次更新时间」/ G01-04「显示等待更新数量」：本地书不产生更新，开关零反馈属设计（用户 2026-11-28 确认无需改动）
- G24-04：零选态反选禁用/全选可用语义自洽（反选=全选无意义），已解释、未要求改动
- G33-01：debug 构建 `BuildConfig.DEBUG` 短路跳过崩溃报告弹窗属上游有意设计，release 才弹，已解释、未要求改动
- G09-01：R4 观察确认书级翻页动画优先属既有设计（重开界面仍显示「覆盖」选中）；用户随后选定方案 (c)，已于 2026-11-29 实现并上机复验通过（见 §9），此处仅记录当时观察结论

### 8.3 docs 入库（用户 2026-11-28 决策）

- 全部 84 份 .md + 3411 张截图入库；截图经 PNG 128 色量化 + 宽 1080→540 压缩（703MB→155MB，降 78%），文件名/扩展名不变故正文引用零改动；docs/ 总量 721MB→173MB
- README §1/§4/§6、§3 暂缓清单处理结果栏同步

### 8.4 未闭环项（如实记录）

- G27-03：受控低负载隔离复现（2026-11-29，见《复验-G27-03-受控.md》）数百次操作无冻结、ANR/FocusEvent 0 命中、取证点主线程全空闲——倾向非应用缺陷，不做代码修复，维持观察项（日后若出现无环境混杂的干净 ANR 再重评）
- 漫画域 60 功能点完整补测：用户 2026-11-29 明确用不到漫画，从待办撤掉；漫画功能本身保留（21 个模块源码 + Manifest 注册 + 类型系统完整，R1c 首入翻页观察 pass）

## 9. G09-01 c 方案轮（2026-11-29，书级翻页动画覆盖确认提示）

用户选定 §3 G09-01 方案 (c)。改动：`app/src/main/java/io/legado/app/ui/book/read/config/ReadStyleDialog.kt` 翻页动画单选监听——当前书 `Book.config.pageAnim >= 0`（书级显式设置过动画，`getPageAnim()` 优先于全局）且与新选值不同 → 弹「本书使用独立翻页动画，是否覆盖？」确认框；「覆盖」同时写全局 `ReadBookConfig.pageAnim` 与书级并经 `ReadBook.saveRead()`（`appDb.bookDao.update`）落库、`upPageAnim()`+`loadContent(false)` 即时生效；「取消」全局与书级均不改、单选回退本书生效动画（`revertingPageAnim` 标志防程序性回退再触发）；书无独立动画（null/负值）直接改全局不弹。语义注：任务背景"书级 0=跟随全局"与源码不符，实际 0=覆盖动画，回退条件是 null/<0，实现按源码语义。

复验（`复验-第5轮-R5.md`，截图 `screenshots/round5-复验/`）：场景 a（g02book1 书级设覆盖→弹窗改滑动→提示弹出→取消回退→确认覆盖→DB pageAnim=1、全局=1、重开书仍显示书级值）pass；场景 b（g02book4 无书级→改全局仿真→不弹直接生效、书级零污染）pass；全程 0 FATAL EXCEPTION。过程备注：复验初遭遇模拟器假死（guest load 82、screencap 挂死），`adb emu kill` 后原参数重启恢复，判定均在正常环境取得。

---

## 10. G34-01 深色目录当前章不可辨（2026-11-29，新发现项）

用户反馈深色模式下查看目录区分不出当前章节。委派 qoder CLI（Qwen3.8-Flash）定位+实现+编译，编译成功（`BUILD SUCCESSFUL in 2m 32s`，`legado_app_3.26.112918.apk`）后 CLI 因 `Model queue wait failed` 退出，上机复验/报告/提交由主会话接管完成。

- 根因：原当前章只把标题染 `accentColor`（浅底 #FF6B2C/#FAF9F7 ≈2.70:1，不达 AA；深底虽有 6.53:1 但只有色相差、无形状差）。
- 修复：`ChapterListAdapter.kt` 当前章改「`on_primary_soft` 文字 + 加粗 + `primary_soft` 整行柔光带 + 左侧 3dp 指示条」三重标识；新增 `bg_chapter_current.xml`、`item_chapter_list.xml` 指示条；卷名/普通章逻辑保留。
- 复验（`复验-目录当前章深色标识.md`，截图 `screenshots/toc-dark-fix/` 6 张）：浅色/深色当前章均明显可辨；点第2章后标识跟随；卷名行不受影响；**4/4 pass**。PIL 采样 WCAG 对比度：浅 **4.83:1**（#B34A15 / #FFF0E6）、深 **5.10:1**（#FF6B2C / #3A241B），均达 AA。
- 补充反馈①（用户同日指出深色勾选与棕底混色）：当前章勾选由 `primaryColor`（#FF6B2C）改 `on_surface`（明 #20242B / 暗 #F3F0EB），对比度升至浅 13.98:1 / 深 12.76:1；新 APK `3.26.112920` 双主题截图 `TOC-5/TOC-6` 复验 pass。
- 补充反馈②（用户同日指出高亮颜色固定、不跟随主题色）：`upDurMark()` 改为运行时主题色动态派生——柔光底 = `backgroundColor` 叠 `primaryColor` 低透明度（浅 12%/深 20%）、文字/指示条 = 主题色压暗/提亮并循环校准到 ≥4.5:1、逐条构造 `RippleDrawable`；新 APK `3.26.112922` 上机把日间主题色从橙 `#FF6B4C` 改蓝 `#1976D2`，软底采样由 `#FAE7E2`（橙 12% 叠底）变 `#DFE9F2`（蓝 12% 叠底）、文字由 `#99402E` 变 `#0F477E`，截图 `TOC-7/9/10` 证实高亮跟随主题色且均达 AA（日/夜主色分离，深色跟 `colorPrimaryNight`）。测试环境主题色已还原。
- 补充反馈③（用户追问「还有其它这种吗」，选定全部改）：全项目搜出 13 处写死 `on_primary_soft`/`primary_soft` 固定橙色令牌，统一收口。在 `lib/theme/MaterialValueHelper.kt` 提炼公用 `contrastRatio()`/`themeSoftBg()`/`themeSoftForeground()`；3 处弹窗按钮（GroupManage/GroupSelect/SourcePicker）、8 处静态 XML 文本挂载（BookInfo 3 chip、AddToBookshelf 2、Bookmark、PageKey、UrlOption、AppLog）、2 处 ThemeList pill/选中行底全部改运行时主题色派生；删死资源 `bg_chapter_current.xml`、两个 drawable 改透明兜底、11 处 layout 固定色改兜底色。新 APK `3.26.112923` 橙→蓝抽样：书籍详情 chip 软底 `#FAE7E2`→`#DFE9F2`、分组弹窗确认字 `#99402E`→`#0F477E`，截图 `TOC-11~14`；detekt+编译通过，主题色已还原。
- 提交：见 git log（本轮 commit，未推送）。
