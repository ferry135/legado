package io.legado.app.model.webBook

import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.constant.BookType
import io.legado.app.constant.PreferKey
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.SearchBook
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.config.AppConfig
import io.legado.app.ui.book.search.SearchScope
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.mapParallelSafe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import splitties.init.appCtx
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext
import kotlin.math.min

class SearchModel(
    private val scope: CoroutineScope,
    private val callBack: CallBack,
) {
    val threadCount = AppConfig.threadCount
    private var searchPool: ExecutorCoroutineDispatcher? = null
    private var mSearchId = 0L
    private var searchPage = 1
    private var searchKey: String = ""
    private var bookSourceParts = emptyList<BookSourcePart>()
    private var searchBooks = arrayListOf<SearchBook>()
    private var searchJob: Job? = null
    private var workingState = MutableStateFlow(true)

    private fun initSearchPool() {
        searchPool?.close()
        searchPool =
            Executors
                .newFixedThreadPool(min(threadCount, AppConst.MAX_THREAD))
                .asCoroutineDispatcher()
    }

    fun search(
        searchId: Long,
        key: String,
    ) {
        if (searchId != mSearchId) {
            if (key.isEmpty()) {
                return
            }
            searchKey = key
            if (mSearchId != 0L) {
                close()
            }
            searchBooks.clear()
            bookSourceParts = callBack.getSearchScope().getBookSourceParts()
            if (bookSourceParts.isEmpty()) {
                callBack.onSearchCancel(NoStackTraceException("启用书源为空"))
                return
            }
            mSearchId = searchId
            searchPage = 1
            initSearchPool()
        } else {
            searchPage++
        }
        startSearch()
    }

    private fun startSearch() {
        val precision = appCtx.getPrefBoolean(PreferKey.precisionSearch)
        var hasMore = false
        searchJob =
            scope.launch(searchPool!!) {
                flow {
                    for (bs in bookSourceParts) {
                        bs.getBookSource()?.let {
                            emit(it)
                        }
                        workingState.first { it }
                    }
                }.onStart {
                    callBack.onSearchStart()
                }.mapParallelSafe(threadCount) {
                    withTimeout(30000L) {
                        WebBook.searchBookAwait(
                            it,
                            searchKey,
                            searchPage,
                            filter = { name, author ->
                                !precision ||
                                    name.contains(searchKey) ||
                                    author.contains(searchKey)
                            },
                        )
                    }
                }.onEach { items ->
                    for (book in items) {
                        book.releaseHtmlData()
                    }
                    hasMore = hasMore || items.isNotEmpty()
                    if (items.isNotEmpty()) {
                        appDb.searchBookDao.insert(*items.toTypedArray())
                    }
                    mergeItems(items, precision)
                    currentCoroutineContext().ensureActive()
                    callBack.onSearchSuccess(searchBooks)
                }.onCompletion {
                    if (it == null) callBack.onSearchFinish(searchBooks.isEmpty(), hasMore)
                }.catch {
                    AppLog.put("书源搜索出错\n${it.localizedMessage}", it)
                }.collect()
            }
    }

    private suspend fun mergeItems(
        newDataS: List<SearchBook>,
        precision: Boolean,
    ) {
        if (newDataS.isNotEmpty()) {
            val copyData = ArrayList(searchBooks)
            val equalData = arrayListOf<SearchBook>()
            val containsData = arrayListOf<SearchBook>()
            val otherData = arrayListOf<SearchBook>()
            copyData.forEach {
                coroutineContext.ensureActive()
                if (it.name == searchKey || it.author == searchKey) {
                    equalData.add(it)
                } else if (it.name.contains(searchKey) || it.author.contains(searchKey)) {
                    containsData.add(it)
                } else {
                    otherData.add(it)
                }
            }
            newDataS.forEach { nBook ->
                coroutineContext.ensureActive()
                when {
                    nBook.name == searchKey || nBook.author == searchKey ->
                        mergeVariant(equalData, nBook)

                    nBook.name.contains(searchKey) || nBook.author.contains(searchKey) ->
                        mergeVariant(containsData, nBook)

                    else ->
                        if (!precision) {
                            mergeVariant(otherData, nBook)
                        }
                }
            }
            coroutineContext.ensureActive()
            equalData.sortByDescending { it.origins.size }
            equalData.addAll(containsData.sortedByDescending { it.origins.size })
            if (!precision) {
                equalData.addAll(otherData)
            }
            coroutineContext.ensureActive()
            searchBooks = equalData
            // 聚合保留变体提升（webFile 优先）后回写 DB，保证详情页来源稳定（G04-03）
            if (searchBooks.isNotEmpty()) {
                appDb.searchBookDao.insert(*searchBooks.toTypedArray())
            }
        }
    }

    /**
     * 同名聚合行保留变体：优先 webFile/文件源类型变体（G04-03），
     * 非文件源变体先到时聚合行身份会指向「阅读」得空书的变体
     *
     * 未命中同名项时按原语义新增该条（否则搜索结果恒为空）
     */
    private suspend fun mergeVariant(
        merged: ArrayList<SearchBook>,
        nBook: SearchBook,
    ) {
        merged.forEachIndexed { index, pBook ->
            coroutineContext.ensureActive()
            if (pBook.name == nBook.name && pBook.author == nBook.author) {
                if (nBook.type and BookType.webFile != 0 &&
                    pBook.type and BookType.webFile == 0
                ) {
                    // 提升文件源变体为聚合行身份，聚合来源标记并入
                    pBook.origins.forEach { nBook.addOrigin(it) }
                    merged[index] = nBook
                } else {
                    pBook.addOrigin(nBook.origin)
                }
                return
            }
        }
        // 没有同名项，作为新条目加入
        merged.add(nBook)
    }

    fun pause() {
        workingState.value = false
    }

    fun resume() {
        workingState.value = true
    }

    fun cancelSearch() {
        close()
        callBack.onSearchCancel()
    }

    fun close() {
        searchJob?.cancel()
        searchPool?.close()
        searchPool = null
        mSearchId = 0L
    }

    interface CallBack {
        fun getSearchScope(): SearchScope

        fun onSearchStart()

        fun onSearchSuccess(searchBooks: List<SearchBook>)

        fun onSearchFinish(
            isEmpty: Boolean,
            hasMore: Boolean,
        )

        fun onSearchCancel(exception: Throwable? = null)
    }
}
