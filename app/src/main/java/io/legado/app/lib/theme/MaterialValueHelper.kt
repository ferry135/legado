@file:Suppress("unused")

package io.legado.app.lib.theme

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import io.legado.app.R
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.ColorUtils
import io.legado.app.utils.dpToPx
import kotlin.math.pow

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
@ColorInt
fun Context.getPrimaryTextColor(isLightBackground: Boolean): Int = if (isLightBackground) {
    ContextCompat.getColor(this, R.color.md_light_primary_text)
} else {
    ContextCompat.getColor(this, R.color.md_dark_primary_text)
}

@ColorInt
fun Context.getSecondaryTextColor(isLightBackground: Boolean): Int = if (isLightBackground) {
    ContextCompat.getColor(this, R.color.md_light_secondary)
} else {
    ContextCompat.getColor(this, R.color.md_dark_primary_text)
}

/**
 * on_surface_variant 角色（MASTER §2 次要文字）的换肤自适应取色：按 bottomBackground 明暗分支
 * 返回 #60656D（亮）/ #B4B0AA（暗），均 ≥4.5:1（#EEECE9 上 4.98:1、#FAF9F7 上 5.58:1，
 * 暗色 7.35:1+）。不走 values-night 限定符——EInk 白底可配夜间 uiMode，资源解析会错档。
 * 13-read-style 梯度「次要字」档：62% ink 在 #EEECE9 上实算 4.38:1（<4.5，MASTER §1/§4），
 * 故文字不做 alpha 派生，直接用本角色色；ink 8%/10% 叠层胶囊上的文字仍用 primaryText。
 */
@ColorInt
fun Context.getOnSurfaceVariant(isLightBackground: Boolean): Int = ContextCompat.getColor(
    this,
    if (isLightBackground) R.color.day_on_surface_variant else R.color.night_on_surface_variant,
)

@ColorInt
fun Context.getPrimaryDisabledTextColor(isLightBackground: Boolean): Int = if (isLightBackground) {
    ContextCompat.getColor(this, R.color.md_light_disabled)
} else {
    ContextCompat.getColor(this, R.color.md_dark_disabled)
}

@ColorInt
fun Context.getSecondaryDisabledTextColor(isLightBackground: Boolean): Int = if (isLightBackground) {
    ContextCompat.getColor(
        this,
        androidx.appcompat.R.color.secondary_text_disabled_material_light,
    )
} else {
    ContextCompat.getColor(
        this,
        androidx.appcompat.R.color.secondary_text_disabled_material_dark,
    )
}

val Context.primaryColor: Int
    get() = ThemeStore.primaryColor(this)

val Context.primaryColorDark: Int
    get() = ThemeStore.primaryColorDark(this)

val Context.accentColor: Int
    get() = ThemeStore.accentColor(this)

val Context.backgroundColor: Int
    get() = ThemeStore.backgroundColor(this)

val Context.bottomBackground: Int
    get() = ThemeStore.bottomBackground(this)

val Context.primaryTextColor: Int
    // getPrimaryTextColor 参数语义是 isLightBackground，此处须取反 isDarkTheme——
    // 直传会使亮色环境拿到白色前景（如目录页顶栏搜索放大镜近乎隐形）、暗色环境拿到深色前景
    get() = getPrimaryTextColor(!isDarkTheme)

val Context.secondaryTextColor: Int
    get() = getSecondaryTextColor(isDarkTheme)

val Context.primaryDisabledTextColor: Int
    get() = getPrimaryDisabledTextColor(isDarkTheme)

val Context.secondaryDisabledTextColor: Int
    get() = getSecondaryDisabledTextColor(isDarkTheme)

val Fragment.primaryColor: Int
    get() = ThemeStore.primaryColor(requireContext())

val Fragment.primaryColorDark: Int
    get() = ThemeStore.primaryColorDark(requireContext())

val Fragment.accentColor: Int
    get() = ThemeStore.accentColor(requireContext())

val Fragment.backgroundColor: Int
    get() = ThemeStore.backgroundColor(requireContext())

val Fragment.bottomBackground: Int
    get() = ThemeStore.bottomBackground(requireContext())

val Fragment.primaryTextColor: Int
    get() = requireContext().getPrimaryTextColor(!isDarkTheme)

