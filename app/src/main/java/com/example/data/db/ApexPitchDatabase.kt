package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LeagueEntity::class,
        TeamEntity::class,
        PlayerEntity::class,
        SaveSlotEntity::class,
        StandingEntity::class,
        FixtureEntity::class,
        CupFixtureEntity::class,
        YouthProspectEntity::class,
        LedgerEntryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ApexPitchDatabase : RoomDatabase() {
    abstract fun leagueDao(): LeagueDao
    abstract fun teamDao(): TeamDao
    abstract fun playerDao(): PlayerDao
    abstract fun careerDao(): CareerDao

    companion object {
        @Volatile
        private var INSTANCE: ApexPitchDatabase? = null

        fun getInstance(context: Context): ApexPitchDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApexPitchDatabase::class.java,
                    "apex_pitch_offline.db",
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
