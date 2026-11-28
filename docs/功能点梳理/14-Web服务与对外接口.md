# 14 - Web服务与对外接口

> 梳理范围：`service/WebService.kt`、`service/WebTileService.kt`、`web/`（HttpServer / WebSocketServer / socket / utils）、`ui/book/import/remote/`、`api/`（ReaderProvider / ReturnData / ShortCuts / controller）、`res/menu/book_remote.xml`、`res/menu/servers.xml`、`res/menu/server_config.xml` 及关联 layout / web 前端资产（assets/web）。
> 用途：模拟器实测底稿，功能点按「入口分组」列出。

**本区域功能点总数：82**

---

## 一、远程书籍页（从其他设备 / WebDAV 添加远程书籍）

入口：书架页右上角 ⋮ 菜单 → 「远程书籍」（`res/menu/main_bookshelf.xml:26` menu_remote，处理在 `app/src/main/java/io/legado/app/ui/main/bookshelf/BaseBookshelfFragment.kt:103`）

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 1 | 打开远程书籍页 | 书架页 ⋮ 菜单 → 远程书籍；`AndroidManifest.xml:236`，启动逻辑 `BaseBookshelfFragment.kt:103` | 打开 `RemoteBookActivity`（`ui/book/import/remote/RemoteBookActivity.kt:37`），浏览 WebDAV 上的书籍文件 |
| 2 | 首次使用选择书籍保存位置 | 打开页面时自动弹出；`BaseImportBookActivity.kt:68-97`（setBookStorage） | 未设置过书籍保存目录时弹「选择书籍保存位置」说明框，确定后拉起 SAF 目录选择器（`localBookTreeSelect`），取消则直接退出页面 |
| 3 | WebDAV 书籍帮助自动弹出 | 打开页面时自动；`RemoteBookActivity.kt:88-90` | `LocalConfig.webDavBookHelpVersionIsLast` 不为最新时自动展示 `webDavBookHelp` 帮助文档 |
| 4 | 筛选（搜索）远程书籍 | 顶部标题栏搜索框（hint「筛选 • 远程书籍」）；`RemoteBookActivity.kt:47`、`onSearchTextChange:206`，搜索框来自 `activity_import_book.xml:14`（view_search） | 输入关键字实时过滤当前目录下的远程文件（`RemoteBookViewModel.updateCallBackFlow:180` → `screen:59`） |
| 5 | 点击「上级」返回上一目录 | 顶部路径栏右侧「上级」按钮；`activity_import_book.xml:47` tv_go_back，`RemoteBookActivity.kt:103-105`、`goBackDir:161` | 退出当前子目录并重新拉取上级目录列表；根目录时按钮置灰 |
| 6 | 系统返回键逐级返回目录 | 系统返回手势/按键；`RemoteBookActivity.kt:48-52` | 有子目录时先返回上一级，已到根目录才退出页面 |
| 7 | 刷新列表 | 页面菜单 → 「刷新」；`res/menu/book_remote.xml:8`，`RemoteBookActivity.kt:115` | 重新请求当前目录的远程文件列表（`upPath:170`） |
| 8 | 名称排序 | 页面菜单 → 排序 → 「名称排序」；`book_remote.xml:24`，`RemoteBookActivity.kt:119-123` | 按文件名排序（字母数字混合比较，目录优先）；重复点击切换升/降序（`sortCheck:93`） |
| 9 | 更新时间排序 | 页面菜单 → 排序 → 「更新时间排序」；`book_remote.xml:31`（sort_by_lastUpdateTime），`RemoteBookActivity.kt:124-128` | 按最后修改时间排序（RemoteBookSort.Default，`RemoteBookViewModel.kt:82`） |
| 10 | 打开服务器配置 | 页面菜单 → 「服务器配置」；`book_remote.xml:40`，`RemoteBookActivity.kt:116` | 弹出 ServersDialog 管理远程 WebDAV 服务器（见第二组） |
| 11 | 帮助 | 页面菜单 → 「帮助」；`book_remote.xml:46`，`RemoteBookActivity.kt:118` | 手动打开 `webDavBookHelp` 帮助文档 |
| 12 | 日志 | 页面菜单 → 「日志」；`book_remote.xml:52`，`RemoteBookActivity.kt:117` | 打开 AppLogDialog 查看应用日志（含 WebDAV 报错，`RemoteBookViewModel.kt:141`） |
| 13 | 进入文件夹 | 点击列表中的文件夹行；`RemoteBookAdapter.kt:77-80`（openDir 回调）→ `RemoteBookActivity.kt:191-194` | 进入子目录并刷新路径栏与列表 |
| 14 | 勾选/取消勾选未入库书籍 | 点击未在书架的书籍行（行首复选框仅展示状态，点击整行切换）；`RemoteBookAdapter.kt:81-88`，布局 `item_import_book.xml` cb_select | 切换选中状态并更新底部选择栏计数 |
| 15 | 已入库普通书籍点击阅读 | 点击已入库的非压缩包书籍行；`RemoteBookAdapter.kt:89-91` → `RemoteBookActivity.kt:227-231` | 直接打开该书籍进入阅读（startReadBook） |
| 16 | 已入库压缩包书籍点击阅读 | 点击已入库的压缩包书籍行；`RemoteBookActivity.kt:227-247`（startRead） | 在书籍保存目录中查找同名压缩包：找到则列出包内书籍选择阅读（`BaseImportBookActivity.onArchiveFileClick:105`，多本时弹选择框）；未找到走功能点 17 |
| 17 | 压缩包缺失时提示重新下载 | 点击已入库压缩包但本地未找到时自动弹出；`RemoteBookActivity.kt:210-225`（showRemoteBookDownloadAlert） | 弹「未能在书籍保存目录找到压缩文件，是否重新导入？」，确定后重新从 WebDAV 下载加入书架 |
| 18 | 长按已入库书籍重新放入书架 | 长按列表中已入库的书籍行；`RemoteBookAdapter.kt:95-99` → `RemoteBookActivity.kt:249-259`（addToBookShelfAgain） | 弹「是否重新加入书架？」确认框，确定后重新下载导入该书 |
| 19 | 全选 / 取消全选 | 底部选择栏「全选」复选框；`ui/widget/SelectActionBar.kt:48-52`，布局 `view_select_action_bar.xml` cb_selected_all | 勾选时选中本页全部可勾选项（排除目录与已入库书），取消时清空选择（`RemoteBookAdapter.selectAll:116`） |
| 20 | 反选 | 底部选择栏「反选」按钮；`SelectActionBar.kt:53`，`RemoteBookAdapter.revertSelection:130` | 将当前选中项反转；未选中任何项时按钮置灰 |
| 21 | 放入书架（批量导入） | 底部选择栏主操作按钮「放入书架」；`SelectActionBar.kt:54` → `RemoteBookActivity.kt:152-159`，实现 `RemoteBookViewModel.addToBookshelf:150` | 批量从 WebDAV 下载选中文件并导入书架，origin 标记 webDavTag + serverID；导入出错 toast 并记入日志 |
| 22 | 导入失败自动重新选择保存位置 | 批量导入遇到 SecurityException 时自动触发；`RemoteBookViewModel.kt:172-174` → `RemoteBookActivity.kt:74-80` | 观察到权限拒绝后自动拉起书籍保存目录选择器 |

