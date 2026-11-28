package io.legado.app.ui.book.read.config

import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.appcompat.widget.Toolbar
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.data.entities.HttpTTS
import io.legado.app.databinding.DialogHttpTtsEditBinding
import io.legado.app.lib.dialogs.alert
import io.legado.app.ui.about.AppLogDialog
import io.legado.app.ui.login.SourceLoginActivity
import io.legado.app.ui.widget.code.addJsPattern
import io.legado.app.ui.widget.code.addJsonPattern
import io.legado.app.ui.widget.code.addLegadoPattern
import io.legado.app.utils.GSON
import io.legado.app.utils.applyDialogScrim
import io.legado.app.utils.applyTint
import io.legado.app.utils.sendToClip
import io.legado.app.utils.setLayout
import io.legado.app.utils.setOnApplyWindowInsetsListenerCompat
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.showHelp
import io.legado.app.utils.startActivity
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding

class HttpTtsEditDialog() :
    BaseDialogFragment(R.layout.dialog_http_tts_edit, true),
    Toolbar.OnMenuItemClickListener {
    constructor(id: Long) : this() {
        arguments =
            Bundle().apply {
                putLong("id", id)
            }
    }

    private val binding by viewBinding(DialogHttpTtsEditBinding::bind)
    private val viewModel by viewModels<HttpTtsEditViewModel>()

    /** G11-05：弹窗显示期间宿主 Activity / 宿主弹窗窗口的原 softInputMode，onStop 还原用 */
    private var originActivitySoftInputMode = 0
    private var originParentDialogSoftInputMode = 0

    /** 表单内可聚焦的输入框（CodeView 为 AutoCompleteTextView 子类） */
    private val editFields by lazy {
        // 显式指定元素类型为 View：tvName 是 ThemeEditText(AppCompatEditText)、其余是
        // CodeView(AutoCompleteTextView)，listOf 混型推断出的公共父类不是 View，
        // 会导致 field.setOnFocusChangeListener 编译期无法解析
        listOf<View>(
            binding.tvName,
            binding.tvUrl,
            binding.tvContentType,
            binding.tvConcurrentRate,
            binding.tvLoginUrl,
            binding.tvLoginUi,
            binding.tvLoginCheckJs,
            binding.tvHeaders,
        )
    }

    override fun onStart() {
        super.onStart()
        // 10-reader-prefs#05/#06：统一 scrim_dialog 遮罩（applyDialogScrim = 50% 黑）；0.9 高近全屏弹层
        dialog?.window?.applyDialogScrim()
        // G11-05：软键盘弹出时弹窗整体位置不变，工具栏「保存」按钮的屏幕坐标恒定，
        // 键盘弹出前后用同一固定坐标点击不再落空（此前系统把弹窗帧按 IME 重算，
        // 整体上移 110px，缓存的保存坐标点空落到「名称」输入框内）。
        // API 30+ 采用 edge-to-edge（复验 R3 证据：仅设 ADJUST_NOTHING 时弹窗窗口
        // sim 仍为 pan、帧随 IME 上移 110px；宿主窗口固定为 NOTHING 也不够）——
        // setDecorFitsSystemWindows(false) 后系统不再对该窗口做 pan/resize，IME inset
        // 直接下发视图树，由 setupFormScroll 收缩表单可视区并把聚焦字段滚进来，
        // 工具栏位置不受影响；键盘遮住靠下的字段（登录 url/loginUi/header 等）由此兜住。
        // API 30 以下无 ime inset 兼容回调，仍走框架 ADJUST_RESIZE。
        dialog?.window?.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                WindowCompat.setDecorFitsSystemWindows(this, false)
            } else {
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
            // G11-05：框架对 Dialog 窗口强制 INSET_PARENT_FRAME_BY_IME 私有标志
            // （复验 R3c 实测：WindowLayout 无视 sim=nothing 将共享父帧按 IME 内缩 820px，
            // 默认定位的弹窗随钳位上移 110px，保存固定坐标点击落空）。改为顶部锚定：
            // 父帧只从底部被内缩、上缘恒定 → 弹窗 top 恒定，工具栏「保存」不动；
            // 键盘遮住靠下字段（登录 url/loginUi/header 等）由 setupFormScroll
            // 收缩表单可视区并把聚焦字段滚进来兜底。
            setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        }
        // G11-05：本弹窗经 Fragment.showDialogFragment 以 childFragmentManager 显示，
        // Dialog 的 parent window 是宿主弹窗 SpeakEngineDialog 的窗口（复验 R3b 实测：
        // 该窗口 sim=adjust=pan，IME 弹出时被系统 pan 上移 110px，本弹窗帧随父钳位上移；
        // 宿主 Activity 窗口已固定为 NOTHING 且不动，但父弹窗未固定仍会压缩）。
        // 显示期间把宿主弹窗窗口与 Activity 窗口一并固定为 ADJUST_NOTHING，
        // onStop 还原，不影响朗读弹窗/阅读页自身的键盘行为。
        activity?.window?.let { win ->
            originActivitySoftInputMode = win.attributes.softInputMode
            win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        (parentFragment as? DialogFragment)?.dialog?.window?.let { win ->
            originParentDialogSoftInputMode = win.attributes.softInputMode
            win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        setLayout(ViewGroup.LayoutParams.MATCH_PARENT, 0.9f)
    }

    override fun onStop() {
        super.onStop()
        if (originActivitySoftInputMode != 0) {
            activity?.window?.setSoftInputMode(originActivitySoftInputMode)
            originActivitySoftInputMode = 0
        }
        if (originParentDialogSoftInputMode != 0) {
            (parentFragment as? DialogFragment)?.dialog?.window
                ?.setSoftInputMode(originParentDialogSoftInputMode)
            originParentDialogSoftInputMode = 0
        }
    }

    override fun onFragmentCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        // 12-missed-1 #19：工具栏透明置于 bg_dialog_card 卡底上，标题/图标走 on_surface
        // （原主色实底按 isColorLight 取字，默认主色 #FF6B2C 判暗→白字仅 2.84:1，
        // 明暗主题均不达标；卡片圆角由 bg_dialog_card + clipToOutline 保证）
        binding.vwBg.clipToOutline = true
        binding.tvUrl.run {
            addLegadoPattern()
            addJsonPattern()
            addJsPattern()
        }
        binding.tvLoginUrl.run {
            addLegadoPattern()
            addJsonPattern()
            addJsPattern()
        }
        binding.tvLoginUi.addJsonPattern()
        binding.tvLoginCheckJs.addJsPattern()
        binding.tvHeaders.run {
            addLegadoPattern()
            addJsonPattern()
            addJsPattern()
        }
        setupFormScroll()
        viewModel.initData(arguments) {
            initView(httpTTS = it)
        }
        initMenu()
    }

    /**
     * G11-05：窗口改为不随软键盘缩放（ADJUST_NOTHING）后，键盘会盖住靠下的字段
     * （登录 url / loginUi / loginCheckJs / header），而卡片高度 = 内容高度时表单没有滚动余量。
     * 这里：
     * 1) 首次布局后固定卡片高度（后续只改表单可视区高度），保证工具栏「保存」按钮坐标恒定；
     * 2) 键盘弹出时按键盘与卡片的重叠高度收缩表单可视区，空出的部分正好落在键盘后面（不可见），
     *    表单因此可滚动；
     * 3) 字段获得焦点时把它滚到可视区底部（键盘上方），深部字段仍可正常编辑。
     */
    private fun setupFormScroll() {
        val scrollView = binding.scrollView
        var naturalHeight = 0
        var appliedHeight = 0
        scrollView.doOnLayout {
            if (naturalHeight == 0 && scrollView.height > 0) {
                naturalHeight = scrollView.height
                val cardHeight = binding.vwBg.height
                // 固定卡片高度：键盘弹出时只收缩表单可视区，卡片与工具栏位置不动
                binding.vwBg.post {
                    binding.vwBg.layoutParams = binding.vwBg.layoutParams.apply {
                        height = cardHeight
                    }
                }
            }
        }
        binding.root.setOnApplyWindowInsetsListenerCompat { _, insets ->
            if (naturalHeight > 0) {
                val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                val imeTop = binding.root.height - imeBottom
                val overlap = (binding.vwBg.bottom - imeTop).coerceIn(0, naturalHeight)
                val newHeight = (naturalHeight - overlap).coerceAtLeast(naturalHeight / 3)
                if (appliedHeight != newHeight) {
                    appliedHeight = newHeight
                    scrollView.layoutParams = scrollView.layoutParams.apply {
                        height = newHeight
                    }
                    scrollView.post { scrollFocusedIntoView() }
                }
            }
            insets
        }
        editFields.forEach { field ->
            field.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) scrollView.post { scrollFocusedIntoView() }
            }
        }
    }

    /** 把当前聚焦的输入框滚到表单可视区底部（键盘上方） */
    private fun scrollFocusedIntoView() {
        val scrollView = binding.scrollView
        val focused = scrollView.findFocus() ?: return
        val content = scrollView.getChildAt(0) ?: return
        var view: View = focused
        var offset = 0
        while (view !== content) {
            offset += view.top
            view = view.parent as? View ?: return
        }
        val viewport = scrollView.height
        if (viewport <= 0) return
        val target = (offset + focused.height - viewport).coerceAtLeast(0)
        scrollView.scrollTo(0, target)
    }

    fun initMenu() {
        binding.toolBar.inflateMenu(R.menu.speak_engine_edit)
        binding.toolBar.menu.applyTint(requireContext())
        binding.toolBar.setOnMenuItemClickListener(this)
    }

    fun initView(httpTTS: HttpTTS) {
        binding.tvName.setText(httpTTS.name)
        binding.tvUrl.setText(httpTTS.url)
        binding.tvContentType.setText(httpTTS.contentType)
        binding.tvConcurrentRate.setText(httpTTS.concurrentRate)
        binding.tvLoginUrl.setText(httpTTS.loginUrl)
        binding.tvLoginUi.setText(httpTTS.loginUi)
        binding.tvLoginCheckJs.setText(httpTTS.loginCheckJs)
        binding.tvHeaders.setText(httpTTS.header)
    }

    override fun onMenuItemClick(item: MenuItem?): Boolean {
        when (item?.itemId) {
            R.id.menu_save ->
                viewModel.save(dataFromView()) {
                    toastOnUi("保存成功")
                }
            R.id.menu_login ->
                dataFromView().let { httpTts ->
                    if (httpTts.loginUrl.isNullOrBlank()) {
                        toastOnUi("登录url不能为空")
                    } else {
                        viewModel.save(httpTts) {
                            startActivity<SourceLoginActivity> {
                                putExtra("type", "httpTts")
                                putExtra("key", httpTts.id.toString())
                            }
                        }
                    }
                }
            R.id.menu_show_login_header ->
                alert {
                    setTitle(R.string.login_header)
                    dataFromView().getLoginHeader()?.let { loginHeader ->
                        setMessage(loginHeader)
                    }
                }
            R.id.menu_del_login_header -> dataFromView().removeLoginHeader()
            R.id.menu_copy_source ->
                dataFromView().let {
                    context?.sendToClip(GSON.toJson(it))
                }
            R.id.menu_paste_source ->
                viewModel.importFromClip {
                    initView(it)
                }
            R.id.menu_log -> showDialogFragment<AppLogDialog>()
            R.id.menu_help -> showHelp("httpTTSHelp")
        }
        return true
    }

    private fun dataFromView(): HttpTTS = HttpTTS(
        id = viewModel.id ?: System.currentTimeMillis(),
        name = binding.tvName.text.toString(),
        url = binding.tvUrl.text.toString(),
        contentType = binding.tvContentType.text?.toString(),
        concurrentRate = binding.tvConcurrentRate.text?.toString(),
        loginUrl = binding.tvLoginUrl.text?.toString(),
        loginUi = binding.tvLoginUi.text?.toString(),
        loginCheckJs = binding.tvLoginCheckJs.text?.toString(),
        header = binding.tvHeaders.text?.toString(),
    )
}
