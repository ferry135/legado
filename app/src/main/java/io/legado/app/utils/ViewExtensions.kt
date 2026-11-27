@file:Suppress("unused")

package io.legado.app.utils

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Picture
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.Html
import android.view.MotionEvent
import android.view.View
import android.view.View.GONE
import android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
import android.view.View.INVISIBLE
import android.view.View.VISIBLE
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EdgeEffect
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.menu.MenuPopupHelper
import androidx.appcompat.widget.PopupMenu
import androidx.core.graphics.record
import androidx.core.graphics.withTranslation
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.get
import androidx.core.view.marginBottom
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager.widget.ViewPager
import io.legado.app.R
import io.legado.app.help.config.AppConfig
import io.legado.app.lib.theme.TintHelper
import io.legado.app.utils.canvasrecorder.CanvasRecorder
import io.legado.app.utils.canvasrecorder.record
import splitties.systemservices.inputMethodManager
import splitties.views.bottomPadding
import splitties.views.topPadding
import java.lang.reflect.Field

private tailrec fun getCompatActivity(context: Context?): AppCompatActivity? = when (context) {
    is AppCompatActivity -> context
    is androidx.appcompat.view.ContextThemeWrapper -> getCompatActivity(context.baseContext)
    is android.view.ContextThemeWrapper -> getCompatActivity(context.baseContext)
    else -> null
}

val View.activity: AppCompatActivity?
    get() = getCompatActivity(context)

fun View.hideSoftInput() = run {
    inputMethodManager.hideSoftInputFromWindow(this.windowToken, 0)
}

fun EditText.showSoftInput() = run {
    requestFocus()
    inputMethodManager.showSoftInput(this, InputMethodManager.RESULT_SHOWN)
}

fun View.disableAutoFill() = run {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        this.importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }
}

fun View.applyTint(
    @ColorInt color: Int,
    isDark: Boolean = AppConfig.isNightTheme,
) {
    TintHelper.setTintAuto(this, color, false, isDark)
}

fun View.applyBackgroundTint(
    @ColorInt color: Int,
    isDark: Boolean = AppConfig.isNightTheme,
) {
    if (background == null) {
        setBackgroundColor(color)
    } else {
        TintHelper.setTintAuto(this, color, true, isDark)
    }
}

fun RecyclerView.setEdgeEffectColor(
    @ColorInt color: Int,
) {
    edgeEffectFactory =
        object : RecyclerView.EdgeEffectFactory() {
            override fun createEdgeEffect(
                view: RecyclerView,
                direction: Int,
            ): EdgeEffect {
                val edgeEffect = super.createEdgeEffect(view, direction)
                edgeEffect.color = color
                return edgeEffect
            }
        }
}

fun ViewPager.setEdgeEffectColor(
    @ColorInt color: Int,
) {
    try {
        val clazz = ViewPager::class.java
        for (name in arrayOf("mLeftEdge", "mRightEdge")) {
            val field = clazz.getDeclaredField(name)
            field.isAccessible = true
            val edge = field.get(this)
            (edge as EdgeEffect).color = color
        }
    } catch (ignored: Exception) {
    }
}

fun EditText.disableEdit() {
    keyListener = null
}

fun View.gone() {
    if (visibility != GONE) {
        visibility = GONE
    }
}

fun View.gone(gone: Boolean) {
    if (gone) {
        gone()
    } else {
        visibility = VISIBLE
    }
}

fun View.invisible() {
    if (visibility != INVISIBLE) {
        visibility = INVISIBLE
    }
}

fun View.visible() {
    if (visibility != VISIBLE) {
        visibility = VISIBLE
    }
}

fun View.visible(visible: Boolean) {
    if (visible && visibility != VISIBLE) {
        visibility = VISIBLE
    } else if (!visible && visibility == VISIBLE) {
        visibility = INVISIBLE
    }
}

fun View.screenshot(
    bitmap: Bitmap? = null,
    canvas: Canvas? = null,
): Bitmap? = if (width > 0 && height > 0) {
    val screenshot =
        if (bitmap != null && bitmap.width == width && bitmap.height == height) {
            bitmap.eraseColor(Color.TRANSPARENT)
            bitmap
        } else {
            bitmap?.recycle()
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }
    val c = canvas ?: Canvas()
    c.setBitmap(screenshot)
    c.save()
    c.translate(-scrollX.toFloat(), -scrollY.toFloat())
    this.draw(c)
    c.restore()
    c.setBitmap(null)
    screenshot.prepareToDraw()
    screenshot
} else {
    null
}

fun View.screenshot(picture: Picture) {
    if (width > 0 && height > 0) {
        picture.record(width, height) {
            withTranslation(-scrollX.toFloat(), -scrollY.toFloat()) {
                draw(this)
            }
        }
    }
}

fun View.screenshot(canvasRecorder: CanvasRecorder) {
    if (width > 0 && height > 0) {
        canvasRecorder.record(width, height) {
            draw(this)
        }
    }
}

fun View.setPaddingBottom(bottom: Int) {
    setPadding(paddingLeft, paddingTop, paddingRight, bottom)
}

fun SeekBar.progressAdd(int: Int) {
    progress += int
}

fun RadioGroup.getIndexById(id: Int): Int {
    for (i in 0 until this.childCount) {
        if (id == get(i).id) {
            return i
        }
    }
    return 0
}

fun RadioGroup.getCheckedIndex(): Int {
    for (i in 0 until this.childCount) {
        if (checkedRadioButtonId == get(i).id) {
            return i
        }
    }
    return 0
}

