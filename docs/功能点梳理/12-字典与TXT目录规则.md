# 12. 字典与 TXT 目录规则

本区域覆盖：阅读中查词弹窗（DictDialog）、字典规则管理与编辑（ui/dict/rule）、TXT 目录识别规则管理与编辑及选择（ui/book/toc/rule）。

**本区域功能点总数：62**

源码依据（本次全部通读）：
- `app/src/main/java/io/legado/app/ui/dict/DictDialog.kt`、`DictViewModel.kt`
- `app/src/main/java/io/legado/app/ui/dict/rule/DictRuleActivity.kt`、`DictRuleAdapter.kt`、`DictRuleEditDialog.kt`、`DictRuleViewModel.kt`
- `app/src/main/java/io/legado/app/ui/book/toc/rule/TxtTocRuleActivity.kt`、`TxtTocRuleAdapter.kt`、`TxtTocRuleDialog.kt`、`TxtTocRuleEditDialog.kt`、`TxtTocRuleViewModel.kt`
- 菜单：`res/menu/dict_rule.xml`、`dict_rule_edit.xml`、`dict_rule_sel.xml`、`txt_toc_rule.xml`、`txt_toc_rule_edit.xml`、`txt_toc_rule_item.xml`、`txt_toc_rule_sel.xml`
- 布局：`res/layout/dialog_dict.xml`、`activity_dict_rule.xml`、`item_dict_rule.xml`、`dialog_dict_rule_edit.xml`、`activity_txt_toc_rule.xml`、`item_txt_toc_rule.xml`、`dialog_toc_regex.xml`、`item_toc_regex.xml`、`dialog_toc_regex_edit.xml`、共享组件 `res/layout/view_select_action_bar.xml`

---

## 一、阅读中查词（DictDialog）

**页面入口**：阅读界面长按选中文字 → 文本选择菜单「字典」（菜单项定义 `app/src/main/res/menu/content_select_action.xml:22`，菜单装配 `ui/book/read/TextActionMenu.kt:62`，点击处理 `ui/book/read/ReadBookActivity.kt:895-898`，`showDialogFragment(DictDialog(selectedText))`）。

### 1. 词典 Tab 切换查词
- 入口位置：查词弹窗弹出后自动用第 1 个已启用词典查询；点击词头下方的药丸 Tab 切换词典。代码：`ui/dict/DictDialog.kt:96-99`（建 Tab）、`:115`（Tab 点击）、`:155-194`（selectTab 查词），请求在 `ui/dict/DictViewModel.kt:23-38`。
- 功能说明：按已启用词典逐个请求词义（`DictRule.search`，`data/entities/DictRule.kt:36-47`：urlRule 拉网页、showRule 提取正文）；切换时旧请求取消、正文区显示加载圈，错误消息以 error 色显示。已启用词典 ≤4 个时 Tab 等宽铺满，>4 个时单行横向滚动、右缘渐隐提示可滑（`DictDialog.kt:120-153`）。

### 2. 点击查词正文中的链接
- 入口位置：弹窗正文区（`tv_dict`）内的超链接。代码：`ui/dict/DictDialog.kt:62-63`（设置 LinkMovementMethod 与链接色）。
- 功能说明：词典返回的 HTML 中若有链接，点击可跳转（TextView 默认浏览器行为），非纯展示文本。

### 3. 管理词典规则（词头图标）
- 入口位置：查词弹窗右上角设置图标。代码：`ui/dict/DictDialog.kt:72-74`，布局 `res/layout/dialog_dict.xml:47`（`iv_dict_manage`）。
- 功能说明：跳转「字典规则」管理页（DictRuleActivity），可新增/启用/编辑词典规则。

### 4. 空态「管理词典规则」按钮
- 入口位置：未启用任何词典规则时，弹窗中部空态提示下方的描边按钮。代码：`ui/dict/DictDialog.kt:75-86`（点击 + ghost 样式），布局 `res/layout/dialog_dict.xml:151`（`tv_empty_manage`），空态判定 `DictDialog.kt:87-92`。
- 功能说明：空态文案「尚未启用任何词典规则…」，点击同样跳转 DictRuleActivity。

---

## 二、字典规则管理页（DictRuleActivity）

