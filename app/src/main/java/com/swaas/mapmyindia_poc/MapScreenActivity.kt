package com.swaas.mapmyindia_poc

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.mappls.sdk.maps.MapView
import com.mappls.sdk.maps.MapplsMap
import com.mappls.sdk.maps.OnMapReadyCallback
import com.mappls.sdk.maps.Style
import com.mappls.sdk.maps.annotations.MarkerOptions
import com.mappls.sdk.maps.camera.CameraUpdateFactory
import com.mappls.sdk.maps.geometry.LatLng
import com.mappls.sdk.maps.location.LocationComponentActivationOptions
import com.mappls.sdk.maps.location.engine.LocationEngineCallback
import com.mappls.sdk.maps.location.engine.LocationEngineResult
import com.mappls.sdk.maps.location.modes.CameraMode
import com.mappls.sdk.maps.location.modes.RenderMode
import com.mappls.sdk.plugins.places.autocomplete.PlaceAutocomplete
import com.mappls.sdk.services.api.OnResponseCallback
import com.mappls.sdk.services.api.PlaceResponse
import com.mappls.sdk.services.api.reversegeocode.MapplsReverseGeoCode

class MapScreenActivity : AppCompatActivity(), OnMapReadyCallback {
    lateinit var mapView: MapView
    private var mapplsMap: MapplsMap? = null
    private val LOCATION_PERMISSION_REQUEST = 1001
    lateinit var fabCurrentLocation: FloatingActionButton
    private lateinit var etSearch: EditText
    private lateinit var tvAddress: TextView
    private lateinit var geocodeRepository: GeocodeRepository
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_map_screen)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        mapView = findViewById(R.id.mapView)
        fabCurrentLocation = findViewById(R.id.fabCurrentLocation)
        mapView.onCreate(savedInstanceState)
        geocodeRepository = GeocodeRepository()
        mapView.getMapAsync(this) // Request map asynchronously and set the callback
        requestLocationPermission()
        tvAddress = findViewById(R.id.tvAddress)
//        etSearch = findViewById(R.id.etSearch)

//        etSearch.setOnClickListener {
//
//            launchPlaceAutocomplete()
//        }
        fabCurrentLocation.setOnClickListener {
            mapplsMap?.locationComponent?.lastKnownLocation?.let { location ->

                mapplsMap?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(location.latitude, location.longitude),
                        16.0
                    ),
                    1000
                )
            }
        }
    }

    private fun launchPlaceAutocomplete() {

        val intent =
            PlaceAutocomplete.IntentBuilder()
                .build(this)

        placeAutocompleteLauncher.launch(intent)
    }

    private val placeAutocompleteLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val data = result.data

                Log.d("MAPPLS", "Place Selected")

                // We'll process selected place here
            }
        }

    private fun requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
        }
    }

    private fun enableCurrentLocation(style: Style) {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e("MAPPLS", "Location permission not granted")
            return
        }

        val locationComponent = mapplsMap?.locationComponent ?: return

        val activationOptions =
            LocationComponentActivationOptions.builder(this, style)
                .build()

        locationComponent.activateLocationComponent(activationOptions)

        locationComponent.isLocationComponentEnabled = true
        locationComponent.renderMode = RenderMode.COMPASS

        // Don't use TRACKING initially
        locationComponent.cameraMode = CameraMode.NONE

        locationComponent.locationEngine?.getLastLocation(
            object : LocationEngineCallback<LocationEngineResult> {

                override fun onSuccess(result: LocationEngineResult) {

                    val location = result.lastLocation ?: return

                    val userLocation = LatLng(
                        location.latitude,
                        location.longitude
                    )

                    mapplsMap?.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            userLocation,
                            16.0
                        ),
                        1500
                    )
                }

                override fun onFailure(exception: Exception) {
                    Log.e(
                        "MAPPLS",
                        "Failed to get location: ${exception.message}"
                    )
                }
            }
        )
    }
    private fun moveToCurrentLocation() {

        val location =
            mapplsMap?.locationComponent?.lastKnownLocation

        location?.let {

            val latLng = LatLng(
                it.latitude,
                it.longitude
            )

            mapplsMap?.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    latLng,
                    15.0
                )
            )
        }
        val marker = MarkerOptions()
            .position(
                LatLng(
                    location?.latitude ?: 0.0,
                    location?.longitude ?: 0.0
                )
            )
            .title("My Location")

        mapplsMap?.addMarker(marker)
    }

    override fun onMapReady(map: MapplsMap) {
        mapplsMap = map
        map.getStyle { style ->
            enableCurrentLocation(style)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            print("Moving to current location...")
            moveToCurrentLocation()
        }, 2000)
    }
    // Lifecycle methods for MapView - Important to handle activity lifecycle
    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }
    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }
    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }
    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }
    override fun onDestroy() {
        super.onDestroy()
        mapView.onDestroy()
    }
    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }

    override fun onMapError(p0: Int, p1: String?) {
        TODO("Not yet implemented")
    }

    private fun reverseGeocode(lat: Double, lng: Double) {

        geocodeRepository.getAddress(lat, lng) { address ->

            runOnUiThread {
                tvAddress.text = address
            }
        }
    }
}