# G29 实测报告：Web 前端与对外接口（功能点 39-82）

- 测试员：实测员-G29
- 日期：2026-11-17 晚 ~ 2026-11-18（会话含一次模拟器崩溃恢复，见「会话事件」）
- 设备：emulator-5554（AVD test_api35，Android 15 / API 35），应用包名 `io.legado.app.classic`
- 参照清单：`docs/功能点梳理/14-Web服务与对外接口.md`（编号 39-82，共 40 项）
- 方法：android-emulator MCP 工具 + adb（模拟器内 Chrome 访问 Web 前端、CDP 远程调试辅助取证）；PC 端 curl（经 adb forward tcp:1122/1123）打 HTTP 数据接口；手写 Python WebSocket 客户端（`C:\Users\zwj\AppData\Local\Temp\g29_ws.py`）测 WS；自建最小 helper APK（`io.legado.g29prov`，测试后已卸载）经广播触发 ContentProvider insert/delete；mock 书源服务（PC :8080）供搜索/正文/封面链路。
- 截图目录：`docs/功能测试报告/screenshots/G29/`

## 会话事件（影响如实记录）

1. **模拟器崩溃**：2026-11-17 21:33 之后模拟器进程消失（宿主机无 qemu 进程、5554 端口无监听），与本应用无因果关系（当时刚执行 `am stopservice`/`input keyevent`）。重启 AVD `test_api35` 后应用数据完整（书架 5 本书均在），但 **Web 服务开关未随进程启动自动拉起**，需在「我的」页重新打开开关（WebService ServiceRecord 与 1122/1123 监听随即恢复）。该行为已作为观察记入 G29-14 同段（快捷方式注册在 Provider.onCreate 重建，而 WebService 无开机/启动自启）。
2. **G26 遗留弹窗**：应用冷启动偶发触发 G26 组遗留书源的「自动换源→输入验证码→跳转确认」循环（截图 `17b-81-快捷方式启动验证码弹窗.png`），按输入 abc→确定→跳转确认→确认走完后消失，不影响后续测试。
3. 测试期间对「书架快捷方式」与「最后阅读」的首次点击曾受 1、2 干扰，已通过重测排除（见 #80/#81 结论）。

## 一、功能点逐项结论（39-52 Web 前端）

浏览器为模拟器内 Chrome（1080x2400），浅色轮在系统浅色下完成，深色轮见第三节。

| # | 功能 | 结论 | 证据 |
|---|------|------|------|
| 39 | Web 导航页 | ✅ 可用。三个入口（书架 `vue/index.html`、书源 `#/bookSource`、传书 `uploadBook/`）与 Menu 外链齐全；但页面为固定深色森林插画风格，浅色模式下仍是深色调（→ G29-05） | 01/01b/02/24 |
| 40 | Web 书架页浏览与续读 | ✅ 展示书架（封面/书名/进度/最新章）、最近阅读块、「已连接 http://10.0.2.15:1122/」状态；点「阅读」续读上次章节成功。问题：首次加载白屏数秒（→ G29-07）；「最近阅读」仍显示已删除的书「网测之书」（→ G29-16） | 03/03b/17 |
| 41 | Web 搜索书籍并自动入库 | ✅ 搜索框发起，WS /searchBook 返回 mock 源结果并展示，可继续走放入书架流程 | 08 |
| 42 | Web 书架页删除书籍 | ❌ **书架页无任何删除书籍入口**（长按列表项、条目按钮均无删除项）；POST /deleteBook 接口存在（#57 已 curl 验证）但前端无 UI 触达（→ G29-01，功能缺陷） | 03b |
| 43 | Web 基本设定（后端地址） | ✅ 弹窗可开、输入后保存，页面按新后端地址请求 | 10 |
| 44 | Web 阅读页 | ✅ 正文渲染、上一/下一章、目录入口、进度保存（/saveBookProgress 实际调用，App 端书架进度同步变化） | 04/05/06 |
| 45 | Web 阅读界面设置 | ✅ 设置面板（字体/字号/间距/主题等）可开可调并持久化（webReadConfig）。注：「自定字体网络下载」未实测（见 notTested） | 07 |
| 46 | Web 放入书架 / 修改书籍 | ✅ 搜索结果进入阅读后出现「放入书架？」确认弹窗，确认后书籍入架 | 09 |
| 47 | Web 书源管理页 | ⚠️ 列表/Tab 可用；但右侧功能区（启用开关/编辑/删除按钮列）在 1080px 视口下被裁剪不可达（→ G29-02） | 11/13 |
| 48 | Web 书源编辑表单 | ⚠️ 表单字段完整可编辑保存；但进入表单即自动弹出「快捷键」说明弹窗，需手动关闭（→ G29-03） | 12 |
| 49 | Web 书源调试 | ✅ 调试入口可用，WS `${bookSource}Debug` 流式返回 mock 源调试日志，完成即关连接（与 #67 同链路实测） | g29_ws2_out.txt |
| 50 | Web 订阅源管理页 | ⚠️ 手输 `#/rssSource` 可打开且标题正确，但无任何导航入口（隐藏页面），且 GET /getRssSources 无注册路由、页面无数据（→ G29-04，必要性存疑） | 14 |
| 51 | Web 传书（WiFi 传输） | ✅ 上传 TXT 成功入库（相机权限弹窗→系统选择器→上传对勾全流程走通）；但文件选择控件超出视口、无 accept 格式过滤（→ G29-06、G29-12）；拖拽上传未测（见 notTested） | 15~15g |
| 52 | Web 帮助文档 | ⚠️ 带 hash（如 `#/appHelp`）渲染正常；**无 hash 访问 `/help/` 为整页空白、无任何导航提示**（→ G29-11） | 16/16b |

