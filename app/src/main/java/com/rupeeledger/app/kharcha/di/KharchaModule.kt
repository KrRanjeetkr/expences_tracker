package com.rupeeledger.app.kharcha.di

import android.content.Context
import androidx.room.Room
import com.rupeeledger.app.kharcha.data.ClockProvider
import com.rupeeledger.app.kharcha.data.KharchaDatabase
import com.rupeeledger.app.kharcha.data.SystemClockProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object KharchaDatabaseModule {

    @Provides
    @Singleton
    fun provideKharchaDatabase(@ApplicationContext context: Context): KharchaDatabase =
        Room.databaseBuilder(
            context,
            KharchaDatabase::class.java,
            KharchaDatabase.DATABASE_NAME
        )
            // No destructive fallback: a schema change without a Migration must fail loudly in
            // testing rather than silently wipe every saved expense on a user's phone.
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class KharchaClockModule {

    @Binds
    @Singleton
    abstract fun bindClockProvider(impl: SystemClockProvider): ClockProvider
}
