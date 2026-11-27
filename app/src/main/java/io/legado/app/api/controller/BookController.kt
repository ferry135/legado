package io.legado.app.api.controller

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.Base64
import androidx.core.graphics.drawable.toBitmap
import com.bumptech.glide.Glide
import com.google.gson.JsonObject
import io.legado.app.api.ReturnData
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookProgress
import io.legado.app.data.entities.BookSource
import io.legado.app.help.AppWebDav
import io.legado.app.help.CacheManager
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import io.legado.app.help.book.isLocal
import io.legado.app.help.config.AppConfig
import io.legado.app.help.glide.ImageLoader
import io.legado.app.model.BookCover
import io.legado.app.model.ImageProvider
import io.legado.app.model.ReadBook
import io.legado.app.model.localBook.LocalBook
import io.legado.app.model.webBook.WebBook
import io.legado.app.utils.GSON
import io.legado.app.utils.cnCompare
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.printOnDebug
import io.legado.app.utils.stackTraceStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import splitties.init.appCtx
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.WeakHashMap
import java.util.concurrent.TimeUnit

object BookController {
    private lateinit var book: Book
    private var bookSource: BookSource? = null
    private var bookUrl: String = ""
    private val defaultCoverCache by lazy { WeakHashMap<Drawable, Bitmap>() }

    /**
     * 书架所有书籍
     */
    val bookshelf: ReturnData
        get() {
            val books = appDb.bookDao.all
            val returnData = ReturnData()
            return if (books.isEmpty()) {
                returnData.setErrorMsg("还没有添加小说")
            } else {
                val data =
                    when (AppConfig.bookshelfSort) {
                        1 -> books.sortedByDescending { it.latestChapterTime }
                        2 ->
                            books.sortedWith { o1, o2 ->
                                o1.name.cnCompare(o2.name)
                            }

                        3 -> books.sortedBy { it.order }
                        else -> books.sortedByDescending { it.durChapterTime }
                    }
                returnData.setData(data)
            }
        }

    /**
     * 加载封面位图，加载失败时回落默认封面；默认封面也失败时抛出异常
     */
    private fun loadCoverBitmap(coverPath: String?): Bitmap {
        val ftBitmap =
            ImageLoader
                .loadBitmap(appCtx, coverPath)
                .override(84, 112)
                .centerCrop()
                .submit()
        return try {
            ftBitmap.get(3, TimeUnit.SECONDS)
        } catch (e: Exception) {
            // 原封面加载失败 → 回落默认封面；默认封面也失败时把原始异常挂为 suppressed，
            // 避免原异常被静默吞掉（detekt SwallowedException）
            try {
                defaultCoverCache.getOrPut(BookCover.defaultDrawable) {
                    Glide
                        .with(appCtx)
                        .asBitmap()
                        .load(BookCover.defaultDrawable.toBitmap())
                        .override(84, 112)
                        .centerCrop()
                        .submit()
                        .get()
                }
            } catch (defaultError: Exception) {
                defaultError.addSuppressed(e)
                throw defaultError
            }
        }
    }

    /**
     * 获取封面（HTTP /cover 路由使用，按 Bitmap 交付由 HttpServer 编码为图片响应）
     */
    fun getCover(parameters: Map<String, List<String>>): ReturnData {
        val returnData = ReturnData()
        return try {
            returnData.setData(loadCoverBitmap(parameters["path"]?.firstOrNull()))
        } catch (e: Exception) {
            returnData.setErrorMsg(e.localizedMessage ?: "getCover error")
        }
    }

    /**
     * 获取封面（ContentProvider book/cover 查询使用）
     * Bitmap 无法被 Gson 序列化（G29-10），压缩为 JPEG Base64 字符串交付，外部可解码还原
     */
    fun getCoverBase64(parameters: Map<String, List<String>>): ReturnData {
        val returnData = ReturnData()
        return try {
            val bitmap = loadCoverBitmap(parameters["path"]?.firstOrNull())
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            val data = outputStream.toByteArray()
            outputStream.close()
            returnData.setData(Base64.encodeToString(data, Base64.NO_WRAP))
        } catch (e: Exception) {
            returnData.setErrorMsg(e.localizedMessage ?: "getCover error")
        }
    }