## 二、HTTP 数据接口（53-65，PC curl 经 adb forward tcp:1122）

令牌为空状态下全部可达；测试数据（g29 系列书源/规则/上传书）已清理或恢复。

| # | 接口 | 结论 | 备注 |
|---|------|------|------|
| 53 | POST /saveBookSource | ✅ 单源保存成功；Git Bash 直接 `-d` 内嵌中文会 GBK 乱码，`--data-binary @utf8文件` 后中文正确入库（环境注意事项，非应用缺陷） | g29src 入库后 /getBookSources 可见 |
| 54 | POST /saveBookSources | ✅ 批量保存成功，返回成功列表 | g29srcB1/B2 |
| 55 | POST /deleteBookSources | ✅ 按数组删除成功 | 删除后 getBookSources 不再返回 |
| 56 | POST /saveBook | ✅ 保存书籍成功（#73 Provider book/insert 亦验证 author 改写可见） | |
| 57 | POST /deleteBook | ✅ 删除书籍成功（「网测之书」从书架消失） | |
| 58 | POST /saveBookProgress | ✅ 按书名+作者更新进度，App 端书架「已读」同步变化 | |
| 59 | POST /addLocalBook | ✅ multipart 上传 TXT 成功入库（`fileName`+`fileData`） | 上传书在书架可见 |
| 60 | POST /saveReadConfig | ⚠️ **整体替换语义**：POST `{"fontSize":22}` 后原配置仅剩 1 个键，Web 阅读页其余设置全丢；需 POST 完整对象。判定疑似 Bug/易用性问题（→ G29-09）；测后已恢复原值 | |
| 61 | POST /saveReplaceRule | ⚠️ 保存实际成功，但返回 `isSuccess:false, errorMsg:"未知错误,请联系开发者!"`（成功路径无 setData()，ReturnData.kt 默认错误串）→ G29-08 | ReplaceRuleController.kt:17-52 |
| 62 | POST /deleteReplaceRule | ⚠️ 同 G29-08；另：不带 id 的 JSON 静默失败（Room 按主键删），须取完整对象（含 id）再删 | |
| 63 | POST /testReplaceRule | ✅ 传 {rule,text} 返回替换后文本 | |
| 64 | GET 数据接口 10 个 | ✅ 全部可用：/getBookSource（按 url）、/getBookSources、/getBookshelf、/getChapterList（空则刷新）、/refreshToc、/getBookContent、/getReadConfig、/getReplaceRules、/cover、/image。注意：/cover 参数名是 `path`（传 `url=` 返回默认封面）；/image 需 `url=<bookUrl>&path=<图片路径>` | |
| 65 | 令牌鉴权 / CORS | ✅ 无/错令牌 401；`?token=`、`Bearer`、`authToken` Cookie 三种方式 200；`?token=` 响应 Set-Cookie 种下 authToken；OPTIONS 预检仅在令牌有效时回显 ACAO；**WS 无令牌握手直接 EOF 断开** | 18/18b（令牌对话框设置 g29test，测后已恢复为空） |

## 三、WebSocket（66-67，端口 1123）

