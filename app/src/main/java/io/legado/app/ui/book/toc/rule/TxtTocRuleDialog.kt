package io.legado.app.ui.book.toc.rule

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.Toolbar
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.base.adapter.ItemViewHolder
import io.legado.app.base.adapter.RecyclerAdapter
import io.legado.app.constant.AppLog
import io.legado.app.data.appDb
import io.legado.app.data.entities.TxtTocRule
import io.legado.app.databinding.DialogEditTextBinding
import io.legado.app.databinding.DialogTocRegexBinding
import io.legado.app.databinding.ItemTocRegexBinding
import io.legado.app.help.config.AppConfig
import io.legado.app.lib.dialogs.alert
import io.legado.app.lib.theme.accentColor
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.ui.association.ImportTxtTocRuleDialog
import io.legado.app.ui.file.HandleFileContract
import io.legado.app.ui.qrcode.QrCodeResult
import io.legado.app.ui.widget.recycler.ItemTouchCallback
import io.legado.app.ui.widget.recycler.VerticalDivider
import io.legado.app.utils.ACache
import io.legado.app.utils.applyTint
import io.legado.app.utils.dpToPx
import io.legado.app.utils.getCompatColor
import io.legado.app.utils.isAbsUrl
import io.legado.app.utils.launch
import io.legado.app.utils.launchCollectWithLifecycle
import io.legado.app.utils.readText
import io.legado.app.utils.setLayout
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.showHelp
import io.legado.app.utils.splitNotBlank
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * txt目录规则
 */