> 页面顶部 `tv_path`（`activity_import_book.xml:34`）为纯展示路径；`refreshProgressBar` 为加载动画，均不算功能点。

## 二、服务器配置（ServersDialog / ServerConfigDialog）

入口：远程书籍页菜单 → 「服务器配置」（功能点 10）。

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 23 | 服务器配置列表 | 远程书籍页菜单 → 服务器配置；`ServersDialog.kt:39`（onFragmentCreated:53，toolbar 菜单 `res/menu/servers.xml`） | 全屏弹窗列出所有 Server 记录（appDb.serverDao.observeAll），底部默认/取消/确定三按钮 |
| 24 | 新建服务器配置 | 弹窗工具栏「新建」按钮；`res/menu/servers.xml:6`（menu_add），`ServersDialog.kt:99-104` | 打开空白的 ServerConfigDialog |
| 25 | 切换选中的远程服务器 | 点击列表项的单选按钮（rb_server）；`ServersDialog.kt:122-127`，布局 `item_server_select.xml` | 记录选中 serverId，配合「确定」生效 |
| 26 | 编辑服务器配置 | 列表项行内「编辑」图标；`ServersDialog.kt:128-132`，`item_server_select.xml` iv_edit | 打开对应 serverId 的 ServerConfigDialog |
| 27 | 删除服务器配置 | 列表项行内「删除」图标；`ServersDialog.kt:133-144`，`ServersViewModel.delete:11` | 弹「是否确认删除？」确认框，确定后从数据库删除该服务器 |
| 28 | 恢复默认 WebDAV | 弹窗底部左下角「默认」按钮；`ServersDialog.kt:71-74`（tv_footer_left） | 将 `AppConfig.remoteServerId` 重置为 DEFAULT_WEBDAV_ID 并关闭弹窗（远程书籍页改用 AppWebDav 默认书库） |
| 29 | 取消 | 弹窗底部「取消」按钮；`ServersDialog.kt:76-78` | 直接关闭弹窗，不修改 remoteServerId |
| 30 | 确定（保存选择） | 弹窗底部「确定」按钮；`ServersDialog.kt:80-83` | 将单选选中的 serverId 写入 `AppConfig.remoteServerId`（仅远程书籍页消费，`RemoteBookViewModel.kt:113`），关闭弹窗并刷新列表 |
| 31 | 输入服务器名称 | ServerConfigDialog 名称输入框（et_name，hint「名称」）；`dialog_webdav_server.xml`，读取 `ServerConfigDialog.kt:78` | 保存到 Server.name |
| 32 | 选择服务器类型 | ServerConfigDialog 的 TYPE Spinner（sp_type）；`ServerConfigDialog.kt:80-84`，数组 `res/values/arrays.xml:4` | 当前仅有「WEBDAV」一项，UI 上可点但无其他可选值（待确认是否预留扩展） |
| 33 | 填写 url / username / password | ServerConfigDialog 动态生成的三行输入框；`ServerConfigDialog.kt:38-43`（webDavServerUi）、`upWebDavServerUi:90`，password 行为密文（`:117`） | 三项 JSON 序列化存入 Server.config（`getWebDavConfig:150`） |
| 34 | 保存服务器配置 | 弹窗工具栏「保存」按钮；`res/menu/server_config.xml:6`（menu_save），`ServerConfigDialog.kt:66-76` | `ServerConfigViewModel.save:32`（先删旧记录再插入），保存成功后关闭弹窗；失败 toast「保存出错」 |

