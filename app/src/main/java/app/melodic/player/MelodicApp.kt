package app.melodic.player

import android.app.Application
import app.melodic.player.audio.MelodicPlayerController
import app.melodic.player.data.DirectMusicRepository
import app.melodic.player.data.MelodicDatabase
import app.melodic.player.data.SettingsStore
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(app: MelodicApp) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val database: MelodicDatabase = MelodicDatabase(app)
    val settingsStore: SettingsStore = SettingsStore(app)
    val musicRepository: DirectMusicRepository = DirectMusicRepository(app, okHttpClient)
    val playerController: MelodicPlayerController = MelodicPlayerController(app, musicRepository)
}

class MelodicApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
