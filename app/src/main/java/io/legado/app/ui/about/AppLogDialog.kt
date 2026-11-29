package io.legado.app.ui.about

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.base.adapter.ItemViewHolder
import io.legado.app.base.adapter.RecyclerAdapter
import io.legado.app.constant.AppLog
import io.legado.app.databinding.DialogRecyclerViewBinding
import io.legado.app.databinding.ItemAppLogBinding
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.lib.theme.themeSoftForeground
import io.legado.app.ui.widget.dialog.TextDialog
import io.legado.app.utils.LogUtils
import io.legado.app.utils.getCompatColor
import io.legado.app.utils.gone
import io.legado.app.utils.setLayout
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.legado.app.utils.visible
import splitties.views.onClick
import java.util.*
import kotlin.math.abs

class AppLogDialog :
    BaseDialogFragment(R.layout.dialog_recycler_view),
    Toolbar.OnMenuItemClickListener {

    private val binding by viewBinding(DialogRecyclerViewBinding::bind)
    private val adapter by lazy {
        LogAdapter(requireContext())
    }

    override fun onStart() {
        super.onStart()
        setLayout(0.9f, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {
        binding.run {
            toolBar.setTitle(R.string.log)
            toolBar.inflateMenu(R.menu.app_log)
            toolBar.setOnMenuItemClickListener(this@AppLogDialog)
            recyclerView.layoutManager = LinearLayoutManager(requireContext())
            recyclerView.adapter = adapter
        }
        adapter.setItems(AppLog.logs)
        // G08-02：空态复用壳 tv_msg 消息层（CrashLogsDialog 口径），清空后即时刷新
        upEmptyTip(adapter.isEmpty())
    }

    override fun onMenuItemClick(item: MenuItem?): Boolean {
        when (item?.itemId) {
            R.id.menu_clear -> {
                AppLog.clear()
                adapter.clearItems()
                upEmptyTip(true)
            }
        }
        return true
    }

    /** G08-02：空态占位「暂无日志」，非空恢复 GONE */
    private fun upEmptyTip(empty: Boolean) {
        if (empty) {
            binding.tvMsg.setText(R.string.app_log_empty)
            binding.tvMsg.visible()
        } else {
            binding.tvMsg.gone()
        }
    }

    inner class LogAdapter(context: Context) : RecyclerAdapter<Triple<Long, String, Throwable?>, ItemAppLogBinding>(context) {

        override fun getViewBinding(parent: ViewGroup): ItemAppLogBinding = ItemAppLogBinding.inflate(inflater, parent, false)

        override fun convert(
            holder: ItemViewHolder,
            binding: ItemAppLogBinding,
            item: Triple<Long, String, Throwable?>,
            payloads: MutableList<Any>,
        ) {
            binding.textTime.text = LogUtils.logTimeFormat.format(Date(item.first))
            binding.textMessage.text = item.second
            // 12-missed-2 #04：含异常条目用 error 色并提示可点按查看堆栈
            if (item.third != null) {
                binding.textMessage.setTextColor(getCompatColor(R.color.error))
                // G34-01 换肤一致性：提示小字改主题色动态派生（替代写死 on_primary_soft 橙色）
                binding.textHint.setTextColor(context.themeSoftForeground(context.backgroundColor))
                binding.textHint.visibility = View.VISIBLE
            } else {
                binding.textMessage.setTextColor(getCompatColor(R.color.primaryText))
                binding.textHint.visibility = View.GONE
            }
        }

        override fun registerListener(holder: ItemViewHolder, binding: ItemAppLogBinding) {
            binding.root.onClick { showStack(holder.bindingAdapterPosition) }
            // G11-04：正文 textIsSelectable=true 时 TextView 自身吞掉触摸
            // （自身与父容器的 onClick 都收不到事件），改用 OnTouchListener 识别短按弹堆栈；
            // 长按/滑动交回 TextView 选择模式（复制或打开 URL），不再因 autoLink 跳出应用
            binding.textMessage.bindTapToShowStack(holder)
        }

        /**
         * G11-04：可选择的正文 TextView 吞掉短按（ArrowKeyMovementMethod 直接消费触摸，
         * 不走 View.performClick），这里用 OnTouchListener 自行判定「短按」
         * （未长按、未滑出 touchSlop）→ 弹堆栈；长按仍由 TextView 的选择模式接管
         */
        private fun TextView.bindTapToShowStack(holder: ItemViewHolder) {
            val touchSlop = ViewConfiguration.get(this.context).scaledTouchSlop
            val longPressTimeout = ViewConfiguration.getLongPressTimeout()
            var downX = 0f
            var downY = 0f
            var moved = false
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        moved = false
                    }

                    MotionEvent.ACTION_MOVE -> {
                        if (abs(event.rawX - downX) > touchSlop || abs(event.rawY - downY) > touchSlop) {
                            moved = true
                        }
                    }

                    MotionEvent.ACTION_UP -> {
                        val isTap = !moved && (event.eventTime - event.downTime) <= longPressTimeout
                        if (isTap) {
                            showStack(holder.bindingAdapterPosition)
                        }
                    }
                }
                false
            }
        }

        private fun showStack(position: Int) {
            getItem(position)?.let { item ->
                item.third?.let {
                    showDialogFragment(TextDialog("Log", it.stackTraceToString()))
                }
            }
        }
    }
}
