package io.legado.app.ui.book.changecover

import android.app.Application
import android.os.Bundle
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import io.legado.app.base.BaseViewModel
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.SearchBook
import io.legado.app.help.config.AppConfig
import io.legado.app.model.webBook.WebBook
import io.legado.app.utils.mapParallelSafe
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Collections
import java.util.concurrent.Executors
import kotlin.math.min

class ChangeCoverViewModel(
    application: Application,
) : BaseViewModel(application) {
    private val threadCount = AppConfig.threadCount
    private var searchPool: ExecutorCoroutineDispatcher? = null
    private var searchSuccess: ((SearchBook) -> Unit)? = null
    private var upAdapter: (() -> Unit)? = null
    private var bookSourceParts = arrayListOf<BookSourcePart>()
    private val defaultCover by lazy {
        listOf(
            SearchBook(
                originName = "默认封面",
                name = name,
                author = author,
                // 选中后写入空串：customCoverUrl 置空即回落默认封面绘制，
                // 不再写入 use_default_cover 字面量脏数据（G05-04）
                coverUrl = "",
            ),
        )
    }
    private var task: Job? = null
    val searchStateData = MutableLiveData<Boolean>()
    var name: String = ""
    var author: String = ""
    val searchBooks: MutableList<SearchBook> = Collections.synchronizedList(arrayListOf())
    val dataFlow =
        callbackFlow {

            searchSuccess = { searchBook ->
                if (!searchBooks.contains(searchBook)) {
                    searchBooks.add(searchBook)
                    trySend(defaultCover + searchBooks.sortedBy { it.originOrder })
                }
            }

            upAdapter = {
                trySend(defaultCover + searchBooks.sortedBy { it.originOrder })
            }

            appDb.searchBookDao.getEnableHasCover(name, author).let {
                searchBooks.addAll(it)
                trySend(defaultCover + searchBooks.toList())
            }

            if (searchBooks.size <= 1) {
                startSearch()
            }

            awaitClose {
                searchBooks.clear()
                searchSuccess = null
                upAdapter = null
            }
        }.flowOn(IO)

    fun initData(arguments: Bundle?) {
        arguments?.let { bundle ->
            bundle.getString("name")?.let {
                name = it
            }
            bundle.getString("author")?.let {
                author = it.replace(AppPattern.authorRegex, "")
            }
        }
    }

    private fun initSearchPool() {
        searchPool =
            Executors
                .newFixedThreadPool(min(threadCount, AppConst.MAX_THREAD))
                .asCoroutineDispatcher()
    }

    private fun startSearch() {
        execute {
            stopSearch()
            // 立即标记搜索中，避免 stopSearch 的 false 到新搜索 onStart 的 true 之间
            // 主线程观察到 false+空列表而闪现空态（upEmptyMsgView）
            searchStateData.postValue(true)
            searchBooks.clear()
            upAdapter?.invoke()
            bookSourceParts.clear()
            bookSourceParts.addAll(appDb.bookSourceDao.allEnabledPart)
            initSearchPool()
            search()
        }
    }

    private fun search() {
        task =
            viewModelScope.launch(searchPool!!) {
                flow {
                    for (bs in bookSourceParts) {
                        bs.getBookSource()?.let {
                            emit(it)
                        }
                    }
                }.onStart {
                    searchStateData.postValue(true)
                }.mapParallelSafe(threadCount) {
                    withTimeout(60000L) {
                        search(it)
                    }
                }.onCompletion {
                    searchStateData.postValue(false)
                }.catch {
                    AppLog.put("封面换源搜索出错\n${it.localizedMessage}", it)
                }.collect()
            }
    }

    private suspend fun search(source: BookSource) {
        if (source.getSearchRule().coverUrl.isNullOrBlank()) {
            return
        }
        val searchBook =
            WebBook
                .searchBookAwait(
                    source,
                    name,
                    shouldBreak = { it > 0 },
                ).firstOrNull() ?: return
        if (searchBook.name == name &&
            searchBook.author == author &&
            !searchBook.coverUrl.isNullOrEmpty()
        ) {
            appDb.searchBookDao.insert(searchBook)
            searchSuccess?.invoke(searchBook)
        }
    }

    fun startOrStopSearch() {
        if (task == null || !task!!.isActive) {
            startSearch()
        } else {
            stopSearch()
        }
    }

    private fun stopSearch() {
        task?.cancel()
        searchPool?.close()
        searchStateData.postValue(false)
    }

    override fun onCleared() {
        super.onCleared()
        searchPool?.close()
    }
}
