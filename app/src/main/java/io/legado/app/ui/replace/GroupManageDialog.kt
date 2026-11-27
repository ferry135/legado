package io.legado.app.ui.replace

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.base.adapter.ItemViewHolder
import io.legado.app.base.adapter.RecyclerAdapter
import io.legado.app.data.appDb
import io.legado.app.databinding.DialogEditTextBinding
import io.legado.app.databinding.DialogRecyclerViewBinding
import io.legado.app.databinding.ItemGroupManageBinding
import io.legado.app.lib.dialogs.alert
import io.legado.app.lib.theme.accentColor
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.ui.widget.recycler.VerticalDivider
import io.legado.app.utils.applyTint
import io.legado.app.utils.dpToPx
import io.legado.app.utils.getCompatColor
import io.legado.app.utils.launchCollectWithLifecycle
import io.legado.app.utils.requestInputMethod
import io.legado.app.utils.setLayout
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.legado.app.utils.visible
import kotlinx.coroutines.flow.conflate

class GroupManageDialog :
    BaseDialogFragment(R.layout.dialog_recycler_view),
    Toolbar.OnMenuItemClickListener {
    private val viewModel: ReplaceRuleViewModel by activityViewModels()
    private val binding by viewBinding(DialogRecyclerViewBinding::bind)
    private val adapter by lazy { GroupAdapter(requireContext()) }

    override fun onStart() {
        super.onStart()
        setLayout(0.9f, 0.9f)
    }

    override fun onFragmentCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        // 根平涂已删（group-manage 稿 §05）：BaseDialogFragment.onViewCreated 先铺 16dp 圆角弹层底
        // （:84 setSheetBackground → ViewExtensions.kt:342），kt 根平涂在其后会覆盖圆角退回直角
        initView()
        initData()
    }

    private fun initView() = binding.run {
        toolBar.title = getString(R.string.group_manage)
        toolBar.inflateMenu(R.menu.group_manage)
        toolBar.menu.applyTint(requireContext())
        toolBar.setOnMenuItemClickListener(this@GroupManageDialog)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.addItemDecoration(VerticalDivider(requireContext()))
        recyclerView.adapter = adapter
        // 底栏计数「共 n 组」：tv_footer_left 是 AccentTextView（init 强制 accentColor），
        // XML 设色会被覆盖，须在 kt 内补次要色（稿 §05；AccentTextView.kt:13-16）
        tvFooterLeft.setTextColor(requireContext().getCompatColor(R.color.on_surface_variant))
        // 空态引导（稿 §04）：副行文案按本页域注入（分组列表派生自替换规则的 group 字段，
        // 壳内 include 的固化文案为三页通用默认）；ghost 描边与主色文案运行时注入
        // accentColor（MASTER §4 布局不固化 primary）；点击走既有 menu_add → addGroup 同一
        // alert 路径，不新增代码路径
        emptyTipGroup
            .findViewById<TextView>(R.id.tv_empty_tip_text)
            .setText(R.string.replace_group_empty_tip)
        tvAddGroup.setTextColor(requireContext().accentColor)
        tvAddGroup.background =
            GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                setStroke(1.dpToPx(), requireContext().accentColor)
                cornerRadius = 9.dpToPx().toFloat()
            }
        tvAddGroup.setOnClickListener {
            addGroup()
        }
    }

    private fun initData() {
        launchCollectWithLifecycle {
            appDb.replaceRuleDao.flowGroups().conflate().collect { groups ->
                adapter.setItems(groups)
                // 空态引导显隐（空表 VISIBLE / 非空 GONE，不残留 INVISIBLE）+ 底栏计数（稿 §04/§05，纯展示层）
                binding.vwEmptyGroup.visibility = if (groups.isEmpty()) View.VISIBLE else View.GONE
                binding.tvFooterLeft.text = getString(R.string.group_total_count, groups.size)
                binding.tvFooterLeft.visible()
            }
        }
    }

    override fun onMenuItemClick(item: MenuItem?): Boolean {
        when (item?.itemId) {
            R.id.menu_add -> addGroup()
        }
        return true
    }

    @SuppressLint("InflateParams")
    private fun addGroup() {
        alert(title = getString(R.string.add_group)) {
            val alertBinding =
                DialogEditTextBinding.inflate(layoutInflater).apply {
                    editView.setHint(R.string.group_name)
                }
            customView { alertBinding.root }
            okButton {
                alertBinding.editView.text?.toString()?.let {
                    if (it.isNotBlank()) {
                        viewModel.addGroup(it)
                    }
                }
            }
            cancelButton()
        }.requestInputMethod()
    }

    @SuppressLint("InflateParams")
    private fun editGroup(group: String) {
        alert(title = getString(R.string.group_edit)) {
            val alertBinding =
                DialogEditTextBinding.inflate(layoutInflater).apply {
                    editView.setHint(R.string.group_name)
                    editView.setText(group)
                }
            customView { alertBinding.root }
            okButton {
                viewModel.upGroup(group, alertBinding.editView.text?.toString())
            }
            cancelButton()
        }.requestInputMethod()
    }

    private inner class GroupAdapter(
        context: Context,
    ) : RecyclerAdapter<String, ItemGroupManageBinding>(context) {
        override fun getViewBinding(parent: ViewGroup): ItemGroupManageBinding = ItemGroupManageBinding.inflate(inflater, parent, false)

        override fun convert(
            holder: ItemViewHolder,
            binding: ItemGroupManageBinding,
            item: String,
            payloads: MutableList<Any>,
        ) {
            binding.run {
                root.setBackgroundColor(context.backgroundColor)
                tvGroup.text = item
            }
        }

        override fun registerListener(
            holder: ItemViewHolder,
            binding: ItemGroupManageBinding,
        ) {
            binding.apply {
                tvEdit.setOnClickListener {
                    getItem(holder.layoutPosition)?.let {
                        editGroup(it)
                    }
                }

                tvDel.setOnClickListener {
                    getItem(holder.layoutPosition)?.let { group ->
                        // 删除分组与规则删除一致：二次确认，取消不删
                        alert(R.string.draw) {
                            setMessage(getString(R.string.sure_del) + "\n" + group)
                            noButton()
                            yesButton {
                                viewModel.delGroup(group)
                            }
                        }
                    }
                }
            }
        }
    }
}
