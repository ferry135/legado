package io.legado.app.ui.book.read.config

import android.content.Context
import android.util.AttributeSet
import io.legado.app.R
import io.legado.app.help.book.BookHelp
import io.legado.app.help.config.AppConfig
import io.legado.app.lib.dialogs.alert
import io.legado.app.model.ReadBook
import io.legado.app.ui.widget.text.StrokeTextView
import io.legado.app.utils.toastOnUi

class ChineseConverter(
    context: Context,
    attrs: AttributeSet?,
) : StrokeTextView(context, attrs) {
    // 13-read-style#06：当前段加粗表达状态，未选段 secondary 令牌；span 管线复用 BoldMutedSegments，仅保留区间映射
    private val segments = BoldMutedSegments(this, context.getString(R.string.chinese_converter_text))
    private var onChanged: (() -> Unit)? = null

    init {
        if (!isInEditMode) {
            upUi(AppConfig.chineseConverterType)
        }
        setOnClickListener {
            selectType()
        }
    }

    private fun upUi(type: Int) {
        val boldRange =
            when (type) {
                1 -> 0 to 1
                2 -> 2 to 3
                else -> null
            }
        val mutedRanges =
            when (type) {
                1 -> listOf(2 to 3)
                2 -> listOf(0 to 1)
                else -> listOf(0 to 1, 2 to 3)
            }
        segments.apply(boldRange, mutedRanges)
    }

    private fun selectType() {
        // G09-05：简繁转换结果随正文缓存持久化，菜单提供「清空缓存」入口使切换模式后
        // 已缓存章节可重新转换（原仅 3 项：关闭/繁转简/简转繁，清缓存只能走其它路径）
        val modes = context.resources.getStringArray(R.array.chinese_mode).toMutableList()
        modes.add(context.getString(R.string.clear_cache))
        context.alert(titleResource = R.string.chinese_converter) {
            items(modes) { _, i ->
                if (i == modes.lastIndex) {
                    clearConvertCache()
                } else {
                    AppConfig.chineseConverterType = i
                    upUi(i)
                    onChanged?.invoke()
                }
            }
        }
    }

    /** G09-05：清空当前书正文缓存（含转换结果），随后重载当前章节使转换立即生效 */
    private fun clearConvertCache() {
        val book = ReadBook.book
        if (book == null) {
            context.toastOnUi("暂无书籍")
            return
        }
        BookHelp.clearCache(book)
        ReadBook.loadContent(false)
        context.toastOnUi("缓存已清空，正文已重新加载")
    }

    fun onChanged(unit: () -> Unit) {
        onChanged = unit
    }
}