class TxtTocRuleDialog() :
    BaseDialogFragment(R.layout.dialog_toc_regex),
    Toolbar.OnMenuItemClickListener,
    TxtTocRuleEditDialog.Callback {
    constructor(tocRegex: String?) : this() {
        arguments =
            Bundle().apply {
                putString("tocRegex", tocRegex)
            }
    }

    private val importTocRuleKey = "tocRuleUrl"
    private val viewModel: TxtTocRuleViewModel by viewModels()
    private val binding by viewBinding(DialogTocRegexBinding::bind)
    private val adapter by lazy { TocRegexAdapter(requireContext()) }
    var selectedName: String? = null
    private var durRegex: String? = null
    private val qrCodeResult =
        registerForActivityResult(QrCodeResult()) {
            it ?: return@registerForActivityResult
            showDialogFragment(ImportTxtTocRuleDialog(it))
        }
    private val importDoc =
        registerForActivityResult(HandleFileContract()) {
            kotlin
                .runCatching {
                    it.uri?.readText(requireContext())?.let {
                        showDialogFragment(ImportTxtTocRuleDialog(it))
                    }
                }.onFailure {
                    toastOnUi("readTextError:${it.localizedMessage}")
                }
        }

    override fun onStart() {
        super.onStart()
        setLayout(0.9f, 0.8f)
    }

    override fun onFragmentCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        durRegex = arguments?.getString("tocRegex")
        binding.toolBar.setTitle(R.string.txt_toc_rule)
        binding.toolBar.inflateMenu(R.menu.txt_toc_rule)
        binding.toolBar.menu.applyTint(requireContext())
        binding.toolBar.setOnMenuItemClickListener(this)
        // G24-06：夜间阅读主题下弹窗底与正文夜背景几乎同深（同为近黑），边界只剩阴影；
        // 夜间改用抬升 surface_container 底 + outline_variant 描边分层，浅色保持壳默认 backgroundColor
        if (AppConfig.isNightTheme) {
            binding.root.background = GradientDrawable().apply {
                cornerRadius =
                    requireContext().resources.getDimensionPixelSize(R.dimen.corner_radius_lg).toFloat()
                setColor(requireContext().getCompatColor(R.color.night_surface_container))
                setStroke(1.dpToPx(), requireContext().getCompatColor(R.color.outline_variant))
            }
        }
        initView()
        initData()
    }

    private fun initView() = binding.run {
        recyclerView.addItemDecoration(VerticalDivider(requireContext()))
        recyclerView.adapter = adapter
        val itemTouchCallback = ItemTouchCallback(adapter)
        itemTouchCallback.isCanDrag = true
        ItemTouchHelper(itemTouchCallback).attachToRecyclerView(recyclerView)
        tvCancel.setOnClickListener {
            dismissAllowingStateLoss()
        }
        tvOk.setOnClickListener {
            adapter.getItems().forEach { tocRule ->
                if (selectedName == tocRule.name) {
                    val callBack = activity as? CallBack
                    callBack?.onTocRegexDialogResult(tocRule.rule)
                    dismissAllowingStateLoss()
                    return@setOnClickListener
                }
            }
        }
        // 空态 ghost「添加规则」（稿 §04/§05）：描边与文字运行时 accentColor 注入（XML 零色值，
        // MASTER §4 布局不固化 primary；DECISIONS §8 自述疗法，GroupManageDialog tv_add_group 先例），
        // 点击与 toolbar menu_add 同一入口（TxtTocRuleEditDialog 新建态），不新增代码路径
        btnRuleAdd.setTextColor(requireContext().accentColor)
        (btnRuleAdd.background.mutate() as? GradientDrawable)?.setStroke(
            1.dpToPx(),
            requireContext().accentColor,
        )
        btnRuleAdd.setOnClickListener {
            showDialogFragment(TxtTocRuleEditDialog())
        }
    }

    private fun initData() {
        launchCollectWithLifecycle {
            appDb.txtTocRuleDao
                .observeAll()
                .catch {
                    AppLog.put("TXT目录规则对话框获取数据失败\n${it.localizedMessage}", it)
                }.flowOn(IO)
                .conflate()
                .collect { tocRules ->
                    initSelectedName(tocRules)
                    adapter.setItems(tocRules, adapter.diffItemCallBack)
                    reconcileSelectedName(tocRules)
                    // 空态显隐（稿 §04，纯展示层：Room flow 首帧即当前库内容，无闪空）+ 底栏提示行刷新
                    binding.vwEmptyRule.visibility =
                        if (tocRules.isEmpty()) View.VISIBLE else View.GONE
                    updateOkHint()
                }
        }
    }

    /**
     * 选中一致性（审查修复，展示层）：selectedName 指向的规则被删除或更名后不再存在——
     * 先按既有 durRegex（规则串）重解析（更名场景保持选中不丢），仍无匹配则置空串并广播
     * "upSelect" 让各行按名字重求勾选态；随后 updateOkHint 回退「未选择规则」，
     * 提示/勾选/tvOk（找不到即不回调的既有 no-op）三者一致。
     */
    private fun reconcileSelectedName(tocRules: List<TxtTocRule>) {
        val name = selectedName ?: return
        if (tocRules.any { it.name == name }) {
            return
        }
        selectedName =
            if (durRegex != null) {
                tocRules.firstOrNull { durRegex == it.rule }?.name ?: ""
            } else {
                ""
            }
        adapter.updateItems(0, adapter.itemCount - 1, bundleOf("upSelect" to null))
    }

    /** 底栏提示行（稿 §05，展示层）：「将使用：<规则名>」/「未选择规则」，随选中即时刷新 */
    private fun updateOkHint() {
        binding.tvOkHint.text =
            if (selectedName.isNullOrBlank()) {
                getString(R.string.no_rule_selected)
            } else {
                getString(R.string.using_rule, selectedName)
            }
    }

    private fun initSelectedName(tocRules: List<TxtTocRule>) {
        if (selectedName == null && durRegex != null) {
            tocRules.forEach {
                if (durRegex == it.rule) {
                    selectedName = it.name
                    return@forEach
                }
            }
            if (selectedName == null) {
                selectedName = ""
            }
        }
    }

    override fun onMenuItemClick(item: MenuItem?): Boolean {
        when (item?.itemId) {
            R.id.menu_add -> showDialogFragment(TxtTocRuleEditDialog())
            R.id.menu_import_local ->
                importDoc.launch {
                    mode = HandleFileContract.FILE
                    allowExtensions = arrayOf("txt", "json")
                }
            R.id.menu_import_onLine -> showImportDialog()
            R.id.menu_import_qr -> qrCodeResult.launch()
            R.id.menu_import_default -> viewModel.importDefault()
            R.id.menu_help -> showHelp("txtTocRuleHelp")
        }
        return false
    }

    override fun saveTxtTocRule(txtTocRule: TxtTocRule) {
        viewModel.save(txtTocRule)
    }

    @SuppressLint("InflateParams")
    private fun showImportDialog() {
        val aCache = ACache.get(cacheDir = false)
        val defaultUrl = "https://gitee.com/fisher52/YueDuJson/raw/master/myTxtChapterRule.json"
        val cacheUrls: MutableList<String> =
            aCache
                .getAsString(importTocRuleKey)
                ?.splitNotBlank(",")
                ?.toMutableList()
                ?: mutableListOf()
        if (!cacheUrls.contains(defaultUrl)) {
            cacheUrls.add(0, defaultUrl)
        }
        requireContext().alert(titleResource = R.string.import_on_line) {
            val alertBinding =
                DialogEditTextBinding.inflate(layoutInflater).apply {
                    editView.hint = "url"
                    editView.setFilterValues(cacheUrls)
                    editView.delCallBack = {
                        cacheUrls.remove(it)
                        aCache.put(importTocRuleKey, cacheUrls.joinToString(","))
                    }
                }
            customView { alertBinding.root }
            okButton {
                val text = alertBinding.editView.text?.toString()
                text?.let {
                    if (it.isAbsUrl() && !cacheUrls.contains(it)) {
                        cacheUrls.add(0, it)
                        aCache.put(importTocRuleKey, cacheUrls.joinToString(","))
                    }
                    showDialogFragment(ImportTxtTocRuleDialog(it))
                }
            }
            cancelButton()
        }
    }

    inner class TocRegexAdapter(
        context: Context,
    ) : RecyclerAdapter<TxtTocRule, ItemTocRegexBinding>(context),
        ItemTouchCallback.Callback {
        val diffItemCallBack =
            object : DiffUtil.ItemCallback<TxtTocRule>() {
                override fun areItemsTheSame(
                    oldItem: TxtTocRule,
                    newItem: TxtTocRule,
                ): Boolean = oldItem.id == newItem.id

                override fun areContentsTheSame(
                    oldItem: TxtTocRule,
                    newItem: TxtTocRule,
                ): Boolean {
                    if (oldItem.name != newItem.name) {
                        return false
                    }
                    if (oldItem.enable != newItem.enable) {
                        return false
                    }
                    if (oldItem.example != newItem.example) {
                        return false
                    }
                    return true
                }

                override fun getChangePayload(
                    oldItem: TxtTocRule,
                    newItem: TxtTocRule,
                ): Any? {
                    val payload = Bundle()
                    if (oldItem.name != newItem.name) {
                        payload.putBoolean("upName", true)
                    }
                    if (oldItem.enable != newItem.enable) {
                        payload.putBoolean("enabled", newItem.enable)
                    }
                    if (oldItem.example != newItem.example) {
                        payload.putBoolean("upExample", true)
                    }
                    if (payload.isEmpty) {
                        return null
                    }
                    return payload
                }
            }

        override fun getViewBinding(parent: ViewGroup): ItemTocRegexBinding = ItemTocRegexBinding.inflate(inflater, parent, false)

        override fun convert(
            holder: ItemViewHolder,
            binding: ItemTocRegexBinding,
            item: TxtTocRule,
            payloads: MutableList<Any>,
        ) {
            binding.apply {
                if (payloads.isEmpty()) {
                    // G24-06：夜间容器已抬升为 surface_container，行底透明让容器色透出保持整体分层；浅色不变
                    if (AppConfig.isNightTheme) {
                        root.background = null
                    } else {
                        root.setBackgroundColor(context.backgroundColor)
                    }
                    rbRegexName.text = item.name
                    titleExample.text = item.example
                    rbRegexName.isChecked = item.name == selectedName
                    swtEnabled.isChecked = item.enable
                    // 禁用行降色（稿 §05 增强，展示层）：名称随 enable 在 on_surface ↔
                    // on_surface_variant 间切换；示例行 XML 固定 on_surface_variant 两态一致
                    rbRegexName.setTextColor(
                        context.getCompatColor(
                            if (item.enable) R.color.on_surface else R.color.on_surface_variant,
                        ),
                    )
                } else {
                    for (i in payloads.indices) {
                        val bundle = payloads[i] as Bundle
                        bundle.keySet().forEach {
                            when (it) {
                                "upName" -> rbRegexName.text = item.name
                                "upExample" -> titleExample.text = item.example
                                "enabled" -> {
                                    swtEnabled.isChecked = item.enable
                                    rbRegexName.setTextColor(
                                        context.getCompatColor(
                                            if (item.enable) {
                                                R.color.on_surface
                                            } else {
                                                R.color.on_surface_variant
                                            },
                                        ),
                                    )
                                }
                                "upSelect" -> rbRegexName.isChecked = item.name == selectedName
                            }
                        }
                    }
                }
            }
        }

        override fun registerListener(
            holder: ItemViewHolder,
            binding: ItemTocRegexBinding,
        ) {
            binding.apply {
                rbRegexName.setOnCheckedChangeListener { buttonView, isChecked ->
                    if (buttonView.isPressed && isChecked) {
                        selectedName = getItem(holder.layoutPosition)?.name
                        updateItems(0, itemCount - 1, bundleOf("upSelect" to null))
                        updateOkHint()
                    }
                }
                swtEnabled.setOnCheckedChangeListener { buttonView, isChecked ->
                    if (buttonView.isPressed) {
                        getItem(holder.layoutPosition)?.let {
                            it.enable = isChecked
                            viewModel.update(it)
                        }
                    }
                }
                ivEdit.setOnClickListener {
                    showDialogFragment(TxtTocRuleEditDialog(getItem(holder.layoutPosition)?.id))
                }
                ivDelete.setOnClickListener {
                    getItem(holder.layoutPosition)?.let { item ->
                        alert(R.string.draw) {
                            setMessage(getString(R.string.sure_del) + "\n" + item.name)
                            noButton()
                            yesButton {
                                viewModel.del(item)
                            }
                        }
                    }
                }
            }
        }

        private var isMoved = false

        override fun swap(
            srcPosition: Int,
            targetPosition: Int,
        ): Boolean {
            swapItem(srcPosition, targetPosition)
            isMoved = true
            return super.swap(srcPosition, targetPosition)
        }

        override fun onClearView(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
        ) {
            super.onClearView(recyclerView, viewHolder)
            if (isMoved) {
                for ((index, item) in getItems().withIndex()) {
                    item.serialNumber = index + 1
                }
                viewModel.update(*getItems().toTypedArray())
            }
            isMoved = false
        }
    }

    interface CallBack {
        fun onTocRegexDialogResult(tocRegex: String) {}
    }
}
