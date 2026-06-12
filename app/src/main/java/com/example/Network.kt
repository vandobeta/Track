package com.example

import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import com.squareup.moshi.Moshi

object Network {
    private val moshi = Moshi.Builder().build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://flespi.io")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val flespiApi: FlespiApi = retrofit.create(FlespiApi::class.java)
}