    /**
     * 获取正文图片
     */
    fun getImg(parameters: Map<String, List<String>>): ReturnData {
        val returnData = ReturnData()
        val bookUrl =
            parameters["url"]?.firstOrNull()
                ?: return returnData.setErrorMsg("bookUrl为空")
        val src =
            parameters["path"]?.firstOrNull()
                ?: return returnData.setErrorMsg("图片链接为空")
        val width = parameters["width"]?.firstOrNull()?.toInt() ?: 640
        if (this.bookUrl != bookUrl) {
            this.book = appDb.bookDao.getBook(bookUrl)
                ?: return returnData.setErrorMsg("bookUrl不对")
            this.bookSource = appDb.bookSourceDao.getBookSource(book.origin)
        }
        this.bookUrl = bookUrl
        val bitmap =
            runBlocking {
                ImageProvider.cacheImage(book, src, bookSource)
                ImageProvider.getImage(book, src, width)
            }
        return returnData.setData(bitmap)
    }

    /**
     * 更新目录
     */
    fun refreshToc(parameters: Map<String, List<String>>): ReturnData {
        val returnData = ReturnData()
        try {
            val bookUrl = parameters["url"]?.firstOrNull()
            if (bookUrl.isNullOrEmpty()) {
                return returnData.setErrorMsg("参数url不能为空，请指定书籍地址")
            }
            val book =
                appDb.bookDao.getBook(bookUrl)
                    ?: return returnData.setErrorMsg("未在数据库找到对应书籍，请先添加")
            if (book.isLocal) {
                val toc = LocalBook.getChapterList(book)
                appDb.bookChapterDao.delByBook(book.bookUrl)
                appDb.bookChapterDao.insert(*toc.toTypedArray())
                appDb.bookDao.update(book)
                return returnData.setData(toc)
            } else {
                val bookSource =
                    appDb.bookSourceDao.getBookSource(book.origin)
                        ?: return returnData.setErrorMsg("未找到对应书源,请换源")
                val toc =
                    runBlocking {
                        if (book.tocUrl.isBlank()) {
                            WebBook.getBookInfoAwait(bookSource, book)
                        }
                        WebBook.getChapterListAwait(bookSource, book).getOrThrow()
                    }
                appDb.bookChapterDao.delByBook(book.bookUrl)
                appDb.bookChapterDao.insert(*toc.toTypedArray())
                appDb.bookDao.update(book)
                return returnData.setData(toc)
            }
        } catch (e: Exception) {
            return returnData.setErrorMsg(e.localizedMessage ?: "refresh toc error")
        }
    }

    /**
     * 获取目录
     */
    fun getChapterList(parameters: Map<String, List<String>>): ReturnData {
        val bookUrl = parameters["url"]?.firstOrNull()
        val returnData = ReturnData()
        if (bookUrl.isNullOrEmpty()) {
            return returnData.setErrorMsg("参数url不能为空，请指定书籍地址")
        }
        val chapterList = appDb.bookChapterDao.getChapterList(bookUrl)
        if (chapterList.isEmpty()) {
            return refreshToc(parameters)
        }
        return returnData.setData(chapterList)
    }

    /**
     * 获取正文
     */
    fun getBookContent(parameters: Map<String, List<String>>): ReturnData {
        val bookUrl = parameters["url"]?.firstOrNull()
        val index = parameters["index"]?.firstOrNull()?.toInt()
        val returnData = ReturnData()
        if (bookUrl.isNullOrEmpty()) {
            return returnData.setErrorMsg("参数url不能为空，请指定书籍地址")
        }
        if (index == null) {
            return returnData.setErrorMsg("参数index不能为空, 请指定目录序号")
        }
        val book = appDb.bookDao.getBook(bookUrl)
        val chapter =
            runBlocking {
                var chapter = appDb.bookChapterDao.getChapter(bookUrl, index)
                var wait = 0
                while (chapter == null && wait < 30) {
                    delay(1000)
                    chapter = appDb.bookChapterDao.getChapter(bookUrl, index)
                    wait++
                }
                chapter
            }
        if (book == null || chapter == null) {
            return returnData.setErrorMsg("未找到")
        }
        var content: String? = BookHelp.getContent(book, chapter)
        if (content != null) {
            val contentProcessor = ContentProcessor.get(book.name, book.origin)
            content =
                runBlocking {
                    contentProcessor
                        .getContent(book, chapter, content, includeTitle = false)
                        .toString()
                }
            return returnData.setData(content)
        }
        val bookSource =
            appDb.bookSourceDao.getBookSource(book.origin)
                ?: return returnData.setErrorMsg("未找到书源")
        try {
            content =
                runBlocking {
                    WebBook.getContentAwait(bookSource, book, chapter).let {
                        val contentProcessor = ContentProcessor.get(book.name, book.origin)
                        contentProcessor
                            .getContent(book, chapter, it, includeTitle = false)
                            .toString()
                    }
                }
            returnData.setData(content)
        } catch (e: Exception) {
            returnData.setErrorMsg(e.stackTraceStr)
        }
        return returnData
    }

