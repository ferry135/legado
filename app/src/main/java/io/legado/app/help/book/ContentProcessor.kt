package io.legado.app.help.book

import android.os.Build
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern.spaceRegex
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.ReplaceRule
import io.legado.app.exception.RegexTimeoutException
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.utils.ChineseUtils
import io.legado.app.utils.escapeRegex
import io.legado.app.utils.replace
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.CancellationException
import splitties.init.appCtx
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.regex.Pattern

class ContentProcessor private constructor(
    private val bookName: String,
    private val bookOrigin: String,
) {
    companion object {
        // get() 在 IO 协程调用、upReplaceRules() 在保存规则后并发遍历，需并发安全
        private val processors = ConcurrentHashMap<String, WeakReference<ContentProcessor>>()
        private val isAndroid8 = Build.VERSION.SDK_INT in 26..27

        // 正文加载失败信息净化（G21-03）：失败页原文可能携带整页 HTML，剥离标签并截断
        private val htmlTagRegex = Regex("<[^>]*>")
        private const val errorMsgMaxLength = 200

        fun get(book: Book) = get(book.name, book.origin)

        fun get(
            bookName: String,
            bookOrigin: String,
        ): ContentProcessor {
            val processorWr = processors[bookName + bookOrigin]
            var processor: ContentProcessor? = processorWr?.get()
            if (processor == null) {
                processor = ContentProcessor(bookName, bookOrigin)
                processors[bookName + bookOrigin] = WeakReference(processor)
            }
            return processor
        }

        fun upReplaceRules() {
            processors.forEach {
                it.value.get()?.upReplaceRules()
            }
        }

        /**
         * 净化正文加载失败的错误信息：剥离 HTML 标签、合并空白、超长截断，
         * 避免失败页原文（如验证码输错返回的 HTML）连同标签一起渲染进正文
         */
        fun sanitizeErrorMsg(msg: String?): String {
            val plain =
                (msg ?: return "未知错误")
                    .replace(htmlTagRegex, " ")
                    .replace(spaceRegex, " ")
                    .trim()
            if (plain.isEmpty()) return "书源返回异常"
            return if (plain.length <= errorMsgMaxLength) {
                plain
            } else {
                "${plain.take(errorMsgMaxLength)}…"
            }
        }
    }

    private val titleReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    private val contentReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    val removeSameTitleCache = hashSetOf<String>()

    init {
        upReplaceRules()
        upRemoveSameTitle()
    }

    fun upReplaceRules() {
        titleReplaceRules.run {
            clear()
            addAll(appDb.replaceRuleDao.findEnabledByTitleScope(bookName, bookOrigin))
        }
        contentReplaceRules.run {
            clear()
            addAll(appDb.replaceRuleDao.findEnabledByContentScope(bookName, bookOrigin))
        }
    }

    private fun upRemoveSameTitle() {
        val book = appDb.bookDao.getBookByOrigin(bookName, bookOrigin) ?: return
        removeSameTitleCache.clear()
        val files =
            BookHelp.getChapterFiles(book).filter {
                it.endsWith("nr")
            }
        removeSameTitleCache.addAll(files)
    }

    fun getTitleReplaceRules(): List<ReplaceRule> = titleReplaceRules

    @Suppress("MemberVisibilityCanBePrivate")
    fun getContentReplaceRules(): List<ReplaceRule> = contentReplaceRules

    fun getContent(
        book: Book,
        chapter: BookChapter,
        content: String,
        includeTitle: Boolean = true,
        useReplace: Boolean = true,
        chineseConvert: Boolean = true,
        reSegment: Boolean = true,
    ): BookContent {
        var mContent = content
        var sameTitleRemoved = false
        var effectiveReplaceRules: ArrayList<ReplaceRule>? = null
        if (content != "null") {
            // 去除重复标题
            val fileName = chapter.getFileName("nr")
            if (!removeSameTitleCache.contains(fileName)) {
                try {
                    val name = Pattern.quote(book.name)
                    var title = chapter.title.escapeRegex().replace(spaceRegex, "\\\\s*")
                    var matcher =
                        Pattern
                            .compile("^(\\s|\\p{P}|$name)*$title(\\s)*")
                            .matcher(mContent)
                    if (matcher.find()) {
                        mContent = mContent.substring(matcher.end())
                        sameTitleRemoved = true
                    } else if (useReplace && book.getUseReplaceRule()) {
                        title =
                            Pattern.quote(
                                chapter.getDisplayTitle(
                                    contentReplaceRules,
                                    chineseConvert = false,
                                ),
                            )
                        matcher =
                            Pattern
                                .compile("^(\\s|\\p{P}|$name)*$title(\\s)*")
                                .matcher(mContent)
                        if (matcher.find()) {
                            mContent = mContent.substring(matcher.end())
                            sameTitleRemoved = true
                        }
                    }
                } catch (e: Exception) {
                    AppLog.put("去除重复标题出错\n${e.localizedMessage}", e)
                }
            }
            if (reSegment && book.getReSegment()) {
                // 重新分段
                mContent = ContentHelp.reSegment(mContent, chapter.title)
            }
            if (chineseConvert) {
                // 简繁转换
                try {
                    when (AppConfig.chineseConverterType) {
                        1 -> mContent = ChineseUtils.t2s(mContent)
                        2 -> mContent = ChineseUtils.s2t(mContent)
                    }
                } catch (e: Exception) {
                    appCtx.toastOnUi("简繁转换出错")
                }
            }
            if (useReplace && book.getUseReplaceRule()) {
                // 替换
                effectiveReplaceRules = arrayListOf()
                mContent = mContent.lines().joinToString("\n") { it.trim() }
                getContentReplaceRules().forEach { item ->
                    if (item.pattern.isEmpty()) {
                        return@forEach
                    }
                    try {
                        val tmp =
                            if (item.isRegex) {
                                mContent.replace(
                                    item.regex,
                                    item.replacement,
                                    item.getValidTimeoutMillisecond(),
                                )
                            } else {
                                mContent.replace(item.pattern, item.replacement)
                            }
                        if (mContent != tmp) {
                            effectiveReplaceRules.add(item)
                            mContent = tmp
                        }
                    } catch (e: RegexTimeoutException) {
                        // 正则超时：禁用该规则并保留原文，不能把堆栈写进正文
                        item.isEnabled = false
                        appDb.replaceRuleDao.update(item)
                        AppLog.put("替换净化: 规则 ${item.name}执行超时，已自动禁用", e)
                        appCtx.toastOnUi("替换净化: 规则 ${item.name}执行超时，已自动禁用")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        AppLog.put("替换净化: 规则 ${item.name}替换出错.\n$mContent", e)
                        appCtx.toastOnUi("替换净化: 规则 ${item.name}替换出错")
                    }
                }
            }
        }
        if (includeTitle) {
            // 重新添加标题
            mContent = chapter.getDisplayTitle(
                getTitleReplaceRules(),
                useReplace = useReplace && book.getUseReplaceRule(),
            ) + "\n" + mContent
        }
        if (isAndroid8) {
            mContent = mContent.replace('\u00A0', ' ')
        }
        val contents = arrayListOf<String>()
        mContent.split("\n").forEach { str ->
            val paragraph =
                str.trim {
                    it.code <= 0x20 || it == '　'
                }
            if (paragraph.isNotEmpty()) {
                if (contents.isEmpty() && includeTitle) {
                    contents.add(paragraph)
                } else {
                    contents.add("${ReadBookConfig.paragraphIndent}$paragraph")
                }
            }
        }
        return BookContent(sameTitleRemoved, contents, effectiveReplaceRules)
    }
}
