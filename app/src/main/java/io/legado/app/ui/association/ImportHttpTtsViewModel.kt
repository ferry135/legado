package io.legado.app.ui.association

import android.app.Application
import androidx.lifecycle.MutableLiveData
import io.legado.app.R
import io.legado.app.base.BaseViewModel
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.data.appDb
import io.legado.app.data.entities.HttpTTS
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.http.decompressed
import io.legado.app.help.http.newCallResponseBody
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.http.text
import io.legado.app.utils.isAbsUrl
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject
import io.legado.app.utils.toastOnUi

class ImportHttpTtsViewModel(
    app: Application,
) : BaseViewModel(app) {
    val errorLiveData = MutableLiveData<String>()
    val successLiveData = MutableLiveData<Int>()

    val allSources = arrayListOf<HttpTTS>()
    val checkSources = arrayListOf<HttpTTS?>()
    val selectStatus = arrayListOf<Boolean>()

    val isSelectAll: Boolean
        get() {
            selectStatus.forEach {
                if (!it) {
                    return false
                }
            }
            return true
        }

    val selectCount: Int
        get() {
            var count = 0
            selectStatus.forEach {
                if (it) {
                    count++
                }
            }
            return count
        }

    fun importSelect(finally: () -> Unit) {
        var newCount = 0
        var updateCount = 0
        execute {
            val selectSource = arrayListOf<HttpTTS>()
            selectStatus.forEachIndexed { index, b ->
                if (b) {
                    var source = allSources[index]
                    val localSource = checkSources[index]
                    if (localSource == null) {
                        newCount++
                    } else {
                        // 已有条目按本地 id 覆盖更新（G16-02）
                        source = source.copy(id = localSource.id)
                        updateCount++
                    }
                    selectSource.add(source)
                }
            }
            appDb.httpTTSDao.insert(*selectSource.toTypedArray())
        }.onSuccess {
            val skipCount = selectStatus.count { !it }
            context.toastOnUi("新增 $newCount 条/更新 $updateCount 条/跳过 $skipCount 条")
        }.onFinally {
            finally.invoke()
        }
    }

    fun importSource(text: String) {
        execute {
            importSourceAwait(text.trim())
            uniqueBatchIds()
        }.onError {
            errorLiveData.postValue("ImportError:${it.localizedMessage}")
            AppLog.put("ImportError:${it.localizedMessage}", it)
        }.onSuccess {
            comparisonSource()
        }
    }

    private suspend fun importSourceAwait(text: String) {
        when {
            text.isJsonObject() -> {
                HttpTTS.fromJson(text).getOrThrow().let {
                    allSources.add(it)
                }
            }
            text.isJsonArray() ->
                HttpTTS.fromJsonArray(text).getOrThrow().let { items ->
                    allSources.addAll(items)
                }
            text.isAbsUrl() -> {
                importSourceUrl(text)
            }
            else -> throw NoStackTraceException(context.getString(R.string.wrong_format))
        }
    }

    private suspend fun importSourceUrl(url: String) {
        okHttpClient
            .newCallResponseBody {
                if (url.endsWith("#requestWithoutUA")) {
                    url(url.substringBeforeLast("#requestWithoutUA"))
                    header(AppConst.UA_NAME, "null")
                } else {
                    url(url)
                }
            }.decompressed()
            .text()
            .let {
                importSourceAwait(it)
            }
    }

    /**
     * 同批 id 唯一化（G16-01）：httpTTS 主键无 autoGenerate，无 id 的 JSON 数组同毫秒解析
     * 会得到相同默认 id，REPLACE 策略下同毫秒即整行覆盖；对为 0 或同批重复的 id 按
     * currentTimeMillis+index 重排，显式 id 且不重复的条目不受影响
     */
    private fun uniqueBatchIds() {
        val usedIds = hashSetOf<Long>()
        allSources.forEachIndexed { index, source ->
            if (source.id <= 0L || !usedIds.add(source.id)) {
                var newId = System.currentTimeMillis() + index
                while (!usedIds.add(newId)) {
                    newId++
                }
                allSources[index] = source.copy(id = newId)
            }
        }
    }

    private fun comparisonSource() {
        execute {
            val localSources = appDb.httpTTSDao.all
            allSources.forEach { source ->
                // 按 id + 业务键（name）判重（G16-02）：无 id 规则 get(id) 只会命中同毫秒错行
                val byId = localSources.firstOrNull { it.id == source.id }
                val local = byId ?: localSources.firstOrNull { it.name == source.name }
                checkSources.add(local)
                selectStatus.add(local == null)
            }
            successLiveData.postValue(allSources.size)
        }
    }
}
