package io.legado.app.ui.association

import android.annotation.SuppressLint
import android.app.Application
import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.base.BaseViewModel
import io.legado.app.constant.AppLog
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.databinding.DialogAddToBookshelfBinding
import io.legado.app.exception.NoStackTraceException
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.lib.theme.themeSoftForeground
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.model.webBook.WebBook
import io.legado.app.ui.book.info.BookInfoActivity
import io.legado.app.ui.book.read.ReadBookActivity
import io.legado.app.utils.GSON
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.setLayout
import io.legado.app.utils.startActivity
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.legado.app.utils.visible

/**
 * 添加书籍链接到书架，需要对应网站书源
 * ${origin}/${path}, {origin: bookSourceUrl}
 * 按以下顺序尝试匹配书源并添加网址
 * - UrlOption中的指定的书源网址bookSourceUrl
 * - 在所有启用的书源中匹配orgin
 * - 在所有启用的书源中使用详情页正则匹配${origin}/${path}, {origin: bookSourceUrl}
 */
class AddToBookshelfDialog() : BaseDialogFragment(R.layout.dialog_add_to_bookshelf) {
    constructor(bookUrl: String, finishOnDismiss: Boolean = false) : this() {
        arguments =
            Bundle().apply {
                putString("bookUrl", bookUrl)
                putBoolean("finishOnDismiss", finishOnDismiss)
            }
    }

    val binding by viewBinding(DialogAddToBookshelfBinding::bind)
    val viewModel by viewModels<ViewModel>()

    override fun onStart() {
        super.onStart()
        setLayout(0.9f, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        if (arguments?.getBoolean("finishOnDismiss") == true) {
            activity?.finish()
        }
    }

    @SuppressLint("SetTextI18n")
    override fun onFragmentCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        val bookUrl = arguments?.getString("bookUrl")
        if (bookUrl.isNullOrBlank()) {
            toastOnUi("url不能为空")
            dismiss()
            return
        }
        viewModel.loadStateLiveData.observe(this) {
            if (it) {
                binding.rotateLoading.visible()
            } else {
                binding.rotateLoading.gone()
            }
        }
        viewModel.loadErrorLiveData.observe(this) {
            toastOnUi(it)
            dismiss()
        }
        viewModel.load(bookUrl) {
            // 12-missed-2 #19：载入完成后展示书籍信息进入确认态，不再自动跳转
            showBookInfo(it)
        }
        // G34-01 换肤一致性：确认/阅读按钮文字改主题色动态派生（替代写死 on_primary_soft 橙色）
        val okColor = requireContext().themeSoftForeground(requireContext().backgroundColor)
        binding.tvOk.setTextColor(okColor)
        binding.tvRead.setTextColor(okColor)
        binding.tvOk.setOnClickListener {
            viewModel.book?.let { book ->
                viewModel.saveSearchBook(book) {
                    startActivity<BookInfoActivity> {
                        putExtra("name", book.name)
                        putExtra("author", book.author)
                        putExtra("bookUrl", book.bookUrl)
                    }
                    dismiss()
                }
            }
        }
        binding.tvRead.setOnClickListener {
            viewModel.book?.let { book ->
                viewModel.addToBookshelf(book) {
                    startActivity<ReadBookActivity> {
                        putExtra("bookUrl", book.bookUrl)
                        putExtra("inBookshelf", true)
                    }
                    dismiss()
                }
            }
        }
        binding.tvCancel.setOnClickListener {
            dismiss()
        }
    }

    private fun showBookInfo(book: Book) {
        binding.tvName.text = book.name
        binding.tvAuthor.text = book.author
        binding.tvOrigin.text = book.originName
        binding.bookInfo.visible()
        binding.tvOk.visible()
        binding.tvRead.visible()
    }

    class ViewModel(
        application: Application,
    ) : BaseViewModel(application) {
        val loadStateLiveData = MutableLiveData<Boolean>()
        val loadErrorLiveData = MutableLiveData<String>()
        var book: Book? = null

        fun load(
            bookUrl: String,
            success: (book: Book) -> Unit,
        ) {
            execute {
                appDb.bookDao.getBook(bookUrl)?.let {
                    throw NoStackTraceException("${it.name} 已在书架")
                }
                val baseUrl =
                    NetworkUtils.getBaseUrl(bookUrl)
                        ?: throw NoStackTraceException("书籍地址格式不对")
                val urlMatcher = AnalyzeUrl.paramPattern.matcher(bookUrl)
                if (urlMatcher.find()) {
                    val origin =
                        GSON
                            .fromJsonObject<AnalyzeUrl.UrlOption>(
                                bookUrl.substring(urlMatcher.end()),
                            ).getOrNull()
                            ?.getOrigin()
                    origin?.let {
                        val source = appDb.bookSourceDao.getBookSource(it)
                        source?.let {
                            getBookInfo(bookUrl, source)?.let { book ->
                                return@execute book
                            }
                        }
                    }
                }
                // G25-10：源 bookSourceUrl 带尾斜杠时精确等值不匹配，补带尾斜杠变体重试
                val bookSource =
                    appDb.bookSourceDao.getBookSourceAddBook(baseUrl)
                        ?: appDb.bookSourceDao.getBookSourceAddBook("$baseUrl/")
                bookSource?.let {
                    getBookInfo(bookUrl, it)?.let { book ->
                        return@execute book
                    }
                }
                appDb.bookSourceDao.hasBookUrlPattern.forEach { source ->
                    try {
                        val bs = source.getBookSource()!!
                        if (bookUrl.matches(bs.bookUrlPattern!!.toRegex())) {
                            getBookInfo(bookUrl, bs)?.let { book ->
                                return@execute book
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
                throw NoStackTraceException("未找到匹配书源")
            }.onError {
                AppLog.put("添加书籍 $bookUrl 出错", it)
                loadErrorLiveData.postValue(it.localizedMessage)
            }.onSuccess {
                book = it
                success.invoke(it)
            }.onStart {
                loadStateLiveData.postValue(true)
            }.onFinally {
                loadStateLiveData.postValue(false)
            }
        }

        private suspend fun getBookInfo(
            bookUrl: String,
            source: BookSource,
        ): Book? = kotlin
            .runCatching {
                val book =
                    Book(
                        bookUrl = bookUrl,
                        origin = source.bookSourceUrl,
                        originName = source.bookSourceName,
                    )
                WebBook.getBookInfoAwait(source, book)
            }.getOrNull()

        fun saveSearchBook(
            book: Book,
            success: () -> Unit,
        ) {
            execute {
                val searchBook = book.toSearchBook()
                appDb.searchBookDao.insert(searchBook)
                searchBook
            }.onSuccess {
                success.invoke()
            }
        }

        // 12-missed-2 #19：「阅读」动作 = 加入书架后直接进阅读
        // （与 BookInfoViewModel.saveBook 共用 Book.saveWithOrderBackfill；新书入架不回填进度）
        fun addToBookshelf(
            book: Book,
            success: () -> Unit,
        ) {
            execute {
                book.saveWithOrderBackfill()
            }.onSuccess {
                success.invoke()
            }
        }
    }
}