**页面入口**：
- 「我的」页 → 「字典规则」（偏好项 `dictRuleManage`，`res/xml/pref_main.xml:30`，点击处理 `ui/main/my/MyFragment.kt:162`）；
- 查词弹窗 → 词头设置图标 / 空态按钮（见上文 3、4）。

### 5. 新建字典规则
- 入口位置：页面工具栏「＋」（`menu_add`，`res/menu/dict_rule.xml`，标题「新建」）。代码：`ui/dict/rule/DictRuleActivity.kt:153`。
- 功能说明：弹出 DictRuleEditDialog 空白新建态，保存后插入数据库。

### 6. 本地导入字典规则
- 入口位置：工具栏 ⋮ 菜单 → 「本地导入」（`menu_import_local`）。代码：`DictRuleActivity.kt:154-158`。
- 功能说明：调系统文件选择器（限 txt/json），读取文件文本后弹 ImportDictRuleDialog 确认导入（`DictRuleActivity.kt:64-76`）。

### 7. 网络导入字典规则
- 入口位置：工具栏 ⋮ 菜单 → 「网络导入」（`menu_import_onLine`）。代码：`DictRuleActivity.kt:160`，弹窗实现 `showImportDialog`（`:238-270`）。
- 功能说明：弹 URL 输入框（带历史 URL 下拉候选），确认后弹 ImportDictRuleDialog 拉取并确认导入；有效 URL 写入 ACache 历史（key `dictRuleUrls`）。

### 8. 二维码导入字典规则
- 入口位置：工具栏 ⋮ 菜单 → 「二维码导入」（`menu_import_qr`）。代码：`DictRuleActivity.kt:57-63,161`。
- 功能说明：启动扫码（QrCodeResult），扫得内容直接进 ImportDictRuleDialog 确认导入。

### 9. 导入默认字典规则
- 入口位置：工具栏 ⋮ 菜单 → 「导入默认规则」（`menu_import_default`）。代码：`DictRuleActivity.kt:162`，实现 `ui/dict/rule/DictRuleViewModel.kt:58-62`，数据 `app/src/main/assets/defaultData/dictRules.json`。
- 功能说明：把内置默认词典规则插入数据库（无确认弹窗，直接执行）。

### 10. 字典规则帮助
- 入口位置：工具栏 ⋮ 菜单 → 「帮助」（`menu_help`）。代码：`DictRuleActivity.kt:163`，`utils/ActivityExtensions.kt:255-258`。
- 功能说明：弹出 Markdown 帮助文档弹窗（assets `web/help/md/dictRuleHelp.md`，讲解 urlRule/showRule 写法）。

### 11. 启用/禁用词典规则（行开关）
- 入口位置：规则列表行尾的 Switch。代码：`ui/dict/rule/DictRuleAdapter.kt:146-153`，布局 `res/layout/item_dict_rule.xml:43`。
- 功能说明：切换该词典规则的 enabled，只有已启用词典出现在查词弹窗 Tab 中；列表按 diff 增量刷新。

### 12. 勾选词典规则（多选）
- 入口位置：规则行首复选框。代码：`DictRuleAdapter.kt:154-163`，布局 `item_dict_rule.xml:15`。
- 功能说明：勾选/取消勾选进入多选态，底部选择条显示「全选（已选/总数）」。

### 13. 编辑词典规则（行图标）
- 入口位置：规则行的编辑图标。代码：`DictRuleAdapter.kt:164-168`，回调 `DictRuleActivity.kt:222-224`。
- 功能说明：打开 DictRuleEditDialog 编辑态（按名称加载）。

### 14. 删除词典规则（行图标）
- 入口位置：规则行的删除图标。代码：`DictRuleAdapter.kt:169-173`，回调确认框 `DictRuleActivity.kt:212-220`。
- 功能说明：弹「是否确认删除？」确认框，确认后从数据库删除该规则。

### 15. 拖动排序词典规则
- 入口位置：规则列表长按行拖动。代码：`DictRuleActivity.kt:113-122`（ItemTouchCallback，isCanDrag=true），交换逻辑 `DictRuleAdapter.kt:177-196`，落库 `onClearView`（`:200-208`）与 `DictRuleViewModel.kt:34-42`（同序号时整体重编号）。
- 功能说明：拖动交换两行 sortNumber 决定查词 Tab 顺序；松手后写库。注意：本页拖动需要避开侧滑选择热区（左缘 16~50dp 区域用于滑动选择）。