## 三、Web 服务本体（前台服务 / 通知栏 / 快捷磁贴）

服务启动入口在「我的」页 Web 服务开关（`res/xml/pref_main.xml:48`，`MyFragment.kt:146-152`），属其他区域；本组列服务自身可交互点。

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 35 | 通知栏点击复制服务地址 | 下拉通知栏点击 Web 服务通知正文；`WebService.kt:215-217`（contentIntent → "copyHostAddress"），处理 `:125` | 把当前服务地址（http://ip:port，`values/non_translat.xml:9` http_ip）复制到剪贴板 |
| 36 | 通知栏「取消」停止服务 | 通知栏「取消」按钮；`WebService.kt:218-222`（IntentAction.stop → `:124` stopSelf） | 停止前台服务并关闭 HttpServer / WebSocketServer（`onDestroy:137`） |
| 37 | 网络切换自动刷新服务地址 | 系统网络变化（非手动）；`WebService.kt:93-114`（NetworkChangedListener） | 重新获取本机 IP 并更新通知内容与 hostAddress，多网卡时逐行列出（并入通知展示说明，实测需换网络验证） |
| 38 | 快速设置磁贴开关 Web 服务 | 下拉快捷设置面板点击「legado Web Service」磁贴；`WebTileService.kt:58-82`（onClick），manifest `AndroidManifest.xml:437-450` | 运行中则停止服务；未运行则启动（Android 14+ 借透明 Dialog 包装 startForeground 以满足前台服务限制 `:63-77`）；磁贴状态随 `WebService.isRun` 高亮（`onStartListening:45`、`WebService.upTile:228`） |

