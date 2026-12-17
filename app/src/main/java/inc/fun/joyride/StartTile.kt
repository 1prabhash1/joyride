package inc.`fun`.joyride

import android.service.quicksettings.TileService

class StartTile : TileService() {
    override fun onClick() {
        if (isLocked) unlockAndRun { launch() } else launch()
    }

    private fun launch() {
        startActivityAndCollapse(StartWidget.startIntent(this))
    }
}