### 16. 侧滑批量选择
- 入口位置：列表行左侧边缘按住侧向滑动（滑动区 16×50dp）。代码：`DictRuleActivity.kt:115-119`（DragSelectTouchHelper，页面打开即激活滑动选择）、回调 `DictRuleAdapter.kt:210-232`。
- 功能说明：沿列表滑动连续勾选/反勾选经过的规则（ToggleAndReverse 模式），无需逐个点复选框。

### 17. 全选/取消全选
- 入口位置：底部选择条左侧复选框按钮。代码：共享组件 `ui/widget/SelectActionBar.kt:51-56`，页面回调 `DictRuleActivity.kt:196-202`，文案切换 `SelectActionBar.kt:99-114`。
- 功能说明：全选当前列表或取消全选，按钮文字随状态在「全选（n/m）」「取消全选（n/m）」间切换。

### 18. 反选
- 入口位置：底部选择条「反选」按钮。代码：`SelectActionBar.kt:57`，回调 `DictRuleActivity.kt:204-206`，实现 `DictRuleAdapter.kt:94-104`。
- 功能说明：把当前勾选状态取反。

### 19. 删除所选
- 入口位置：底部选择条主按钮（文字固定「删除」）。代码：`DictRuleActivity.kt:126,192-194`。
- 功能说明：删除全部勾选的词典规则（本页主按钮删除**无**二次确认弹窗，与单行删除有确认不同）。

### 20. 启用所选
- 入口位置：底部选择条 ⋮ 菜单 → 「启用所选」（`menu_enable_selection`，`res/menu/dict_rule_sel.xml`）。代码：`DictRuleActivity.kt:168-172`，实现 `DictRuleViewModel.kt:44-49`。
- 功能说明：批量把所选规则置为 enabled。

### 21. 禁用所选
- 入口位置：底部选择条 ⋮ 菜单 → 「禁用所选」（`menu_disable_selection`）。代码：`DictRuleActivity.kt:174-176`，实现 `DictRuleViewModel.kt:51-56`。
- 功能说明：批量把所选规则置为 disabled。

### 22. 导出所选
- 入口位置：底部选择条 ⋮ 菜单 → 「导出所选」（`menu_export_selection`）。代码：`DictRuleActivity.kt:178-187`，导出完成回调 `:77-95`。
- 功能说明：把所选规则序列化 JSON，经系统文件选择器导出（默认文件名 exportDictRule.json）；导出后弹「导出成功」框，网络位置时附直链上传摘要，点确定复制路径到剪贴板。

---

## 三、字典规则编辑弹窗（DictRuleEditDialog）

**页面入口**：DictRuleActivity 工具栏「＋」（新建态）或规则行编辑图标（编辑态）。

表单三个输入框：名称（主键）、URL 规则（urlRule，支持 {{key}} 等查询参数）、显示规则（showRule，JSoup/JSON 提取规则）；输入框无附加按钮。

### 23. 保存字典规则
- 入口位置：弹窗工具栏「保存」（`menu_save`，`res/menu/dict_rule_edit.xml`）。代码：`ui/dict/rule/DictRuleEditDialog.kt:48-50`，落库 `:87-97`（先删旧记录再插入，支持改名）。
- 功能说明：把表单内容存入数据库并关闭弹窗。**无名称为空/重复校验**（见 notes）。

### 24. 拷贝字典规则
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「拷贝规则」（`menu_copy_rule`）。代码：`DictRuleEditDialog.kt:51`，实现 `:99-101`。
- 功能说明：把当前表单序列化 JSON 复制到剪贴板。

### 25. 粘贴字典规则
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「粘贴规则」（`menu_paste_rule`）。代码：`DictRuleEditDialog.kt:52-54`，实现 `:103-116`。
- 功能说明：从剪贴板读 JSON 反序列化为 DictRule 并填入表单；剪贴板为空提示「剪贴板没有内容」，格式错提示「格式不对」。

---

## 四、TXT 目录规则管理页（TxtTocRuleActivity）