## 四、Web 前端页面（局域网浏览器访问，assets/web）

入口：浏览器打开 `http://<ip>:<port>/`（服务启动后通知栏显示的地址）。前端源码位于 `app/src/main/assets/web/`。

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 39 | Web 导航页 | `/`（index.html）；`assets/web/index.html:33-48` | 三个入口按钮：书架（vue/index.html）、书源（vue/index.html#/bookSource）、传书（uploadBook/index.html），另有 Menu 外链（GitHub 等） |
| 40 | Web 书架页浏览与续读 | 导航页「书架」→ vue 应用 `/` 路由；`assets/web/vue/assets/BookShelf-*.js` | 展示书架（GET /getBookshelf），显示最近阅读/已读进度，点击「阅读」续读上次章节（进入阅读页） |
| 41 | Web 搜索书籍并自动入库 | 书架页顶部搜索框「搜索书籍，在线书籍自动加入书架」；`BookShelf-*.js`（调 WS /searchBook，服务端 `web/socket/BookSearchWebSocket.kt:69`） | 多源并发搜索，逐个返回结果，搜索结束自动关闭连接；在线书籍可加入书架（"后端数据错误"/"搜索结果为空" 等提示） |
| 42 | Web 书架页删除书籍 | 书架页对书籍的删除操作；`BookShelf-*.js` / `index-*.js`（调 POST /deleteBook，服务端 `api/controller/BookController.kt:258`） | 从书架删除指定书籍（待确认：web 端删除按钮具体交互形态） |
| 43 | Web 基本设定（后端地址） | 书架页「基本设定」弹窗；`BookShelf-*.js`（"后端地址 ( 如：http://127.0.0.1:9527 或者通过内网穿透的地址)"） | 配置 Web 页面连的后端地址（localStorage），用于内网穿透等场景 |
| 44 | Web 阅读页 | 书架页点阅读进入 `/chapter` 路由；`assets/web/vue/assets/BookChapter-*.js` | 展示正文，上一章/下一章、翻到顶/底部提示、目录入口；每次进度变化调 POST /saveBookProgress（`BookController.saveBookProgress:270`） |
| 45 | Web 阅读界面设置 | 阅读页「设置」面板；`BookChapter-*.js`（GET /getReadConfig、POST /saveReadConfig，服务端 `BookController.kt:329/340`） | 字体大小/字距/行距/段距/页面宽度/翻页速度/阅读主题/正文字体（含宋体、楷书、雅黑、自定字体网络下载）等，配置存 CacheManager 的 webReadConfig |
| 46 | Web 放入书架 / 修改书籍 | 阅读页「放入书架？」确认弹窗；`BookChapter-*.js`（调 POST /saveBook，服务端 `BookController.saveBook:245`） | 将在线搜索的书籍保存到书架并同步 WebDAV 进度 |
| 47 | Web 书源管理页 | 导航页「书源」→ vue `/bookSource` 路由；`assets/web/vue/assets/index-*.js`（title「书源管理」） | 书源列表（GET /getBookSources）：启用、删除（POST /deleteBookSources）、编辑、保存（POST /saveBookSource(s)）、批量操作 |
| 48 | Web 书源编辑表单 | 书源管理页编辑/新建进入；`index-*.js`（基础/搜索/发现/正文规则字段，"保存源" 按钮） | 完整书源规则编辑（书名/作者/分类/发现/正文/图片规则等，含变量与 JS 说明文案），保存回数据库 |
| 49 | Web 书源调试 | 书源管理页「调试」；`index-*.js`（WS `${bookSource|rssSource}Debug`，服务端 `web/socket/BookSourceDebugWebSocket.kt:50-72`） | 输入搜索关键字经 WebSocket 实时返回调试日志（Debug 模块），关闭连接即取消调试 |
| 50 | Web 订阅源管理页 | 仅手输 URL `vue/index.html#/rssSource`；`index-*.js` 路由表（path:"/rssSource"） | 与书源管理共用组件，标题「订阅源管理」；**页面无可见导航入口，疑似隐藏/未完成**（待确认） |
| 51 | Web 传书（WiFi 传输） | 导航页「传书」→ `assets/web/uploadBook/index.html`（title「WiFi 传输」）；上传地址 `uploadBook/js/common.js:8`（../addLocalBook） | 网页选文件/拖拽上传书籍到手机书架（POST /addLocalBook），支持格式校验、队列与失败重传提示 |
| 52 | Web 帮助文档 | 浏览器访问 `/help/`（导航页未直接放置入口）；`assets/web/help/index.html` | 加载 md 目录（webDavHelp、jsHelp、replaceRuleHelp、webDavBookHelp 等）渲染帮助文档 |

