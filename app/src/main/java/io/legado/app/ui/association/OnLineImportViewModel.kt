package io.legado.app.ui.association

import android.app.Application
import androidx.core.net.toUri
import io.legado.app.R
import io.legado.app.constant.AppConst
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.http.decompressed
import io.legado.app.help.http.newCallResponseBody
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.http.text
import io.legado.app.utils.FileUtils
import io.legado.app.utils.externalCache
import okhttp3.MediaType.Companion.toMediaType
import splitties.init.appCtx

class OnLineImportViewModel(
    app: Application,
) : BaseAssociationViewModel(app) {
    fun getText(
        url: String,
        success: (text: String) -> Unit,
    ) {
        execute {
            okHttpClient
                .newCallResponseBody {
                    if (url.endsWith("#requestWithoutUA")) {
                        url(url.substringBeforeLast("#requestWithoutUA"))
                        header(AppConst.UA_NAME, "null")
                    } else {
                        url(url)
                    }
                }.decompressed()
                .text("utf-8")
        }.onSuccess {
            success.invoke(it)
        }.onError {
            errorLive.postValue(
                it.localizedMessage ?: context.getString(R.string.unknown_error),
            )
        }
    }

    fun getBytes(
        url: String,
        success: (bytes: ByteArray) -> Unit,
    ) {
        execute {
            okHttpClient
                .newCallResponseBody {
                    if (url.endsWith("#requestWithoutUA")) {
                        url(url.substringBeforeLast("#requestWithoutUA"))
                        header(AppConst.UA_NAME, "null")
                    } else {
                        url(url)
                    }
                }.bytes()
        }.onSuccess {
            success.invoke(it)
        }.onError {
            errorLive.postValue(
                it.localizedMessage ?: context.getString(R.string.unknown_error),
            )
        }
    }

    fun importReadConfig(
        bytes: ByteArray,
        finally: (title: String, msg: String) -> Unit,
    ) {
        execute {
            val config = ReadBookConfig.import(bytes)
            // 同名方案替换、否则追加，并落盘持久化（G25-08：原先只改内存且 add 误写在循环体内）
            val index = ReadBookConfig.configList.indexOfFirst { it.name == config.name }
            if (index >= 0) {
                ReadBookConfig.configList[index] = config
            } else {
                ReadBookConfig.configList.add(config)
            }
            ReadBookConfig.save()
            config.name
        }.onSuccess {
            finally.invoke(context.getString(R.string.success), "导入排版成功")
        }.onError {
            finally.invoke(
                context.getString(R.string.error),
                it.localizedMessage ?: context.getString(R.string.unknown_error),
            )
        }
    }

    fun determineType(
        url: String,
        finally: (title: String, msg: String) -> Unit,
    ) {
        execute {
            val rs =
                okHttpClient.newCallResponseBody {
                    if (url.endsWith("#requestWithoutUA")) {
                        url(url.substringBeforeLast("#requestWithoutUA"))
                        header(AppConst.UA_NAME, "null")
                    } else {
                        url(url)
                    }
                }
            when (rs.contentType()) {
                "application/zip".toMediaType(),
                "application/octet-stream".toMediaType(),
                -> {
                    importReadConfig(rs.bytes(), finally)
                }
                else -> {
                    val inputStream = rs.byteStream()
                    val file =
                        FileUtils.createFileIfNotExist(
                            appCtx.externalCache,
                            "download",
                            "scheme_import_cache.json",
                        )
                    file.outputStream().use { out ->
                        inputStream.use {
                            it.copyTo(out)
                        }
                    }
                    importJson(file.toUri())
                }
            }
        }
    }
}
