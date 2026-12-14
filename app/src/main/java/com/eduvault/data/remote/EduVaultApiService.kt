package com.eduvault.data.remote

import com.eduvault.data.remote.dto.CatalogDto
import com.eduvault.data.remote.dto.HealthDto
import retrofit2.http.GET

interface EduVaultApiService {
    @GET("api/v1/health")
    suspend fun getHealth(): HealthDto

    @GET("api/v1/catalog")
    suspend fun getCatalog(): CatalogDto
}