| # | 接口 | 结论 |
|---|------|------|
| 66 | WS /searchBook | ✅ 手写客户端握手 101 + Sec-WebSocket-Accept 校验通过；发送 {"key":"网测"} 后逐条收到搜索结果（mock 源），随后收到 close("Search finish")；期间 ping(9) 帧按 pong(10) 应答正常。无令牌时握手被断（见 #65） |
| 67 | WS /bookSourceDebug | ✅ 发送 {"tag":"<源地址>","key":"网测"} 后流式收到调试日志（搜索/详情/目录/正文状态），调试结束连接关闭 |

## 四、ContentProvider（68-79，authority io.legado.app.classic.readerProvider）

`content` CLI 的 `--bind col:s:VALUE` 对含冒号的 JSON 必然报 "Binding not well formed"（CLI 无限制 split），insert 无法经 CLI 测试；故 insert/delete 由最小 helper APK（io.legado.g29prov，持有 READER 权限，广播触发 ContentResolver）实测，query 由 `adb root` 后 `content query` 实测。

| # | 操作 | 结论 |
|---|------|------|
| 68 | bookSource/insert | ✅ ContentValues "json" 传单源 JSON 保存成功（query 可查到） |
| 69 | bookSources/insert | ✅ 数组 JSON 批量保存成功 |
| 70 | bookSources/delete | ✅ selection 传书源**数组** JSON 删除成功；单对象 JSON 静默失败（符合 deleteSources 数组约定，注意使用方式） |
| 71 | bookSource/query | ✅ `?url=` 返回指定书源 JSON 单行 |
| 72 | bookSources/query | ✅ 返回全部书源 JSON |
| 73 | book/insert | ✅ Book JSON 保存成功（实测改写 author 后书架可见变化） |
| 74 | books/query | ✅ 返回书架全部书籍 JSON（按 bookshelfSort） |
| 75 | book/refreshToc/query | ✅ `?url=` 触发目录刷新并入库（mock 源 2 章同步） |
| 76 | book/chapter/query | ✅ 返回章节列表 JSON |
| 77 | book/content/query | ✅ `?url=&index=` 返回正文（含净化处理） |
| 78 | book/cover/query | ⚠️ 返回的 JSON 是 Bitmap 原生对象被 `toString` 的产物（`mNativePtr...` 字段），外部 App 无法还原位图，实际不可用（→ G29-10） |
| 79 | 动态快捷方式注册 | ✅ `dumpsys shortcut` 显示三条 DynIc-rStr（最后阅读/朗读/书架），进程启动后重建 |

## 五、桌面快捷方式（80-82）

| # | 功能 | 结论 | 证据 |
|---|------|------|------|
| 80 | 快捷方式：书架 | ⚠️ 长按图标菜单显示三条快捷方式清晰（19/19b）；点「书架」启动 MainActivity，但 **App 已在前台（停留「我的」tab）时点击不切换到书架 tab**（截图 20 显示落点仍是「我的」页）；intent 无 tab 参数（ShortCuts.kt:20-29）→ G29-14。冷启动时落在默认书架 tab，可达 | 19/19b/20 |
| 81 | 快捷方式：最后阅读 | ✅ 重测（最后阅读书设为书架现有本地书后）：HOME→长按→点「最后阅读」直达 ReadBookActivity，topResumedActivity=`.../ui.book.read.ReadBookActivity`，正文正确（21）。注意：当最后阅读的书已被删除时，ReadBookActivity 启动后静默 onDestroy（logcat onStart→onResume→onPause→onDestroy，无任何用户提示）→ G29-15 | 20b/21/17b |
| 82 | 快捷方式：朗读 | ✅ 流程可用：HOME→长按→点「朗读」→ SharedReceiverActivity（onCreate→readAloud→onDestroy）→ HttpReadAloudService 以 act=play 前台运行（dumpsys ServiceRecord），朗读对象为最后阅读书章节（logcat「朗读文本：第1章(1)」），阅读页被拉回前台（22）。**实际语音播放效果无法在模拟器客观验证**（内置 TTS 下载报 err 502，服务以无声音频代替），声音部分记入 notTested | 22 + logcat |

## 六、主题矩阵（浅色 + 深色）

- App 本体：「主题模式=跟随系统」下 `adb shell cmd uimode night yes` → 应用即时变深色（23）；恢复 night no 后回浅色。
- Web 前端（模拟器 Chrome，同一会话两轮访问）：
  - **浅色轮**：全部页面在系统浅色下完成（01~16 系列）。
  - **深色轮**：系统深色 + App「暗色主题」下逐一复访——
    - 导航页 `/`：深色插画正常（24）；
    - 书架页 `vue/index.html`：**仍为浅色**（25c），CDP 验证 `documentElement.className=""`，`/getReadConfig` 返回 `theme:0`；
    - 将 webReadConfig.theme 置 6（模拟 Web 阅读页内选夜间主题）后刷新，书架/书源页变深色且渲染正常（27/28）；阅读页黑底灰字正常（32）；
    - 传书页 `uploadBook/`：仍浅色（29）；帮助页 `/help/`：仍浅色（30/31）。