## 五、Web 服务 HTTP 数据接口（HttpServer 路由）

所有接口在 `web/HttpServer.kt:193-223` 路由表注册，受访问令牌鉴权（见功能点 65）。响应统一为 `api/ReturnData.kt` 结构。

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 53 | POST /saveBookSource 保存书源 | `HttpServer.kt:195` → `BookSourceController.saveSource:25` | 保存单个书源，校验名称与 URL 非空 |
| 54 | POST /saveBookSources 批量保存书源 | `HttpServer.kt:196` → `BookSourceController.saveSources:42` | 批量导入书源，返回成功保存的列表 |
| 55 | POST /deleteBookSources 删除书源 | `HttpServer.kt:197` → `BookSourceController.deleteSources:71` | 按传入书源数组删除（SourceHelp.deleteBookSources） |
| 56 | POST /saveBook 保存书籍 | `HttpServer.kt:198` → `BookController.saveBook:245` | 保存书籍数据并上传 WebDAV 进度 |
| 57 | POST /deleteBook 删除书籍 | `HttpServer.kt:199` → `BookController.deleteBook:258` | 删除传入的书籍 |
| 58 | POST /saveBookProgress 保存阅读进度 | `HttpServer.kt:200` → `BookController.saveBookProgress:270` | 按书名+作者更新本地进度，并同步 WebDAV；正在阅读的同名书刷新 webBookProgress |
| 59 | POST /addLocalBook 上传本地书籍 | `HttpServer.kt:201` → `BookController.addLocalBook:302` | multipart 文件上传（fileName+fileData），存入书籍保存目录并导入书架；传书页与导入失败提示均依赖它 |
| 60 | POST /saveReadConfig 保存 Web 阅读配置 | `HttpServer.kt:202` → `BookController.saveWebReadConfig:329` | 存 CacheManager 的 webReadConfig |
| 61 | POST /saveReplaceRule 保存替换规则 | `HttpServer.kt:203` → `ReplaceRuleController.saveRule:20` | 保存替换规则，order 为 MIN_VALUE 时自动取 maxOrder+1 |
| 62 | POST /deleteReplaceRule 删除替换规则 | `HttpServer.kt:204` → `ReplaceRuleController.delete:35` | 删除传入替换规则 |
| 63 | POST /testReplaceRule 测试替换规则 | `HttpServer.kt:205` → `ReplaceRuleController.testRule:54` | 传入 {rule, text} 返回替换后的文本（支持正则超时） |
| 64 | GET 数据接口（10 个） | `HttpServer.kt:211-223` | /getBookSource（按 url）、/getBookSources（全部书源）、/getBookshelf（书架，按 bookshelfSort 排序）、/getChapterList（目录，空则触发刷新）、/refreshToc（刷新目录）、/getBookContent（正文，最多等 30s）、/cover（封面 84x112 JPEG）、/image（正文图片，width 默认 640）、/getReadConfig、/getReplaceRules；实现分别在 `BookSourceController.kt:60`、`BookController.kt:45/70/104/130/170/186`、`ReplaceRuleController.kt:12` |
| 65 | Web 访问令牌鉴权 / CORS | 设置令牌后浏览器经 `http://ip:port/?token=xxx` 打开一次种下 Cookie；`HttpServer.kt:145-182`（checkAuth/checkToken/addCommonHeaders）、`WebSocketServer.kt:13-20` | 支持 ?token=、Bearer、authToken Cookie 三种携带方式；未配置令牌则不校验；OPTIONS 预检仅在令牌有效时回显 Origin（`:41-53`）；WebSocket 握手同样校验 |

