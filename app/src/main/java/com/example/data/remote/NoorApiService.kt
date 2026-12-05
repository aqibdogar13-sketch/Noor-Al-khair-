package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

interface NoorApiService {

    @GET("health")
    suspend fun health(): Response<HealthDto>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): Response<AuthResponseDto>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<AuthResponseDto>

    @GET("api/orders")
    suspend fun getOrders(): Response<OrdersResponseDto>

    @POST("api/orders")
    suspend fun createOrder(@Body request: CreateOrderRequestDto): Response<OrderEnvelopeDto>

    @GET("api/orders/{id}")
    suspend fun getOrderById(@Path("id") id: String): Response<OrderEnvelopeDto>

    @PATCH("api/orders/{id}/assign")
    suspend fun assignDriver(
        @Path("id") id: String,
        @Body request: AssignDriverRequestDto
    ): Response<OrderEnvelopeDto>

    @PATCH("api/orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") id: String,
        @Body request: UpdateStatusRequestDto
    ): Response<OrderEnvelopeDto>

    @POST("api/orders/{id}/verify-delivery")
    suspend fun verifyDelivery(
        @Path("id") id: String,
        @Body request: VerifyDeliveryRequestDto
    ): Response<OrderEnvelopeDto>

    @GET("api/drivers")
    suspend fun getDrivers(): Response<DriversResponseDto>

    @GET("api/branches")
    suspend fun getBranches(): Response<BranchesResponseDto>

    @GET("api/admin/summary")
    suspend fun getAdminSummary(): Response<AdminSummaryDto>
}

object NetworkClient {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    fun createService(baseUrl: String, tokenProvider: () -> String?): NoorApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val authInterceptor = Interceptor { chain ->
            val token = tokenProvider()
            val reqBuilder = chain.request().newBuilder()
                .header("Accept", "application/json")
            if (!token.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $token")
            }
            chain.proceed(reqBuilder.build())
        }

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .build()

        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NoorApiService::class.java)
    }
}