- **结论（→ G29-13）**：Web 前端主题**不跟随 App 当日模式**。代码证据：App 侧日夜判定 `AppConfig.isNightTheme`（`help/config/AppConfig.kt:115-134`，themeMode + sysConfiguration.isNightMode）与 Web 侧判定 `isNight: e=>e.config.theme==6`（vue bundle `assets/index-*.js`）完全脱钩；`webReadConfig` 仅由 Web 端 POST /saveReadConfig 写入（`api/controller/BookController.kt:326-346`）。且四个页面体系主题行为互不一致（导航页恒深、SPA 跟 webReadConfig、传书/帮助恒浅）。
- 测试后已恢复：webReadConfig theme=0、App 主题模式=跟随系统、系统浅色。

## 七、问题列表

| ID | 功能点 | 类别 | 严重度 | 描述 | 复现步骤与证据 |
|----|--------|------|--------|------|----------------|
| G29-01 | #42 Web 书架页删除书籍 | 功能缺陷 | medium | Web 书架页无删除书籍入口，POST /deleteBook 前端不可达 | 浅色/深色两轮查看书架页列表项与长按/点击条目，均无删除操作项；对比 #57 curl 直接调 /deleteBook 可删。截图 03b。已复现 |
| G29-02 | #47 Web 书源管理页 | UI效果 | medium | 书源列表页右侧功能区（启用开关、编辑/删除）被视口裁剪，1080px 宽下不可达 | 浏览器打开 vue/index.html#/bookSource，右滑/滚动无法使右侧功能区完整进入视口。截图 11/13。已复现 |
| G29-03 | #48 Web 书源编辑表单 | 易用性 | low | 进入书源编辑表单即自动弹出「快捷键」说明弹窗，干扰编辑 | 点编辑进入表单，弹窗随即自动出现需手动关闭。截图 12。已复现 |
| G29-04 | #50 Web 订阅源管理页 | 必要性存疑 | medium | 订阅源管理页无任何导航入口（仅手输 URL 可达），且 GET /getRssSources 无注册路由，页面无数据可管理 | 手输 vue/index.html#/rssSource 打开；curl /getRssSources 返回 FileNotFoundException。截图 14。已复现 |
| G29-05 | #39 Web 导航页 | UI效果 | low | 导航页固定深色插画风格，浅色模式下仍为深色调，与浅色轮其余页面观感不一致 | 系统浅色+App浅色下打开 http://ip:port/，页面背景为深色森林插画。截图 01/02（浅色）与 24（深色）对比。已复现 |
| G29-06 | #51 Web 传书 | UI效果 | medium | 选择文件控件超出视口（页面下方不可见/不可点区域） | 打开 uploadBook/index.html，选择文件控件位于视口外，需滚动且滚动后仍部分裁剪。截图 15。已复现 |
| G29-07 | #40 Web 书架页 | 易用性 | low | 首次加载白屏数秒后才渲染书架 | 打开 vue/index.html 后白屏约 3-8s；CDP 检查 #app 内容从空到渲染。截图 03/03b。已复现 |
| G29-08 | #61/#62 saveReplaceRule/deleteReplaceRule | 功能缺陷 | medium | 保存/删除替换规则实际成功，但返回 isSuccess:false + "未知错误,请联系开发者!"，误导外部集成方判失败 | curl POST 保存/删除均生效（getReplaceRules 可见/不可见），响应体却为 {"isSuccess":false,"errorMsg":"未知错误,请联系开发者!"}。源码：ReturnData.kt 默认 errorMsg、ReplaceRuleController.kt:17-52 成功路径无 setData()。已复现 |
| G29-09 | #60 saveReadConfig | 疑似Bug | medium | 整体替换语义：POST 部分字段（如 {"fontSize":22}）会清空其余 Web 阅读配置 | curl POST {"fontSize":22} 后 GET /getReadConfig 仅剩 1-2 个键，Web 阅读页设置全部丢失；需 POST 完整对象恢复。已复现（测后已恢复） |
| G29-10 | #78 book/cover/query | 功能缺陷 | medium | Provider 封面查询返回 Bitmap.toString 的 JSON（mNativePtr 字段），外部 App 无法还原位图，实际不可用 | adb root 下 content query book/cover?path=...，返回形如 {"data":"Bitmap (mNativePtr=...)","isSuccess":true}。已复现 |
| G29-11 | #52 Web 帮助文档 | 易用性 | low | /help/ 无 hash 访问整页空白，无目录/导航提示 | 打开 http://ip:port/help/ 白屏；带 #appHelp 才渲染。截图 16（浅色）、30（深色）对比 16b/31。已复现 |
| G29-12 | #51 Web 传书 | 易用性 | low | 文件选择控件无 accept 过滤（fileTypes 仅前端 JS 校验），任意文件可选后再报错 | 选择器中可选任意类型文件（如图片/任意文档），上传后由前端校验报错。截图 15d/15e。已复现 |
| G29-13 | #39-52 Web 前端（主题跟随） | 功能缺陷 | medium | Web 前端主题不跟随 App 当日模式；且导航页恒深、传书/帮助恒浅、SPA 仅跟 webReadConfig.theme==6，行为互不一致 | 1) 系统深色+App「暗色主题」下打开书架页仍浅色（截图 25c），CDP className=""、getReadConfig.theme=0；2) 手动置 theme=6 后变深（27/28/32）；3) 传书/帮助仍浅（29/31）。代码链路：AppConfig.kt:115-134 与 BookController.kt:326-346、SPA isNight==6。已复现 |
| G29-14 | #80 快捷方式：书架 | 易用性 | low | App 已在前台时点击「书架」快捷方式不切到书架 tab（intent 无 tab 参数），停留当前 tab（实测停在「我的」页） | 停留「我的」tab → HOME → 长按图标 → 点「书架」→ 落点仍为「我的」页。截图 20。代码：ShortCuts.kt:20-29。已复现。另观察：进程重启后 Web 服务开关不会自动拉起（需手动开启） |
| G29-15 | #81 快捷方式：最后阅读 | 易用性 | low | 最后阅读的书已被删除时，点击快捷方式启动 ReadBookActivity 后静默退出，无任何提示 | 最后阅读书=已删除的「网测之书」→ 点快捷方式 → ReadBookActivity onStart→onResume→onPause→onDestroy（logcat 21:31:15-21:31:18），用户只看到闪一下回到原界面。已复现 |
| G29-16 | #40 Web 书架页（最近阅读块） | 疑似Bug | low | 书架页「最近阅读」仍显示已删除的书籍（网测之书），点击进入为空/报错 | 删除书籍后刷新 Web 书架页，「最近阅读」仍列出该书名。截图 25c 顶部。已复现 |