**页面入口**：「我的」页 → 「TXT 目录规则」（偏好项 `txtTocRuleManage`，`res/xml/pref_main.xml:16`，点击处理 `ui/main/my/MyFragment.kt:163`）。

### 26. 添加 TXT 目录规则
- 入口位置：页面工具栏「＋」（`menu_add`，`res/menu/txt_toc_rule.xml`，标题「添加」）。代码：`ui/book/toc/rule/TxtTocRuleActivity.kt:143`。
- 功能说明：弹出 TxtTocRuleEditDialog 空白新建态。

### 27. 本地导入 TXT 目录规则
- 入口位置：工具栏 ⋮ 菜单 → 「本地导入」（`menu_import_local`）。代码：`TxtTocRuleActivity.kt:144-148`。
- 功能说明：文件选择器（限 txt/json）读文本后弹 ImportTxtTocRuleDialog 确认导入（`:63-73`）。

### 28. 网络导入 TXT 目录规则
- 入口位置：工具栏 ⋮ 菜单 → 「网络导入」（`menu_import_onLine`）。代码：`TxtTocRuleActivity.kt:149`，弹窗 `showImportDialog`（`:220-255`）。
- 功能说明：URL 输入框（历史记录 + 预置默认 URL `https://gitee.com/fisher52/YueDuJson/raw/master/myTxtChapterRule.json`），确认后弹 ImportTxtTocRuleDialog 导入。

### 29. 二维码导入 TXT 目录规则
- 入口位置：工具栏 ⋮ 菜单 → 「二维码导入」（`menu_import_qr`）。代码：`TxtTocRuleActivity.kt:58-62,150`。
- 功能说明：扫码后内容进 ImportTxtTocRuleDialog 确认导入。

### 30. 导入默认 TXT 目录规则
- 入口位置：工具栏 ⋮ 菜单 → 「导入默认规则」（`menu_import_default`）。代码：`TxtTocRuleActivity.kt:151`，实现 `ui/book/toc/rule/TxtTocRuleViewModel.kt:30-34`，数据 `assets/defaultData/txtTocRule.json`。
- 功能说明：把内置默认 TXT 目录规则插入数据库。

### 31. TXT 目录规则帮助
- 入口位置：工具栏 ⋮ 菜单 → 「帮助」（`menu_help`）。代码：`TxtTocRuleActivity.kt:152`。
- 功能说明：弹 Markdown 帮助弹窗（assets `web/help/md/txtTocRuleHelp.md`，讲解章节正则写法）。

### 32. 启用/禁用 TXT 目录规则（行开关）
- 入口位置：规则列表行尾 Switch。代码：`ui/book/toc/rule/TxtTocRuleAdapter.kt:125-132`，布局 `res/layout/item_txt_toc_rule.xml:29`。
- 功能说明：切换规则 enable；被禁用的规则不参与 TXT 章节名识别。

### 33. 勾选 TXT 目录规则（多选）
- 入口位置：规则行首复选框。代码：`TxtTocRuleAdapter.kt:113-124`，布局 `item_txt_toc_rule.xml:15`。
- 功能说明：勾选进入多选态，底部选择条计数联动。

### 34. 编辑 TXT 目录规则（行图标）
- 入口位置：规则行的编辑图标。代码：`TxtTocRuleAdapter.kt:133-137`，回调 `TxtTocRuleActivity.kt:167-169`。
- 功能说明：打开 TxtTocRuleEditDialog 编辑态（按 id 加载）。

### 35. TXT 目录规则置顶
- 入口位置：规则行 ⋮ 图标 → 弹出菜单「置顶」（`menu_top`，`res/menu/txt_toc_rule_item.xml`）。代码：菜单弹出 `TxtTocRuleAdapter.kt:138-140,147-166`，处理 `:156`，实现 `TxtTocRuleViewModel.kt:36-44`。
- 功能说明：把该规则 serialNumber 排到所有规则之前。

### 36. TXT 目录规则置底
- 入口位置：规则行 ⋮ 图标 → 弹出菜单「置底」（`menu_bottom`）。代码：`TxtTocRuleAdapter.kt:157`，实现 `TxtTocRuleViewModel.kt:46-54`。
- 功能说明：把该规则 serialNumber 排到所有规则之后。

