package io.legado.app.ui.book.search

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.base.adapter.ItemViewHolder
import io.legado.app.constant.AppLog
import io.legado.app.data.AppDatabase
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.databinding.DialogSearchScopeBinding
import io.legado.app.databinding.ItemCheckBoxBinding
import io.legado.app.databinding.ItemRadioButtonBinding
import io.legado.app.utils.applyTint
import io.legado.app.utils.flowWithLifecycleAndDatabaseChange
import io.legado.app.utils.hideSoftInput
import io.legado.app.utils.setLayout
import io.legado.app.utils.setOnApplyWindowInsetsListenerCompat
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SearchScopeDialog : BaseDialogFragment(R.layout.dialog_search_scope) {
    private val binding by viewBinding(DialogSearchScopeBinding::bind)
    private var sourceFlowJob: Job? = null
    val callback: Callback get() = parentFragment as? Callback ?: activity as Callback
    var groups: List<String> = emptyList()
    val screenSources = arrayListOf<BookSourcePart>()
    var screenText: String? = null

    val adapter by lazy {
        RecyclerAdapter()
    }

    override fun onStart() {
        super.onStart()
        setLayout(0.9f, 0.8f)
        // G06-04：键盘弹出时底栏「全部书源/取消/确认」被键盘遮挡。
        // API 30+ 浮窗 Dialog 默认 decorFitsSystemWindows=true，IME inset 被框架消费用于
        // 平移窗口（复测 R1a 证据：窗口整体 pan 221px、视图树 ime 恒为 0），
        // ADJUST_RESIZE 与 initKeyboardAvoid 的底部 padding 方案都拿不到 inset。
        // 改为 edge-to-edge（不 fit system windows）+ ADJUST_NOTHING，IME inset 直接
        // 下发到视图树，由 initKeyboardAvoid 按 inset 补底部 padding；API 30 以下
        // 无 ime inset 兼容回调，仍走框架 ADJUST_RESIZE。
        dialog?.window?.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                WindowCompat.setDecorFitsSystemWindows(this, false)
            } else {
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }
    }

    override fun onFragmentCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        // 12-missed-2 #29-A 同模式扩展：去 primaryColor 涂色工具栏（布局侧去 elevation、
        // titleTextColor=on_surface），夜间白字压主色橙 2.84:1 不达标——MASTER §4 对全部弹窗生效
        binding.recyclerView.adapter = adapter
        initMenu()
        initSearchView()
        initOtherView()
        initData()
        initKeyboardAvoid()
        // plain Dialog 的 BACK 走自身 cancel：筛选框聚焦（键盘弹出）时先收键盘，
        // 再次 BACK 才关闭对话框（G06-04）
        dialog?.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_DOWN) {
                val searchView =
                    binding.toolBar.menu
                        .findItem(R.id.menu_screen)
                        .actionView as? SearchView
                val imeVisible =
                    ViewCompat.getRootWindowInsets(binding.root)
                        ?.isVisible(WindowInsetsCompat.Type.ime()) == true
                if (imeVisible || searchView?.hasFocus() == true) {
                    binding.root.hideSoftInput()
                    searchView?.clearFocus()
                    return@setOnKeyListener true
                }
            }
            false
        }
    }

    /**
     * 键盘遮挡底栏（G06-04）：
     * onStart 已将本浮窗改为 edge-to-edge + ADJUST_NOTHING（API 30+），IME inset
     * 直接下发到视图树。这里按 inset 给根布局补底部内边距：ime inset 以窗口底边
     * 为基准，数值是键盘盖住窗口的高度；并上 systemBars 兜底（窗口下缘若探入
     * 导航栏区域一并避让），补上后底栏被顶到键盘上缘、保持可见。
     */
    private fun initKeyboardAvoid() {
        val initialBottomPadding = binding.root.paddingBottom
        fun applyImePadding(insets: WindowInsetsCompat) {
            val bottomInset = insets
                .getInsets(
                    WindowInsetsCompat.Type.ime() or WindowInsetsCompat.Type.systemBars(),
                ).bottom
            binding.root.setPadding(
                binding.root.paddingLeft,
                binding.root.paddingTop,
                binding.root.paddingRight,
                initialBottomPadding + bottomInset,
            )
        }
        binding.root.setOnApplyWindowInsetsListenerCompat { _, windowInsets ->
            applyImePadding(windowInsets)
            windowInsets
        }
        // 根布局若被父级消费掉 insets 拿不到，兜底在窗口内容容器上再取一次
        dialog?.findViewById<View>(android.R.id.content)?.let { contentView ->
            ViewCompat.setOnApplyWindowInsetsListener(contentView) { _, windowInsets ->
                applyImePadding(windowInsets)
                windowInsets
            }
        }
    }

    private fun initMenu() {
        binding.toolBar.inflateMenu(R.menu.book_search_scope)
        binding.toolBar.menu.applyTint(requireContext())
    }

    private fun initSearchView() {
        val searchView =
            binding.toolBar.menu
                .findItem(R.id.menu_screen)
                .actionView as SearchView
        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String?): Boolean = false

                override fun onQueryTextChange(newText: String?): Boolean {
                    screenText = newText
                    upData()
                    return false
                }
            },
        )
    }

    private fun initOtherView() {
        binding.rgScope.setOnCheckedChangeListener { _, checkedId ->
            binding.toolBar.menu
                .findItem(R.id.menu_screen)
                ?.isVisible = checkedId == R.id.rb_source
            upData()
        }
        binding.tvCancel.setOnClickListener {
            dismiss()
        }
        binding.tvAllSource.setOnClickListener {
            callback.onSearchScopeOk(SearchScope(""))
            dismiss()
        }
        binding.tvOk.setOnClickListener {
            if (binding.rbGroup.isChecked) {
                callback.onSearchScopeOk(SearchScope(adapter.selectGroups))
            } else {
                val selectSource = adapter.selectSource
                if (selectSource != null) {
                    callback.onSearchScopeOk(SearchScope(selectSource))
                } else {
                    callback.onSearchScopeOk(SearchScope(""))
                }
            }
            dismiss()
        }
    }

    private fun initData() {
        lifecycleScope.launch {
            groups =
                withContext(IO) {
                    appDb.bookSourceDao.allEnabledGroups()
                }
            upData()
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun upData() {
        if (binding.rbSource.isChecked) {
            upBookSource(screenText)
        } else {
            adapter.notifyDataSetChanged()
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun upBookSource(searchKey: String? = null) {
        sourceFlowJob?.cancel()
        sourceFlowJob =
            lifecycleScope.launch {
                when {
                    searchKey.isNullOrEmpty() -> {
                        appDb.bookSourceDao.flowAll()
                    }

                    else -> {
                        appDb.bookSourceDao.flowSearch(searchKey)
                    }
                }.flowWithLifecycleAndDatabaseChange(
                    lifecycle,
                    table = AppDatabase.BOOK_SOURCE_TABLE_NAME,
                ).catch {
                    AppLog.put("多分组/书源界面更新书源出错", it)
                }.flowOn(IO)
                    .conflate()
                    .collect { data ->
                        screenSources.clear()
                        screenSources.addAll(data)
                        adapter.notifyDataSetChanged()
                        delay(500)
                    }
            }
    }

    inner class RecyclerAdapter : RecyclerView.Adapter<ItemViewHolder>() {
        val selectGroups = arrayListOf<String>()
        var selectSource: BookSourcePart? = null

        override fun getItemViewType(position: Int): Int = if (binding.rbSource.isChecked) {
            1
        } else {
            0
        }

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): ItemViewHolder = if (viewType == 1) {
            ItemViewHolder(ItemRadioButtonBinding.inflate(layoutInflater, parent, false))
        } else {
            ItemViewHolder(ItemCheckBoxBinding.inflate(layoutInflater, parent, false))
        }

        override fun onBindViewHolder(
            holder: ItemViewHolder,
            position: Int,
            payloads: MutableList<Any>,
        ) {
            if (payloads.isEmpty()) {
                super.onBindViewHolder(holder, position, payloads)
            } else {
                when (holder.binding) {
                    is ItemCheckBoxBinding -> {
                        groups.getOrNull(position)?.let {
                            holder.binding.checkBox.isChecked = selectGroups.contains(it)
                            holder.binding.checkBox.text = it
                        }
                    }

                    is ItemRadioButtonBinding -> {
                        screenSources.getOrNull(position)?.let {
                            holder.binding.radioButton.isChecked = selectSource == it
                            holder.binding.radioButton.text = it.bookSourceName
                        }
                    }
                }
            }
        }

        override fun onBindViewHolder(
            holder: ItemViewHolder,
            position: Int,
        ) {
            when (holder.binding) {
                is ItemCheckBoxBinding -> {
                    groups.getOrNull(position)?.let {
                        holder.binding.checkBox.isChecked = selectGroups.contains(it)
                        holder.binding.checkBox.text = it
                        holder.binding.checkBox.setOnCheckedChangeListener { buttonView, isChecked ->
                            if (buttonView.isPressed) {
                                if (isChecked) {
                                    selectGroups.add(it)
                                } else {
                                    selectGroups.remove(it)
                                }
                                buttonView.post {
                                    notifyItemRangeChanged(0, itemCount, "up")
                                }
                            }
                        }
                    }
                }

                is ItemRadioButtonBinding -> {
                    screenSources.getOrNull(position)?.let {
                        holder.binding.radioButton.isChecked = selectSource == it
                        holder.binding.radioButton.text = it.bookSourceName
                        holder.binding.radioButton.setOnCheckedChangeListener { buttonView, isChecked ->
                            if (buttonView.isPressed) {
                                if (isChecked) {
                                    selectSource = it
                                }
                                buttonView.post {
                                    notifyItemRangeChanged(0, itemCount, "up")
                                }
                            }
                        }
                    }
                }
            }
        }

        override fun getItemCount(): Int = if (binding.rbSource.isChecked) {
            screenSources.size
        } else {
            groups.size
        }
    }

    interface Callback {
        /**
         * 搜索范围确认
         */
        fun onSearchScopeOk(searchScope: SearchScope)
    }
}
