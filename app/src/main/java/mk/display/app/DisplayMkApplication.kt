package mk.display.app

import android.app.Application
import androidx.room.Room
import mk.display.app.data.TvRepository
import mk.display.app.data.local.AppDatabase
import mk.display.app.data.remote.Network
import mk.display.app.ui.CompareStore

/**
 * One repository for the whole app, built by hand. A dependency injection
 * framework would earn its keep in a larger app; here it would only add a
 * build step.
 */
class DisplayMkApplication : Application() {

    lateinit var repository: TvRepository
        private set

    /*
     * The compare tray lives here, not in the composition: there it was lost
     * whenever the activity was recreated, which a display.mk link, a rotation
     * or a switch to dark mode all do.
     */
    val compareStore = CompareStore()

    override fun onCreate() {
        super.onCreate()

        val database = Room.databaseBuilder(this, AppDatabase::class.java, "display-mk.db")
            .fallbackToDestructiveMigration()
            .build()

        repository = TvRepository(
            api = Network.create(),
            cache = database.cacheDao(),
            saved = database.savedTvDao(),
        )
    }
}