## 六、WebSocket 接口（WebSocketServer，端口 = webPort + 1）

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 66 | WS /searchBook 书籍搜索 | web 书架页搜索框发起；`WebSocketServer.kt:25-27`，实现 `web/socket/BookSearchWebSocket.kt:52-73` | 收 JSON {key} 后用 SearchModel 多源搜索，每 30s 心跳 ping，逐条推送结果，搜索完成/取消时关闭连接；非 JSON 或空 key 直接报错关闭（作用域取 AppConfig.searchScope） |
| 67 | WS /bookSourceDebug 书源调试 | web 书源管理页调试发起；`WebSocketServer.kt:22-24`，实现 `web/socket/BookSourceDebugWebSocket.kt` | 收 JSON {tag,key} 启动 Debug.startDebug，实时推送日志（过滤 10/20/30/40 状态），完成或异常时取消调试并关闭 |

## 七、对外 ContentProvider 接口（ReaderProvider）

authority：`${applicationId}.readerProvider`，exported=true，需 `${applicationId}.permission.READER` 读写权限（`AndroidManifest.xml:468-476`）。数据格式同 ReturnData（`api/ReturnData.kt`），query 经 SimpleCursor 单行返回 JSON。

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 68 | Provider: bookSource/insert 保存书源 | 外部 App `insert()`；`api/ReaderProvider.kt:40`、`:86-89` | ContentValues 键 "json" 传书源 JSON 保存 |
| 69 | Provider: bookSources/insert 批量保存书源 | 外部 App `insert()`；`ReaderProvider.kt:41`、`:91-94` | "json" 传书源数组批量保存 |
| 70 | Provider: bookSources/delete 删除书源 | 外部 App `delete()`；`ReaderProvider.kt:42`、`:62-75` | selection 传书源数组删除 |
| 71 | Provider: bookSource/query 查询书源 | 外部 App `query()`；`ReaderProvider.kt:43`、`:135` | URI 参数 url 指定书源地址 |
| 72 | Provider: bookSources/query 查询全部书源 | 外部 App `query()`；`ReaderProvider.kt:44`、`:136` | 返回全部书源 JSON |
| 73 | Provider: book/insert 保存书籍 | 外部 App `insert()`；`ReaderProvider.kt:45`、`:96-99` | "json" 传 Book JSON 保存 |
| 74 | Provider: books/query 获取书架 | 外部 App `query()`；`ReaderProvider.kt:46`、`:137` | 返回书架全部书籍 JSON（按 bookshelfSort 排序） |
| 75 | Provider: book/refreshToc/query 刷新目录 | 外部 App `query()`；`ReaderProvider.kt:47`、`:139` | url 参数指定书籍，重新抓取目录并入库 |
| 76 | Provider: book/chapter/query 获取目录 | 外部 App `query()`；`ReaderProvider.kt:48`、`:140` | url 参数指定书籍返回章节列表 |
| 77 | Provider: book/content/query 获取正文 | 外部 App `query()`；`ReaderProvider.kt:49`、`:138` | url + index 参数返回章节正文（含净化处理） |
| 78 | Provider: book/cover/query 获取封面 | 外部 App `query()`；`ReaderProvider.kt:50`、`:141` | path 参数返回封面信息（query 返回 JSON，非位图） |
| 79 | 动态快捷方式注册 | 应用启动时 Provider.onCreate 自动执行；`ReaderProvider.kt:55-60` → `api/ShortCuts.kt:55-64` | 每次应用进程启动重建三条桌面动态快捷方式（见第八组） |

## 八、桌面快捷方式（ShortCuts）

