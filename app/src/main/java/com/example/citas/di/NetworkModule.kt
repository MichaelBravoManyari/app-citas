package com.example.citas.di

import com.example.citas.data.remote.RoutesApiService
import com.example.citas.data.repository.RouteRepositoryImpl
import com.example.citas.domain.repository.RouteRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private const val ROUTES_API_BASE_URL = "https://routes.googleapis.com/"

/**
 * Hilt module providing network-layer singletons.
 *
 * Separation of concerns:
 * - [NetworkModule] provides OkHttp + Retrofit + [RoutesApiService].
 * - [RouteBindingsModule] binds the concrete [RouteRepositoryImpl] to the
 *   [RouteRepository] interface so use-cases depend only on the abstraction.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
            .build()

    @Provides
    @Singleton
    fun provideRoutesRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(ROUTES_API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideRoutesApiService(retrofit: Retrofit): RoutesApiService =
        retrofit.create(RoutesApiService::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RouteBindingsModule {

    @Binds
    @Singleton
    abstract fun bindRouteRepository(
        impl: RouteRepositoryImpl
    ): RouteRepository
}