### 37. 删除 TXT 目录规则（行菜单）
- 入口位置：规则行 ⋮ 图标 → 弹出菜单「删除」（`menu_del`）。代码：`TxtTocRuleAdapter.kt:158-161`，确认框 `TxtTocRuleActivity.kt:157-165`。
- 功能说明：弹「是否确认删除？」确认后删除该规则。

### 38. 拖动排序 TXT 目录规则
- 入口位置：列表长按行拖动。代码：`TxtTocRuleActivity.kt:110-112`（ItemTouchCallback，isCanDrag=true），交换 `TxtTocRuleAdapter.kt:188-207`，落库 `:211-219`。
- 功能说明：拖动交换 serialNumber 决定规则匹配优先级（靠前者先匹配），松手写库。

### 39. 侧滑批量选择
- 入口位置：列表行左缘按住侧滑（16×50dp 热区）。代码：`TxtTocRuleActivity.kt:105-108`，回调 `TxtTocRuleAdapter.kt:221-243`。
- 功能说明：滑动连续勾选/反勾选（页面打开即激活滑动选择）。

### 40. 全选/取消全选
- 入口位置：底部选择条左侧复选框按钮。代码：`SelectActionBar.kt:51-56`，回调 `TxtTocRuleActivity.kt:179-185`。
- 功能说明：全选/取消全选，文案随状态切换。

### 41. 反选
- 入口位置：底部选择条「反选」按钮。代码：`SelectActionBar.kt:57`，回调 `TxtTocRuleActivity.kt:175-177`，实现 `TxtTocRuleAdapter.kt:176-186`。
- 功能说明：当前勾选状态取反。

### 42. 删除所选
- 入口位置：底部选择条主按钮「删除」。代码：`TxtTocRuleActivity.kt:116,171-173`，确认框 `delSourceDialog`（`:212-217`）。
- 功能说明：确认后批量删除所选规则（本页主按钮删除**有**确认弹窗，与字典规则页不同）。

### 43. 启用所选
- 入口位置：底部选择条 ⋮ 菜单 → 「启用所选」（`res/menu/txt_toc_rule_sel.xml`）。代码：`TxtTocRuleActivity.kt:259`，实现 `TxtTocRuleViewModel.kt:66-71`。
- 功能说明：批量把所选规则置为 enable。

### 44. 禁用所选
- 入口位置：底部选择条 ⋮ 菜单 → 「禁用所选」。代码：`TxtTocRuleActivity.kt:260`，实现 `TxtTocRuleViewModel.kt:73-78`。
- 功能说明：批量把所选规则置为禁用。

### 45. 导出所选
- 入口位置：底部选择条 ⋮ 菜单 → 「导出所选」。代码：`TxtTocRuleActivity.kt:261-270`，完成回调 `:74-92`。
- 功能说明：所选规则序列化 JSON 导出（默认文件名 exportTxtTocRule.json），成功后可复制路径。

---

## 五、TXT 目录规则编辑弹窗（TxtTocRuleEditDialog）

**页面入口**：TxtTocRuleActivity「添加/编辑」、TxtTocRuleDialog 工具栏「添加」/行编辑图标/空态按钮。

表单三个输入框：名称、规则（章节标题正则，多行模式）、示例；输入框无附加按钮。

### 46. 保存 TXT 目录规则
- 入口位置：弹窗工具栏「保存」（`menu_save`，`res/menu/txt_toc_rule_edit.xml`）。代码：`ui/book/toc/rule/TxtTocRuleEditDialog.kt:59-65`，校验 `checkValid`（`:74-88`），落库 `TxtTocRuleViewModel.kt:12-16`。
- 功能说明：保存前校验名称非空（「名称不能为空」toast）、正则可编译（错误写日志并阻止保存），通过后存库关弹窗。

### 47. 拷贝 TXT 目录规则
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「拷贝规则」（`menu_copy_rule`）。代码：`TxtTocRuleEditDialog.kt:66`。
- 功能说明：当前表单序列化 JSON 复制到剪贴板。

### 48. 粘贴 TXT 目录规则
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「粘贴规则」（`menu_paste_rule`）。代码：`TxtTocRuleEditDialog.kt:67-69`，实现 `:122-136`。
- 功能说明：从剪贴板反序列化 TxtTocRule 填表；为空/格式错 toast 对应提示。

