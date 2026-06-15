package com.swaas.mapmyindia_poc

import com.mappls.sdk.services.api.OnResponseCallback
import com.mappls.sdk.services.api.PlaceResponse
import com.mappls.sdk.services.api.reversegeocode.MapplsReverseGeoCode
import com.mappls.sdk.services.api.reversegeocode.MapplsReverseGeoCodeManager

class GeocodeRepository {

    fun getAddress(
        lat: Double,
        lng: Double,
        callback: (String) -> Unit
    ) {

        val reverseGeoCode = MapplsReverseGeoCode.builder()
            .setLocation(lat, lng)
            .build()

        MapplsReverseGeoCodeManager
            .newInstance(reverseGeoCode)
            .call(object : OnResponseCallback<PlaceResponse> {

                override fun onSuccess(response: PlaceResponse?) {

                    val address =
                        response?.places
                            ?.firstOrNull()
                            ?.formattedAddress
                            ?: "Unknown Location"

                    callback(address)
                }

                override fun onError(
                    code: Int,
                    message: String?
                ) {
                    callback("Address unavailable")
                }
            })
    }
}