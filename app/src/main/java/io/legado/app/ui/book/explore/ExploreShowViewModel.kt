package io.legado.app.ui.book.explore

import android.app.Application
import android.content.Intent
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import io.legado.app.BuildConfig
import io.legado.app.base.BaseViewModel
import io.legado.app.constant.AppLog
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.SearchBook
import io.legado.app.help.book.isNotShelf
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.http.StrResponse
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.model.analyzeRule.RuleData
import io.legado.app.model.webBook.BookList
import io.legado.app.model.webBook.WebBook
import io.legado.app.utils.printOnDebug
import io.legado.app.utils.stackTraceStr
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreShowViewModel(
    application: Application,
) : BaseViewModel(application) {
    val bookshelf: MutableSet<String> = ConcurrentHashMap.newKeySet()
    val upAdapterLiveData = MutableLiveData<String>()
    val booksData = MutableLiveData<List<SearchBook>>()
    val errorLiveData = MutableLiveData<String>()
    private var bookSource: BookSource? = null
    private var exploreUrl: String? = null
    private var page = 1
    private var books = linkedSetOf<SearchBook>()

    init {
        execute {
            appDb.bookDao
                .flowAll()
                .mapLatest { books ->
                    val keys = arrayListOf<String>()
                    books
                        .filterNot { it.isNotShelf }
                        .forEach {
                            keys.add("${it.name}-${it.author}")
                            keys.add(it.name)
                        }
                    keys
                }.catch {
                    AppLog.put("发现列表界面获取书籍数据失败\n${it.localizedMessage}", it)
                }.collect {
                    bookshelf.clear()
                    bookshelf.addAll(it)
                    upAdapterLiveData.postValue("isInBookshelf")
                }
        }.onError {
            AppLog.put("加载书架数据失败", it)
        }
    }

    fun initData(intent: Intent) {
        execute {
            val sourceUrl = intent.getStringExtra("sourceUrl")
            exploreUrl = intent.getStringExtra("exploreUrl")
            if (bookSource == null && sourceUrl != null) {
                bookSource = appDb.bookSourceDao.getBookSource(sourceUrl)
            }
            explore()
        }
    }

    fun explore() {
        val source = bookSource
        val url = exploreUrl
        if (source == null || url == null) return
        Coroutine
            .async(viewModelScope, IO) {
                exploreBookAwait(source, url, page)
            }.timeout(if (BuildConfig.DEBUG) 0L else 30000L)
            .onSuccess(IO) { searchBooks ->
                books.addAll(searchBooks)
                booksData.postValue(books.toList())
                appDb.searchBookDao.insert(*searchBooks.toTypedArray())
                page++
            }.onError {
                it.printOnDebug()
                errorLiveData.postValue(it.stackTraceStr)
            }
    }

    /**
     * 发现请求（本页私有封装）：取原始 Response 校验状态码，非 2xx 抛错走 onError，
     * 避免 HTTP 500 等失败响应被静默解析成空列表而显示「没有更多」（G06-06）
     *
     * ruleData 必须与 WebBook.exploreBookAwait 一致：同一实例贯穿
     * AnalyzeUrl 请求 → BookList 列表解析，供书源规则引用请求期变量
     */
    private suspend fun exploreBookAwait(
        bookSource: BookSource,
        url: String,
        page: Int,
    ): ArrayList<SearchBook> = withContext(IO) {
        val ruleData = RuleData()
        val analyzeUrl =
            AnalyzeUrl(
                mUrl = url,
                page = page,
                baseUrl = bookSource.bookSourceUrl,
                source = bookSource,
                ruleData = ruleData,
                coroutineContext = coroutineContext,
            )
        var res = analyzeUrl.getStrResponseAwait()
        if (res.code() !in 200..299) {
            throw IOException("HTTP ${res.code()} ${res.message()}")
        }
        // 检测书源是否已登录（同 WebBook.exploreBookAwait）
        bookSource.loginCheckJs?.let { checkJs ->
            if (checkJs.isNotBlank()) {
                res = analyzeUrl.evalJS(checkJs, result = res) as StrResponse
            }
        }
        WebBook.checkRedirect(bookSource, res)
        BookList.analyzeBookList(
            bookSource = bookSource,
            ruleData = ruleData,
            analyzeUrl = analyzeUrl,
            baseUrl = res.url,
            body = res.body,
            isSearch = false,
        )
    }

    fun isInBookShelf(
        name: String,
        author: String,
    ): Boolean = if (author.isNotBlank()) {
        bookshelf.contains("$name-$author")
    } else {
        bookshelf.contains(name)
    }
}