---

## 六、TXT 目录规则选择弹窗（TxtTocRuleDialog）

**页面入口**（仅本地 TXT 书可见，联网书隐藏整个菜单组）：
- 阅读界面菜单 → 「TXT 目录规则」（`menu_toc_regex`，`res/menu/book_read.xml:30`；组可见性 `ui/book/read/ReadBookActivity.kt:429`，点击 `:570-572`）；
- 目录页（TocActivity）菜单 → 「TXT 目录规则」（`res/menu/book_toc.xml:18`；组可见性 `ui/book/toc/TocActivity.kt:67,137`，点击 `:150-153`）。

弹窗打开时按当前书的 tocUrl（规则串）反查并预选中对应规则（`TxtTocRuleDialog.kt:100,191-203`）。

### 49. 点选规则（单选）
- 入口位置：弹窗列表行的名称单选钮。代码：`TxtTocRuleDialog.kt:365-371`（内部 TocRegexAdapter），布局 `res/layout/item_toc_regex.xml:17`。
- 功能说明：单选某条规则，底栏提示行即时变为「将使用：<规则名>」（未选时「未选择规则」）；禁用行名称降色。选中规则被删/更名时自动按规则串回填或清空（`:167-179`）。

### 50. 确定应用所选规则
- 入口位置：弹窗底栏右侧「确定」。代码：`TxtTocRuleDialog.kt:118-127`，回调接口 `:423-425`。
- 功能说明：把所选规则的识别正则回调给阅读页/目录页使用（重排本书目录）；未选中时点击无动作（有意 no-op，靠提示行防呆）。

### 51. 取消关闭弹窗
- 入口位置：弹窗底栏「取消」。代码：`TxtTocRuleDialog.kt:115-117`。
- 功能说明：不应用任何选择直接关闭弹窗。

### 52. 启用/禁用规则开关（弹窗内）
- 入口位置：弹窗列表行尾 Switch。代码：`TxtTocRuleDialog.kt:372-379`。
- 功能说明：与管理页行开关同效，直接改库，列表即时降色刷新。

### 53. 编辑规则（弹窗内）
- 入口位置：弹窗列表行编辑图标。代码：`TxtTocRuleDialog.kt:380-382`。
- 功能说明：打开 TxtTocRuleEditDialog 编辑态，保存后弹窗列表自动刷新。

### 54. 删除规则（弹窗内）
- 入口位置：弹窗列表行删除图标。代码：`TxtTocRuleDialog.kt:383-393`。
- 功能说明：弹确认框后删除该规则；若删的是当前选中规则，选中态与底栏提示自动回退（`:167-179`）。

### 55. 拖动排序（弹窗内）
- 入口位置：弹窗列表长按行拖动。代码：`TxtTocRuleDialog.kt:112-114`（ItemTouchCallback），重排落库 `:399-420`（整体按新顺序重编号）。
- 功能说明：调整规则匹配优先级，松手即写库；本弹窗**没有**侧滑批量选择（未挂 DragSelectTouchHelper）。

### 56. 空态「添加规则」按钮
- 入口位置：规则列表为空时弹窗中部的描边 ghost 按钮。代码：`TxtTocRuleDialog.kt:131-138`，布局 `res/layout/dialog_toc_regex.xml:55`（`btn_rule_add`）。
- 功能说明：与工具栏「添加」同入口，打开 TxtTocRuleEditDialog 新建态。

### 57. 添加规则（弹窗工具栏）
- 入口位置：弹窗工具栏「＋」（弹窗复用 `res/menu/txt_toc_rule.xml`）。代码：`TxtTocRuleDialog.kt:102,205-207`。
- 功能说明：打开 TxtTocRuleEditDialog 新建态。

### 58. 本地导入（弹窗工具栏）
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「本地导入」。代码：`TxtTocRuleDialog.kt:208-212`。
- 功能说明：与管理页本地导入同效，文件内容进 ImportTxtTocRuleDialog。

### 59. 网络导入（弹窗工具栏）
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「网络导入」。代码：`TxtTocRuleDialog.kt:213`，弹窗 `:226-261`。
- 功能说明：URL 输入（含默认 URL 与历史记录）后进 ImportTxtTocRuleDialog。

