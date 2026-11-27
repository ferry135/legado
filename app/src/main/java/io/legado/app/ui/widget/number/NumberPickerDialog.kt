package io.legado.app.ui.widget.number

import android.content.Context
import android.widget.NumberPicker
import androidx.appcompat.app.AlertDialog
import io.legado.app.R
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.utils.applyDialogScrim
import io.legado.app.utils.applyTint
import io.legado.app.utils.hideSoftInput
import io.legado.app.utils.sheetBackground

class NumberPickerDialog(
    context: Context,
) {
    private val builder = AlertDialog.Builder(context)
    private var numberPicker: NumberPicker? = null
    private var maxValue: Int? = null
    private var minValue: Int? = null
    private var value: Int? = null

    init {
        builder.setView(R.layout.dialog_number_picker)
    }

    fun setTitle(title: String): NumberPickerDialog {
        builder.setTitle(title)
        return this
    }

    fun setMaxValue(value: Int): NumberPickerDialog {
        maxValue = value
        return this
    }

    fun setMinValue(value: Int): NumberPickerDialog {
        minValue = value
        return this
    }

    fun setValue(value: Int): NumberPickerDialog {
        this.value = value
        return this
    }

    fun setCustomButton(
        textId: Int,
        listener: (() -> Unit)?,
    ): NumberPickerDialog {
        builder.setNeutralButton(textId) { _, _ ->
            numberPicker?.let {
                it.clearFocus()
                it.hideSoftInput()
                listener?.invoke()
            }
        }
        return this
    }

    fun show(callBack: ((value: Int) -> Unit)?) {
        builder.setPositiveButton(R.string.ok, null)
        builder.setNegativeButton(R.string.cancel, null)
        val dialog = builder.show().applyTint()
        // 10-reader-prefs#03 注③：16dp 圆角卡片（与 applyTint 同规格，双保险）+ scrim_dialog 遮罩（50% 黑）
        dialog.window?.let { window ->
            window.setBackgroundDrawable(
                window.context.sheetBackground(window.context.backgroundColor),
            )
            window.applyDialogScrim()
        }
        numberPicker = dialog.findViewById(R.id.number_picker)
        numberPicker?.let { np ->
            minValue?.let {
                np.minValue = it
            }
            maxValue?.let {
                np.maxValue = it
            }
            value?.let {
                np.value = it
            }
        }
        // 滚轮连滑未停稳即确认时 value 尚未提交，会取到偏差 ±1 的值（G05-07）：
        // 拦截确认按钮，clearFocus 收尾后等滚轮动画落定（100ms）再取 value 并关闭
        var confirmed = false
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
            val np = numberPicker ?: return@setOnClickListener dialog.dismiss()
            if (confirmed) return@setOnClickListener
            confirmed = true
            np.clearFocus()
            np.hideSoftInput()
            np.postDelayed({
                // 期间被取消则不再确认取值
                if (dialog.isShowing) {
                    callBack?.invoke(np.value)
                }
                dialog.dismiss()
            }, 100)
        }
    }
}
