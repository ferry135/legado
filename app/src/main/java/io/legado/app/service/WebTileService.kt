package io.legado.app.service

import android.app.Dialog
import android.app.ForegroundServiceStartNotAllowedException
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.WindowManager.BadTokenException
import androidx.annotation.RequiresApi
import io.legado.app.R
import io.legado.app.constant.IntentAction
import io.legado.app.utils.printOnDebug

/**
 * web服务快捷开关
 */
@RequiresApi(Build.VERSION_CODES.N)
class WebTileService : TileService() {
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        try {
            when (intent?.action) {
                IntentAction.start ->
                    qsTile?.run {
                        state = Tile.STATE_ACTIVE
                        upTileInfo(this)
                        updateTile()
                    }

                IntentAction.stop ->
                    qsTile?.run {
                        state = Tile.STATE_INACTIVE
                        upTileInfo(this)
                        updateTile()
                    }
            }
        } catch (e: Exception) {
            e.printOnDebug()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.run {
            // 以服务实际运行状态刷新磁贴
            state =
                if (WebService.isServiceRunning()) {
                    Tile.STATE_ACTIVE
                } else {
                    Tile.STATE_INACTIVE
                }
            upTileInfo(this)
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (WebService.isRun) {
            val instanceId = WebService.instanceId()
            WebService.stop(this)
            // stop可能未生效 延迟确认同一服务实例仍存活时重发一次
            mainHandler.postDelayed({
                if (WebService.instanceId() == instanceId && WebService.isServiceRunning()) {
                    WebService.stop(this)
                }
            }, 500)
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val dialog = Dialog(this, R.style.AppTheme_Transparent)
                dialog.setOnShowListener {
                    try {
                        WebService.startForeground(this)
                    } catch (e: ForegroundServiceStartNotAllowedException) {
                        e.printStackTrace()
                    }
                    dialog.dismiss()
                }
                try {
                    showDialog(dialog)
                } catch (e: BadTokenException) {
                    e.printStackTrace()
                }
            } else {
                WebService.start(this)
            }
        }
    }

    /**
     * 刷新磁贴标题与状态副标题
     */
    private fun upTileInfo(tile: Tile) {
        tile.label = getString(R.string.web_tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle =
                if (tile.state == Tile.STATE_ACTIVE && WebService.hostAddress.isNotBlank()) {
                    getString(
                        R.string.web_tile_subtitle_running,
                        WebService.hostAddress.substringAfter("://"),
                    )
                } else {
                    getString(R.string.web_tile_subtitle_stopped)
                }
        }
    }
}