## 八、notTested（无法上机验证项）

1. **#82 朗读的实际语音播放效果**：模拟器内置 TTS 引擎不可用（百度 TTS 音频下载接口返回 err_no 502 "Invalid param pdt"，服务以无声音频代替），服务启动/朗读调度/前台运行已验证，但"能听到朗读声音"无法客观验证。
2. **#51 传书的拖拽上传**：模拟器 adb input 无原生跨窗口拖文件手势，仅通过文件选择器路径实测上传成功。
3. **#45 阅读设置面板的「自定字体网络下载」**：需外部字体 URL 且下载链路依赖外网资源，未构造稳定字体源验证。
4. **#65 深色轮下的 CORS 预检回归**：深色轮以页面访问为主，OPTIONS/令牌矩阵仅在浅色轮完整回归。
5. **#79 快捷方式在 launcher 重启/多用户场景下的重建**：仅验证应用进程启动后三条快捷方式存在。

## 九、环境恢复清单（已完成）

- [x] Web 访问令牌恢复为空（#65 测试后）
- [x] webReadConfig 恢复 theme=0（深色轮测试后，POST /saveReadConfig 复原）
- [x] App 主题模式恢复「跟随系统」，`cmd uimode night no` 恢复系统浅色
- [x] 测试数据：g29 系列书源/替换规则删除，「网测之书」已删（#57 实测产物），readConfig 原值恢复；书架遗留 5 本书（「不支持」为本次 #51/#59 上传实测产物，其余为历史组遗留，未动）
- [x] helper APK `io.legado.g29prov` 已卸载；/data/local/tmp 下 g29 测试文件已删除
- [x] mock 书源服务（PC :8080）已结束（进程随会话终止，端口无监听）
- [x] 应用已回到书架页（浅色）并 `android_terminate_app` 结束进程