    /**
     * 保存书籍
     */
    suspend fun saveBook(postData: String?): ReturnData {
        val returnData = ReturnData()
        GSON.fromJsonObject<Book>(postData).getOrNull()?.let { book ->
            AppWebDav.uploadBookProgress(book)
            book.save()
            return returnData.setData("")
        }
        return returnData.setErrorMsg("格式不对")
    }

    /**
     * 删除书籍
     */
    fun deleteBook(postData: String?): ReturnData {
        val returnData = ReturnData()
        GSON.fromJsonObject<Book>(postData).getOrNull()?.let { book ->
            book.delete()
            return returnData.setData("")
        }
        return returnData.setErrorMsg("格式不对")
    }

    /**
     * 保存进度
     */
    suspend fun saveBookProgress(postData: String?): ReturnData {
        val returnData = ReturnData()
        GSON
            .fromJsonObject<BookProgress>(postData)
            .onFailure { it.printOnDebug() }
            .getOrNull()
            ?.let { bookProgress ->
                appDb.bookDao.getBook(bookProgress.name, bookProgress.author)?.let { book ->
                    book.durChapterIndex = bookProgress.durChapterIndex
                    book.durChapterPos = bookProgress.durChapterPos
                    book.durChapterTitle = bookProgress.durChapterTitle
                    book.durChapterTime = bookProgress.durChapterTime
                    AppWebDav.uploadBookProgress(bookProgress) {
                        book.syncTime = System.currentTimeMillis()
                    }
                    appDb.bookDao.update(book)
                    ReadBook.book?.let {
                        if (it.name == bookProgress.name &&
                            it.author == bookProgress.author
                        ) {
                            ReadBook.webBookProgress = bookProgress
                        }
                    }
                    return returnData.setData("")
                }
            }
        return returnData.setErrorMsg("格式不对")
    }

    /**
     * 添加本地书籍
     */
    fun addLocalBook(
        parameters: Map<String, List<String>>,
        files: Map<String, String>,
    ): ReturnData {
        val returnData = ReturnData()
        val fileName =
            parameters["fileName"]?.firstOrNull()
                ?: return returnData.setErrorMsg("fileName 不能为空")
        val fileData =
            files["fileData"]
                ?: return returnData.setErrorMsg("fileData 不能为空")
        kotlin
            .runCatching {
                val uri = LocalBook.saveBookFile(File(fileData).inputStream(), fileName)
                LocalBook.importFile(uri)
            }.onFailure {
                return when (it) {
                    is SecurityException -> returnData.setErrorMsg("需重新设置书籍保存位置!")
                    else -> returnData.setErrorMsg("保存书籍错误\n${it.localizedMessage}")
                }
            }
        return returnData.setData(true)
    }

    /**
     * 保存web阅读界面配置
     * 字段级合并：POST 未提交的字段沿用既有配置，避免整体替换清空其余配置（G29-09）
     */
    fun saveWebReadConfig(postData: String?): ReturnData {
        val returnData = ReturnData()
        if (postData.isNullOrBlank()) {
            CacheManager.delete("webReadConfig")
            return returnData.setData("")
        }
        val newConfig =
            runCatching { GSON.fromJson(postData, JsonObject::class.java) }.getOrNull()
                ?: return returnData.setErrorMsg("格式不对")
        // appIsNight 由 getWebReadConfig 按应用日夜模式实时注入，不落存储
        newConfig.remove("appIsNight")
        CacheManager.get("webReadConfig")?.let { oldData ->
            runCatching { GSON.fromJson(oldData, JsonObject::class.java) }.getOrNull()
                ?.entrySet()?.forEach { (key, value) ->
                    if (!newConfig.has(key)) {
                        newConfig.add(key, value)
                    }
                }
        }
        CacheManager.put("webReadConfig", newConfig.toString())
        return returnData.setData("")
    }

    /**
     * 获取web阅读界面配置
     * 附带应用当日日夜模式（appIsNight），Web 前端据此统一跟随 App 浅深主题（G29-13）；
     * webReadConfig.theme 的手动设置（如夜间主题 6）由前端优先采用
     */
    fun getWebReadConfig(): ReturnData {
        val returnData = ReturnData()
        val config =
            CacheManager.get("webReadConfig")?.let { data ->
                runCatching { GSON.fromJson(data, JsonObject::class.java) }.getOrNull()
            } ?: JsonObject()
        config.addProperty("appIsNight", AppConfig.isNightTheme)
        return returnData.setData(config.toString())
    }
}
