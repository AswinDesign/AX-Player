package app.axplayer.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import app.axplayer.database.converters.NetworkProtocolConverter
import app.axplayer.database.dao.NetworkConnectionDao
import app.axplayer.database.dao.PlaybackStateDao
import app.axplayer.database.dao.PlaylistDao
import app.axplayer.database.dao.RecentlyPlayedDao
import app.axplayer.database.dao.VideoMetadataDao
import app.axplayer.database.entities.PlaybackStateEntity
import app.axplayer.database.entities.PlaylistEntity
import app.axplayer.database.entities.PlaylistItemEntity
import app.axplayer.database.entities.RecentlyPlayedEntity
import app.axplayer.database.entities.VideoMetadataEntity
import app.axplayer.domain.network.NetworkConnection

@Database(
  entities = [
    PlaybackStateEntity::class,
    RecentlyPlayedEntity::class,
    VideoMetadataEntity::class,
    NetworkConnection::class,
    PlaylistEntity::class,
    PlaylistItemEntity::class,
  ],
  version = 8,
  exportSchema = true,
)
@TypeConverters(NetworkProtocolConverter::class)
abstract class AxPlayerDatabase : RoomDatabase() {
  abstract fun videoDataDao(): PlaybackStateDao

  abstract fun recentlyPlayedDao(): RecentlyPlayedDao

  abstract fun videoMetadataDao(): VideoMetadataDao

  abstract fun networkConnectionDao(): NetworkConnectionDao

  abstract fun playlistDao(): PlaylistDao
}