### 60. 二维码导入（弹窗工具栏）
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「二维码导入」。代码：`TxtTocRuleDialog.kt:74-78,214`。
- 功能说明：扫码结果进 ImportTxtTocRuleDialog。

### 61. 导入默认规则（弹窗工具栏）
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「导入默认规则」。代码：`TxtTocRuleDialog.kt:215`。
- 功能说明：插入 assets 内置默认 TXT 目录规则。

### 62. 帮助（弹窗工具栏）
- 入口位置：弹窗工具栏 ⋮ 菜单 → 「帮助」。代码：`TxtTocRuleDialog.kt:216`。
- 功能说明：打开 txtTocRuleHelp 帮助弹窗。

---

## 疑点与备注（notes）

1. **菜单入口重复**：TxtTocRuleDialog 与 TxtTocRuleActivity 共用同一菜单资源 `R.menu.txt_toc_rule`，6 个菜单项在两处各实现一遍处理（`TxtTocRuleDialog.kt:205-219` vs `TxtTocRuleActivity.kt:141-155`），属同功能多入口而非死代码。
2. **疑似缺陷（待确认）**：DictRuleEditDialog 保存**不校验**名称为空/重复（`DictRuleEditDialog.kt:87-97` 直接删旧插新），而 TXT 目录规则编辑有 `checkValid`（`TxtTocRuleEditDialog.kt:74-88`）；名称是主键，空名可入库成空串规则。
3. **删除确认不对称**：字典规则页「删除所选」主按钮无二次确认（`DictRuleActivity.kt:192-194` 直删），TXT 目录规则页同按钮有确认框（`TxtTocRuleActivity.kt:212-217`），实测时留意误删风险。
4. **边界重叠**：导入确认弹窗 `ImportDictRuleDialog` / `ImportTxtTocRuleDialog` 位于 `ui/association` 包（属「导入/关联」区域），本区域只覆盖拉起入口；其内部的全选/取消/确定导入按钮归该区域梳理。
5. **共享组件**：底部选择条 SelectActionBar（`ui/widget/SelectActionBar.kt`）为书源管理、替换规则等多页共用，本区域仅记录其在字典规则页/TXT 目录规则页的行为。
6. **入口可见性**：阅读页与目录页的「TXT 目录规则」菜单项仅在**本地 TXT 书**时可见（`ReadBookActivity.kt:429`、`TocActivity.kt:67,133,137` 按 `isLocalTxt` 控制），实测需先打开本地 TXT 书，否则菜单组隐藏。
7. **有意 no-op**：TxtTocRuleDialog 未选规则时点「确定」无动作（`TxtTocRuleDialog.kt:118-127` 按名匹配不到即不回调），底栏「未选择规则」提示行即为解释该行为的防呆设计。
8. **隐蔽交互（待确认可测性）**：网络导入对话框中 URL 历史记录的删除经输入框 `setFilterValues(delCallBack)` 触发（`DictRuleActivity.kt:250-253`、`TxtTocRuleActivity.kt:237-240`、`TxtTocRuleDialog.kt:243-246`），触发手势依赖输入框下拉组件实现，实测时需确认具体操作方式。
9. **滑动选择默认开启**：字典规则页与 TXT 目录规则页打开即处于滑动选择激活态（`DictRuleActivity.kt:119`、`TxtTocRuleActivity.kt:108` 调 `activeSlideSelect()`），长按拖动排序需避开列表左缘 16~50dp 侧滑热区，实测两者可能互相干扰。
10. **纯展示元素（无交互，不计功能点）**：字典规则行的「内置」徽标 `tv_badge_builtin`（`item_dict_rule.xml:25`）、查词弹窗词头「已选词」标签（`dialog_dict.xml`，string `selected_word`）、TXT 目录规则弹窗底栏提示行 `tv_ok_hint`。

---

## 实测环境备注

- 本地 TXT 书可用于验证「TXT 目录规则」入口（阅读页菜单、目录页菜单）与规则选择弹窗。
- 查词弹窗需至少启用一条词典规则才有 Tab；验证空态时先在字典规则页禁用全部规则。
- 导入默认规则后内置词典/目录规则来自 `app/src/main/assets/defaultData/dictRules.json` 与 `txtTocRule.json`。