入口：桌面长按应用图标弹出快捷方式；注册于 `api/ShortCuts.kt:55-64`（buildShortCuts，由 ReaderProvider.onCreate 触发）。

| # | 功能名称 | 入口位置 | 功能说明 |
|---|---------|---------|---------|
| 80 | 快捷方式：书架 | 桌面长按图标 → 「书架」；`ShortCuts.kt:20-29` | 直接打开 MainActivity 书架页 |
| 81 | 快捷方式：最后阅读 | 桌面长按图标 → 「最后阅读」；`ShortCuts.kt:31-41` | 依次启动 MainActivity → ReadBookActivity，直达上次阅读界面 |
| 82 | 快捷方式：朗读 | 桌面长按图标 → 「朗读」；`ShortCuts.kt:43-53`，跳转 `receiver/SharedReceiverActivity.kt:37-38` | 以 action=readAloud 启动 SharedReceiverActivity，调 MediaButtonReceiver.readAloud 继续朗读（效果与朗读区域联动的「继续朗读」一致，待确认边界归属） |

---

## notes（疑问与边界）

1. ReaderProvider 的 `RequestCode.SaveBookProgress` 在 insert() 里有实现但 sMatcher 未注册任何对应 URI（`ReaderProvider.kt:33`、`:101-104` 对比 `:40-50`），外部无法触发，疑似死代码。
2. Web 前端存在 `/rssSource`（订阅源管理）路由且与书源管理共用组件，但导航页与书架页均无入口，需手输 URL，疑似隐藏入口（`assets/web/vue/assets/index-*.js` 路由表）。
3. Web 书架页「删除书籍」与书源管理页「导入/导出」等按钮的具体交互形态无法从压缩后的 vue bundle 精确确认（功能点 42/47/48 标注待确认），实测时需逐一验证。
4. Web 服务开关（我的页，`res/xml/pref_main.xml:48`）、Web 端口 / 访问令牌（其他设置页，`OtherConfigFragment.kt:125-134`）、WebService 唤醒锁（备份与恢复，`BackupConfig.kt:61`）的设置入口在其他区域，本区域仅消费；实测端口/令牌改动会即时重启服务（`OtherConfigFragment.kt:193-199`）。
5. `ServerConfigDialog` 的 TYPE Spinner 仅有一项 WEBDAV（`arrays.xml:4-6`，`ServerConfigDialog.kt:85-87` 的 when 只剩 else 分支），类型选择 UI 属预留，实测只能选 WEBDAV。
6. 快捷方式「朗读」经 SharedReceiverActivity 触发朗读（`SharedReceiverActivity.kt:37-38`），实际效果落在朗读区域，边界归属待确认。
7. WS /searchBook 的搜索范围跟随 App 设置的搜索范围（`BookSearchWebSocket.kt:81`，AppConfig.searchScope），web 端无法单独切换，实测需先在 App 内设置。
8. HttpServer GET /refreshToc、POST /deleteBook、/testReplaceRule 等接口在自带 web 前端中未必有页面入口（bundle 无法逐条对应），纯 API 能力，实测用 curl/浏览器直连验证。
9. WebTileService 在 Android 14+ 采用透明 Dialog 包装 startForeground（`WebTileService.kt:63-77`），模拟器实测时需关注磁贴点击后服务是否成功启动、磁贴状态是否同步。
10. 通知栏正文点击（复制地址）与「取消」按钮均通过 PendingIntent 回到 WebService 自身（`WebService.kt:125`、`:124`），实测注意 `VISIBILITY_PUBLIC`（`:210`）锁屏可见。
11. 远程书籍页 `menu_sort_time` 文案是「更新时间排序」但映射 RemoteBookSort.Default（`RemoteBookActivity.kt:124-128`），即 WebDAV 列表的"默认序"就是按修改时间，与「名称排序」互斥，命名与语义一致无冲突，但切回默认需点此项。
12. 上传传书页（uploadBook）是独立老页面（jQuery 1.4.2），与 vue 书架页并存；导航页同时提供两个体系入口，实测两者都要走通。