fun RadioGroup.checkByIndex(index: Int) {
    check(get(index).id)
}

@SuppressLint("ObsoleteSdkInt")
fun TextView.setHtml(html: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        text = Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
    } else {
        @Suppress("DEPRECATION")
        text = Html.fromHtml(html)
    }
}

/**
 * 轻量 Markdown 展示:剥离常见的 md 标记后按纯文本显示。
 * 用于帮助文档/更新日志等静态内容,仅求可读,不做完整 md 渲染。
 */
fun TextView.setMarkdown(markdown: String) {
    // G11-03：围栏代码块剥离 ``` 与语言标记、代码行加缩进保留；
    // 行首 -/* 列表符转圆点，有序列表编号原样保留；行内语法沿用剥离策略
    var inCodeBlock = false
    val rendered = StringBuilder()
    markdown.lines().forEach { line ->
        when {
            line.trim().startsWith("```") -> inCodeBlock = !inCodeBlock
            inCodeBlock -> rendered.append("    ").appendLine(line)
            else -> rendered.append(
                line
                    .replace(Regex("^(\\s*)[-*]\\s+"), "$1• ") // 列表:marker 转圆点
                    .replace(Regex("!\\[([^\\]]*)]\\([^)]*\\)"), "$1") // 图片:仅保留 alt 文本
                    .replace(Regex("\\[([^\\]]*)]\\(([^)]*)\\)"), "$1($2)") // 链接:text(url)
                    .replace(Regex("^#{1,6}\\s*"), "") // 标题:去掉 # 号
                    .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1") // 粗体
                    .replace(Regex("\\*([^*]+)\\*"), "$1") // 斜体
                    .replace(Regex("`([^`]+)`"), "$1"), // 行内代码
            ).append('\n')
        }
    }
    text = rendered.toString().trimEnd()
}

fun TextView.setTextIfNotEqual(charSequence: CharSequence?) {
    if (text != charSequence) {
        text = charSequence
    }
}

@SuppressLint("RestrictedApi")
fun PopupMenu.show(
    x: Int,
    y: Int,
) {
    kotlin
        .runCatching {
            val field: Field = this.javaClass.getDeclaredField("mPopup")
            field.isAccessible = true
            (field.get(this) as MenuPopupHelper).show(x, y)
        }.onFailure {
            it.printOnDebug()
        }
}

fun View.shouldHideSoftInput(event: MotionEvent): Boolean {
    if (this is EditText) {
        val l = intArrayOf(0, 0)
        getLocationInWindow(l)
        val left = l[0]
        val top = l[1]
        val bottom = top + getHeight()
        val right = left + getWidth()
        return !(event.x > left && event.x < right && event.y > top && event.y < bottom)
    }
    return false
}

fun View.applyStatusBarPadding(withInitialPadding: Boolean = false) {
    val initialPadding = if (withInitialPadding) topPadding else 0
    setOnApplyWindowInsetsListenerCompat { _, windowInsets ->
        val insets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
        topPadding = initialPadding + insets.top
        windowInsets
    }
}

fun View.applyNavigationBarPadding(withInitialPadding: Boolean = false) {
    val initialPadding = if (withInitialPadding) bottomPadding else 0
    setOnApplyWindowInsetsListenerCompat { _, windowInsets ->
        bottomPadding = initialPadding + windowInsets.navigationBarHeight
        windowInsets
    }
}

fun View.applyNavigationBarMargin(withInitialMargin: Boolean = false) {
    val initialMargin = if (withInitialMargin) marginBottom else 0
    setOnApplyWindowInsetsListenerCompat { _, windowInsets ->
        updateLayoutParams<ViewGroup.MarginLayoutParams> {
            bottomMargin = initialMargin + windowInsets.navigationBarHeight
        }
        windowInsets
    }
}

fun View.setBackgroundKeepPadding(
    @DrawableRes backgroundResId: Int,
) {
    val paddingLeft = paddingLeft
    val paddingTop = paddingTop
    val paddingRight = paddingRight
    val paddingBottom = paddingBottom
    setBackgroundResource(backgroundResId)
    setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom)
}

fun View.canScroll(direction: Int): Boolean = canScrollVertically(direction) || canScrollHorizontally(direction)

private val requestLayoutBroken =
    Build.VERSION.SDK_INT <= Build.VERSION_CODES.M ||
        Build.VERSION.SDK_INT in Build.VERSION_CODES.O..Build.VERSION_CODES.Q

fun View.setOnApplyWindowInsetsListenerCompat(listener: (View, WindowInsetsCompat) -> WindowInsetsCompat) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val windowInsets = listener(view, insets)
        if (requestLayoutBroken && isLayoutRequested) {
            post {
                requestLayout()
            }
        }
        windowInsets
    }
}

/**
 * 16dp 圆角弹层底（10-reader-prefs 弹层规范，bg_read_sheet_top 形态）：
 * topOnly=true 顶部圆角，false 四角圆角；圆角取 corner_radius_lg 令牌（dimens.xml），
 * 颜色由调用方传运行时换肤值（backgroundColor / bottomBackground）。
 */
fun Context.sheetBackground(
    @ColorInt color: Int,
    topOnly: Boolean = false,
): GradientDrawable = GradientDrawable().apply {
    val r = resources.getDimensionPixelSize(R.dimen.corner_radius_lg).toFloat()
    if (topOnly) {
        cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
    } else {
        cornerRadius = r
    }
    setColor(color)
}

fun View.setSheetBackground(
    @ColorInt color: Int,
    topOnly: Boolean = false,
) {
    background = context.sheetBackground(color, topOnly)
}
