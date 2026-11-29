package io.legado.app.ui.book.toc

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import io.legado.app.R
import io.legado.app.base.adapter.DiffRecyclerAdapter
import io.legado.app.base.adapter.ItemViewHolder
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.databinding.ItemChapterListBinding
import io.legado.app.help.book.ContentProcessor
import io.legado.app.help.config.AppConfig
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.lib.theme.ThemeUtils
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.lib.theme.primaryColor
import io.legado.app.utils.ColorUtils
import io.legado.app.utils.getCompatColor
import io.legado.app.utils.gone
import io.legado.app.utils.longToastOnUi
import io.legado.app.utils.visible
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow

class ChapterListAdapter(
    context: Context,
    val callback: Callback,
) : DiffRecyclerAdapter<BookChapter, ItemChapterListBinding>(context) {
    val cacheFileNames = hashSetOf<String>()
    private val displayTitleMap = ConcurrentHashMap<String, String>()
    private val handler = Handler(Looper.getMainLooper())

    override val diffItemCallback: DiffUtil.ItemCallback<BookChapter>
        get() =
            object : DiffUtil.ItemCallback<BookChapter>() {
                override fun areItemsTheSame(
                    oldItem: BookChapter,
                    newItem: BookChapter,
                ): Boolean = oldItem.index == newItem.index

                override fun areContentsTheSame(
                    oldItem: BookChapter,
                    newItem: BookChapter,
                ): Boolean = oldItem.bookUrl == newItem.bookUrl &&
                    oldItem.url == newItem.url &&
                    oldItem.isVip == newItem.isVip &&
                    oldItem.isPay == newItem.isPay &&
                    oldItem.title == newItem.title &&
                    oldItem.tag == newItem.tag &&
                    oldItem.wordCount == newItem.wordCount &&
                    oldItem.isVolume == newItem.isVolume
            }

    private var upDisplayTileJob: Coroutine<*>? = null

    override fun onCurrentListChanged() {
        super.onCurrentListChanged()
        callback.onListChanged()
    }

    fun clearDisplayTitle() {
        upDisplayTileJob?.cancel()
        displayTitleMap.clear()
    }

    fun upDisplayTitles(startIndex: Int) {
        upDisplayTileJob?.cancel()
        upDisplayTileJob =
            Coroutine.async(callback.scope) {
                val book = callback.book ?: return@async
                val replaceRules = ContentProcessor.get(book.name, book.origin).getTitleReplaceRules()
                val useReplace = AppConfig.tocUiUseReplace && book.getUseReplaceRule()
                val items = getItems()
                launch {
                    for (i in startIndex until items.size) {
                        val item = items[i]
                        if (displayTitleMap[item.title] == null) {
                            ensureActive()
                            val displayTitle = item.getDisplayTitle(replaceRules, useReplace)
                            ensureActive()
                            displayTitleMap[item.title] = displayTitle
                            handler.post {
                                notifyItemChanged(i, true)
                            }
                        }
                    }
                }
                launch {
                    for (i in startIndex downTo 0) {
                        val item = items[i]
                        if (displayTitleMap[item.title] == null) {
                            ensureActive()
                            val displayTitle = item.getDisplayTitle(replaceRules, useReplace)
                            ensureActive()
                            displayTitleMap[item.title] = displayTitle
                            handler.post {
                                notifyItemChanged(i, true)
                            }
                        }
                    }
                }
            }
    }

    private fun getDisplayTitle(chapter: BookChapter): String = displayTitleMap[chapter.title] ?: chapter.title

    override fun getViewBinding(parent: ViewGroup): ItemChapterListBinding = ItemChapterListBinding.inflate(inflater, parent, false)

    override fun convert(
        holder: ItemViewHolder,
        binding: ItemChapterListBinding,
        item: BookChapter,
        payloads: MutableList<Any>,
    ) {
        binding.run {
            val isDur = callback.durChapterIndex() == item.index
            val cached =
                callback.isLocalBook ||
                    item.isVolume ||
                    cacheFileNames.contains(item.getFileName())
            if (payloads.isEmpty()) {
                tvChapterName.text = getDisplayTitle(item)
                upDurMark(binding, isDur, item)

                // 卷名不显示
                if (!item.tag.isNullOrEmpty() && !item.isVolume) {
                    // 更新时间规则
                    tvTag.text = item.tag
                    tvTag.visible()
                } else {
                    tvTag.gone()
                }
                if (AppConfig.tocCountWords && !item.wordCount.isNullOrEmpty() && !item.isVolume) {
                    // 章节字数
                    tvWordCount.text = item.wordCount
                    tvWordCount.visible()
                } else {
                    tvWordCount.gone()
                }

                if (item.isVip && !item.isPay) {
                    ivLocked.visible()
                } else {
                    ivLocked.gone()
                }

                upHasCache(binding, isDur, cached)
            } else {
                tvChapterName.text = getDisplayTitle(item)
                upHasCache(binding, isDur, cached)
            }
        }
    }

    override fun registerListener(
        holder: ItemViewHolder,
        binding: ItemChapterListBinding,
    ) {
        holder.itemView.setOnClickListener {
            getItem(holder.layoutPosition)?.let {
                callback.openChapter(it)
            }
        }
        holder.itemView.setOnLongClickListener {
            getItem(holder.layoutPosition)?.let { item ->
                context.longToastOnUi(getDisplayTitle(item))
            }
            true
        }
    }

    /** G34-01：当前章三重标识，独立方法避免 convert() 触 detekt CyclomaticComplexMethod 阈值。
     *  柔光底/文字/指示条全部从运行时主题色派生，跟随设置里的主色切换（不再写死橙色令牌）。 */
    private fun upDurMark(
        binding: ItemChapterListBinding,
        isDur: Boolean,
        item: BookChapter,
    ) = binding.run {
        if (isDur && !item.isVolume) {
            val primary = context.primaryColor
            val lightBg = ColorUtils.isColorLight(context.backgroundColor)
            // 柔光底 = 行底 × 主题色低透明度叠层（浅 12% / 深 20%），形态沿用项目 SpeakEngineDialog 软底
            val softBg = ColorUtils.blendColors(
                context.backgroundColor,
                primary,
                if (lightBg) 0.12f else 0.20f,
            )
            // 前景色：浅底压暗主题色、深底提亮，逐步调到与柔光底 ≥4.5:1（AA）
            var fg = if (lightBg) ColorUtils.shiftColor(primary, 0.6f) else primary
            repeat(20) {
                if (getContrastRatio(fg, softBg) < 4.5f) {
                    fg = ColorUtils.shiftColor(fg, if (lightBg) 0.9f else 1.1f)
                }
            }
            tvChapterName.setTextColor(fg)
            tvChapterName.setTypeface(null, Typeface.BOLD)
            tvChapterItem.background = RippleDrawable(
                ColorStateList.valueOf(
                    ThemeUtils.resolveColor(context, android.R.attr.colorControlHighlight, 0x20000000),
                ),
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(softBg)
                },
                null,
            )
            viewDurIndicator.backgroundTintList = ColorStateList.valueOf(fg)
            viewDurIndicator.visible()
        } else {
            tvChapterName.setTextColor(context.getCompatColor(R.color.primaryText))
            tvChapterName.setTypeface(null, Typeface.NORMAL)
            viewDurIndicator.gone()
            if (item.isVolume) {
                // 卷名，如第一卷 突出显示
                tvChapterItem.setBackgroundColor(context.getCompatColor(R.color.btn_bg_press))
            } else {
                // 普通章节 保持不变
                tvChapterItem.background =
                    ThemeUtils.resolveDrawable(context, android.R.attr.selectableItemBackground)
            }
        }
    }

    /** WCAG 相对亮度对比度。 */
    private fun getContrastRatio(
        c1: Int,
        c2: Int,
    ): Float {
        fun luminance(c: Int): Float {
            val r = android.graphics.Color.red(c) / 255f
            val g = android.graphics.Color.green(c) / 255f
            val b = android.graphics.Color.blue(c) / 255f
            val rf = if (r <= 0.03928f) r / 12.92f else ((r + 0.055f) / 1.055f).pow(2.4f)
            val gf = if (g <= 0.03928f) g / 12.92f else ((g + 0.055f) / 1.055f).pow(2.4f)
            val bf = if (b <= 0.03928f) b / 12.92f else ((b + 0.055f) / 1.055f).pow(2.4f)
            return 0.2126f * rf + 0.7152f * gf + 0.0722f * bf
        }
        val l1 = luminance(c1)
        val l2 = luminance(c2)
        val (hi, lo) = if (l1 > l2) l1 to l2 else l2 to l1
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun upHasCache(
        binding: ItemChapterListBinding,
        isDur: Boolean,
        cached: Boolean,
    ) = binding.apply {
        if (isDur) {
            // G34-01：当前章勾选改 on_surface（明 #20242B / 暗 #F3F0EB），与任意主题色柔光底
            // 拉开明度差——原用 primaryColor 在深色柔光带上与底色同色系、细笔画糊在一起
            ivChecked.setColorFilter(context.getCompatColor(R.color.on_surface))
            ivChecked.setImageResource(R.drawable.ic_check)
            ivChecked.visible()
        } else {
            // 云端图标仍随 ThemeStore 运行时染主色（DECISIONS §8 豁免1 收编）
            ivChecked.setColorFilter(context.primaryColor)
            ivChecked.setImageResource(R.drawable.ic_outline_cloud_24)
            ivChecked.visible(!cached)
        }
    }

    interface Callback {
        val scope: CoroutineScope
        val book: Book?
        val isLocalBook: Boolean

        fun openChapter(bookChapter: BookChapter)

        fun durChapterIndex(): Int

        fun onListChanged()
    }
}
