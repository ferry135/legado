package io.legado.app.help.source

import io.legado.app.constant.AppLog
import io.legado.app.data.entities.BaseSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.CacheManager
import io.legado.app.help.IntentData
import io.legado.app.ui.association.VerificationCodeActivity
import io.legado.app.ui.browser.WebViewActivity
import io.legado.app.utils.isMainThread
import io.legado.app.utils.startActivity
import splitties.init.appCtx
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.LockSupport
import kotlin.time.Duration.Companion.minutes

/**
 * 源验证
 */
object SourceVerificationHelp {
    private val waitTime = 1.minutes.inWholeNanoseconds
    private val successCacheTTL = 5.minutes.inWholeMilliseconds

    // G21-04：会话级验证结果缓存（sourceKey → imageUrl → 结果+过期时间），
    // 预加载/连续翻页命中缓存直接返回，不再连环弹出验证码对话框
    // 用 ConcurrentHashMap：正文加载线程的作废/续期与等待用户输入的线程并发访问
    private val successResultCache =
        ConcurrentHashMap<String, ConcurrentHashMap<String, Pair<String, Long>>>()

    private fun getVerificationResultKey(source: BaseSource) = getVerificationResultKey(source.getKey())

    private fun getVerificationResultKey(sourceKey: String) = "${sourceKey}_verificationResult"

    /**
     * G21-04：作废某源已缓存的验证结果。
     * 正文加载失败说明本次验证码可能无效（输错/过期），此时必须作废缓存，
     * 否则后续章节会静默复用同一个错误验证码、无法重新输码。
     */
    fun invalidateResult(sourceKey: String) {
        if (successResultCache.remove(sourceKey) != null) {
            AppLog.putDebug("验证结果缓存已作废:$sourceKey")
        }
    }

    /**
     * G21-04：正文加载成功，确认本次验证码有效，续期缓存有效期
     */
    fun confirmResult(sourceKey: String) {
        val cache = successResultCache[sourceKey] ?: return
        val expireAt = System.currentTimeMillis() + successCacheTTL
        cache.keys.toList().forEach { key ->
            val result = cache[key]?.first ?: return@forEach
            cache[key] = result to expireAt
        }
    }

    /**
     * 获取书源验证结果
     * 图片验证码 防爬 滑动验证码 点击字符 等等
     */
    @Synchronized
    fun getVerificationResult(
        source: BaseSource?,
        url: String,
        title: String,
        useBrowser: Boolean,
        refetchAfterSuccess: Boolean = true,
    ): String {
        source
            ?: throw NoStackTraceException("getVerificationResult parameter source cannot be null")
        require(url.length < 64 * 1024) { "getVerificationResult parameter url too long" }
        check(!isMainThread) { "getVerificationResult must be called on a background thread" }

        val sourceKey = source.getKey()
        successResultCache[sourceKey]?.get(url)?.let { (result, expireAt) ->
            if (System.currentTimeMillis() < expireAt) {
                AppLog.putDebug("验证结果缓存命中:${source.getTag()}")
                return result
            }
            successResultCache[sourceKey]?.remove(url)
        }

        clearResult(source.getKey())

        if (!useBrowser) {
            appCtx.startActivity<VerificationCodeActivity> {
                putExtra("imageUrl", url)
                putExtra("sourceOrigin", source.getKey())
                putExtra("sourceName", source.getTag())
                putExtra("sourceType", source.getSourceType())
                IntentData.put(getVerificationResultKey(source), Thread.currentThread())
            }
        } else {
            startBrowser(source, url, title, true, refetchAfterSuccess)
        }

        var waitUserInput = false
        while (getResult(source.getKey()) == null) {
            if (!waitUserInput) {
                AppLog.putDebug("等待返回验证结果...")
                waitUserInput = true
            }
            LockSupport.parkNanos(this, waitTime)
        }

        val result =
            getResult(source.getKey())!!.let {
                it.ifBlank {
                    throw NoStackTraceException("验证结果为空")
                }
            }
        // G21-04：缓存本次结果（取消/失败为空串，不缓存）；
        // 若随后正文加载失败（验证码无效），由 invalidateResult 作废缓存并重新弹窗
        val successCache = successResultCache.getOrPut(sourceKey) { ConcurrentHashMap() }
        successCache[url] = result to (System.currentTimeMillis() + successCacheTTL)
        return result
    }

    /**
     * 启动内置浏览器
     * @param saveResult 保存网页源代码到数据库
     */
    fun startBrowser(
        source: BaseSource?,
        url: String,
        title: String,
        saveResult: Boolean? = false,
        refetchAfterSuccess: Boolean? = true,
    ) {
        source ?: throw NoStackTraceException("startBrowser parameter source cannot be null")
        require(url.length < 64 * 1024) { "startBrowser parameter url too long" }
        appCtx.startActivity<WebViewActivity> {
            putExtra("title", title)
            putExtra("url", url)
            putExtra("sourceOrigin", source.getKey())
            putExtra("sourceName", source.getTag())
            putExtra("sourceType", source.getSourceType())
            putExtra("sourceVerificationEnable", saveResult)
            putExtra("refetchAfterSuccess", refetchAfterSuccess)
            IntentData.put(getVerificationResultKey(source), Thread.currentThread())
        }
    }

    fun checkResult(sourceKey: String) {
        getResult(sourceKey) ?: setResult(sourceKey, "")
        val thread = IntentData.get<Thread>(getVerificationResultKey(sourceKey))
        LockSupport.unpark(thread)
    }

    fun setResult(
        sourceKey: String,
        result: String?,
    ) {
        CacheManager.putMemory(getVerificationResultKey(sourceKey), result ?: "")
    }

    fun getResult(sourceKey: String): String? = CacheManager.get(getVerificationResultKey(sourceKey))

    fun clearResult(sourceKey: String) {
        CacheManager.delete(getVerificationResultKey(sourceKey))
    }
}
