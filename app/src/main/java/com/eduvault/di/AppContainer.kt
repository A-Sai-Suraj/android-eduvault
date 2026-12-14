package com.eduvault.di

import android.content.Context
import com.eduvault.data.local.EduVaultDatabase
import com.eduvault.data.local.UserPreferencesDataStore
import com.eduvault.data.remote.NetworkModule
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.DownloadRepository
import com.eduvault.data.repository.LibraryRepository
import com.eduvault.data.repository.NotesRepository
import okhttp3.OkHttpClient

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: EduVaultDatabase by lazy { EduVaultDatabase.create(appContext) }
    val preferencesDataStore: UserPreferencesDataStore by lazy { UserPreferencesDataStore(appContext) }
    val okHttpClient: OkHttpClient by lazy { NetworkModule.createOkHttpClient() }

    val academicRepository: AcademicRepository by lazy {
        AcademicRepository(
            context = appContext,
            academicDao = database.academicDao(),
            noteDao = database.noteDao(),
            bookmarkDao = database.bookmarkDao(),
            downloadDao = database.downloadDao(),
            activityDao = database.activityDao(),
            preferencesDataStore = preferencesDataStore,
            okHttpClient = okHttpClient,
        )
    }

    val notesRepository: NotesRepository by lazy {
        NotesRepository(noteDao = database.noteDao())
    }

    val libraryRepository: LibraryRepository by lazy {
        LibraryRepository(
            bookmarkDao = database.bookmarkDao(),
            activityDao = database.activityDao(),
        )
    }

    val downloadRepository: DownloadRepository by lazy {
        DownloadRepository(
            context = appContext,
            downloadDao = database.downloadDao(),
            academicDao = database.academicDao(),
            okHttpClient = okHttpClient,
        )
    }
}