val Fragment.secondaryTextColor: Int
    get() = requireContext().getSecondaryTextColor(isDarkTheme)

val Fragment.primaryDisabledTextColor: Int
    get() = requireContext().getPrimaryDisabledTextColor(isDarkTheme)

val Fragment.secondaryDisabledTextColor: Int
    get() = requireContext().getSecondaryDisabledTextColor(isDarkTheme)

val Context.buttonDisabledColor: Int
    get() =
        if (isDarkTheme) {
            ContextCompat.getColor(this, R.color.md_dark_disabled)
        } else {
            ContextCompat.getColor(this, R.color.md_light_disabled)
        }

val Context.isDarkTheme: Boolean
    get() = !ColorUtils.isColorLight(ThemeStore.backgroundColor(this))

val Fragment.isDarkTheme: Boolean
    get() = requireContext().isDarkTheme

val Context.elevation: Float
    @SuppressLint("PrivateResource")
    get() {
        return if (AppConfig.elevation < 0) {
            ThemeUtils.resolveFloat(
                this,
                android.R.attr.elevation,
                resources.getDimension(com.google.android.material.R.dimen.design_appbar_elevation),
            )
        } else {
            AppConfig.elevation.toFloat().dpToPx()
        }
    }

val Context.alertCardBackground: GradientDrawable
    get() {
        val background = GradientDrawable()
        // 14-reader-brightness#07：3dp 直角感弹窗卡 → corner_radius_lg 16dp（MASTER §3）。
        // 消费面=alert 系窗口底（AlertDialog.applyTint() 与 lib/prefs 三偏好弹窗直设），一次改动
        // 全局生效：字重切换卡、章节跳转确认、「默认字体」三选、缩进/简繁 selector 等；
        // 非弹窗卡片（如 AboutActivity 头卡）已各自独立设底，不随本属性变动。
        // 原名 filletBackground 为通用圆角语义，收窄为 alert 窗底专属后随之更名，
        // 防后续非 alert 消费方误用共享通道
        background.cornerRadius = resources.getDimension(R.dimen.corner_radius_lg)
        background.setColor(backgroundColor)
        return background
    }

// —— G34-01 主题色动态派生：替代写死的 on_primary_soft/primary_soft（固定橙色，不随换肤）——

/** WCAG 相对亮度对比度（0~21）。 */
fun contrastRatio(
    @ColorInt c1: Int,
    @ColorInt c2: Int,
): Float {
    fun luminance(c: Int): Float {
        val r = Color.red(c) / 255f
        val g = Color.green(c) / 255f
        val b = Color.blue(c) / 255f
        val rf = if (r <= 0.03928f) r / 12.92f else ((r + 0.055f) / 1.055f).pow(2.4f)
        val gf = if (g <= 0.03928f) g / 12.92f else ((g + 0.055f) / 1.055f).pow(2.4f)
        val bf = if (b <= 0.03928f) b / 12.92f else ((b + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * rf + 0.7152f * gf + 0.0722f * bf
    }
    val l1 = luminance(c1)
    val l2 = luminance(c2)
    val hi = maxOf(l1, l2)
    val lo = minOf(l1, l2)
    return (hi + 0.05f) / (lo + 0.05f)
}

/** 主题色柔光底：行底/卡底叠 themeColor 低透明度（浅 12% / 深 20%）。 */
@ColorInt
fun Context.themeSoftBg(
    @ColorInt base: Int = backgroundColor,
    @ColorInt theme: Int = primaryColor,
    light: Boolean = ColorUtils.isColorLight(base),
): Int = ColorUtils.blendColors(base, theme, if (light) 0.12f else 0.20f)

/** 主题色柔光底上的前景色：浅底压暗主题色、深底提亮，循环校准到 ≥4.5:1（AA）。 */
@ColorInt
fun Context.themeSoftForeground(
    @ColorInt bg: Int,
    @ColorInt theme: Int = primaryColor,
    light: Boolean = ColorUtils.isColorLight(bg),
): Int {
    var fg = if (light) ColorUtils.shiftColor(theme, 0.6f) else theme
    repeat(20) {
        if (contrastRatio(fg, bg) < 4.5f) {
            fg = ColorUtils.shiftColor(fg, if (light) 0.9f else 1.1f)
        }
    }
    return fg
}
