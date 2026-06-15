package com.swaas.mapmyindia_poc

import android.Manifest
import android.R.id.icon
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.mappls.sdk.geojson.LineString
import com.mappls.sdk.geojson.Point
import com.mappls.sdk.maps.MapView
import com.mappls.sdk.maps.MapplsMap
import com.mappls.sdk.maps.OnMapReadyCallback
import com.mappls.sdk.maps.Style
import com.mappls.sdk.maps.annotations.IconFactory
import com.mappls.sdk.maps.annotations.Marker
import com.mappls.sdk.maps.annotations.MarkerOptions
import com.mappls.sdk.maps.camera.CameraUpdateFactory
import com.mappls.sdk.maps.geometry.LatLng
import com.mappls.sdk.maps.geometry.LatLngBounds
import com.mappls.sdk.maps.location.LocationComponentActivationOptions
import com.mappls.sdk.maps.location.engine.LocationEngineCallback
import com.mappls.sdk.maps.location.engine.LocationEngineResult
import com.mappls.sdk.maps.location.modes.CameraMode
import com.mappls.sdk.maps.location.modes.RenderMode
import com.mappls.sdk.maps.style.layers.LineLayer
import com.mappls.sdk.maps.style.layers.PropertyFactory.lineColor
import com.mappls.sdk.maps.style.layers.PropertyFactory.lineWidth
import com.mappls.sdk.maps.style.sources.GeoJsonSource
import com.mappls.sdk.plugins.places.autocomplete.PlaceAutocomplete
import com.mappls.sdk.services.api.OnResponseCallback
import com.mappls.sdk.services.api.PlaceResponse
import com.mappls.sdk.services.api.directions.MapplsDirectionManager
import com.mappls.sdk.services.api.directions.MapplsDirections
import com.mappls.sdk.services.api.directions.models.DirectionsResponse
import com.mappls.sdk.services.api.reversegeocode.MapplsReverseGeoCode
import com.mappls.sdk.services.api.reversegeocode.MapplsReverseGeoCodeManager
import timber.log.Timber

class MainActivity : AppCompatActivity(), OnMapReadyCallback {
    private var driverCarBitmap: Bitmap? = null
    private var driverMarker: Marker? = null
    private var driverHandler = Handler(Looper.getMainLooper())
    private var currentDistanceKm = 0.0
    private var currentDurationMin = 0.0
    lateinit var mapView: MapView
    private var mapplsMap: MapplsMap? = null
    private val LOCATION_PERMISSION_REQUEST = 1001
    lateinit var fabCurrentLocation: FloatingActionButton
    private lateinit var fabDirection: FloatingActionButton
    private var destinationLatLng: LatLng? = null
    private var destinationName: String = "Destination"
    private lateinit var etSearch: EditText
    private var doubleBackToExitPressedOnce = false
    private lateinit var cardRouteInfo: MaterialCardView
    private lateinit var tvDestination: TextView
    private lateinit var tvRouteInfo: TextView
    private lateinit var tvViewSteps: TextView
    private var currentRoutePoints: List<LatLng> = emptyList()
    private val routeSteps = ArrayList<RouteStepModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        mapView = findViewById(R.id.mapView)
        fabCurrentLocation = findViewById(R.id.fabCurrentLocation)
        fabDirection = findViewById(R.id.fabDirection)
        cardRouteInfo = findViewById(R.id.cardRouteInfo)
        tvDestination = findViewById(R.id.tvDestination)
        tvRouteInfo = findViewById(R.id.tvRouteInfo)
        tvViewSteps = findViewById(R.id.tvViewSteps)
        etSearch = findViewById(R.id.etSearch)

        mapView.onCreate(savedInstanceState)
        mapView.getMapAsync(this) // Request map asynchronously and set the callback

        requestLocationPermission()

        etSearch.setOnClickListener {
            launchPlaceAutocomplete()
        }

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

        fabDirection.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    DirectionActivity::class.java
                )
            )
        }

        cardRouteInfo.setOnClickListener {
//            showRouteStepsDialog()
            showPinDetailsBottomSheet()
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

            if (result.resultCode == RESULT_OK && result.data != null) {

                val place =
                    PlaceAutocomplete.getPlace(result.data)

                val lat = place.latitude
                val lng = place.longitude

                if (lat != null && lng != null) {

                    val selectedLatLng = LatLng(lat, lng)

                    destinationLatLng = selectedLatLng
                    destinationName =
                        place.placeName ?: place.placeAddress ?: "Selected Destination"

                    etSearch.setText(destinationName)

                    showDestinationMarker(
                        selectedLatLng,
                        destinationName
                    )
                    calculateRouteWithLiveDestination()
                    Timber.tag("PLACE").d("Selected: $destinationName, $lat, $lng")
                } else {
                    Timber.tag("PLACE").e("Invalid place data")
                }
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
            Timber.tag("MAPPLS").e("Location permission not granted")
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
                    Timber.tag("MAPPLS").e("Failed to get location: ${exception.message}")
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
        // Map is ready to be used!
        mapplsMap = map
        map.addOnMapClickListener { latLng ->

            destinationLatLng = latLng
            destinationName = "Selected Destination"

            showDestinationMarker(latLng, destinationName)
            getAddressFromLatLng(latLng){address->
                destinationName = address ?: destinationName
                etSearch.setText(destinationName)
                calculateRouteWithLiveDestination()
                showDestinationMarker(latLng, destinationName)
            }
            true
        }
        map.getStyle { style ->
            enableCurrentLocation(style)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            print("Moving to current location...")
            moveToCurrentLocation()
        }, 2000)
    }

    private fun calculateRouteWithLiveDestination() {

        val currentLocation =
            mapplsMap?.locationComponent?.lastKnownLocation

        if (currentLocation == null) {
            Timber.tag("ROUTE").e("Current location not available")
            return
        }

        val destinationLatLng = destinationLatLng

        if (destinationLatLng == null) {
            Timber.tag("ROUTE").e("Please select destination first")
            return
        }

        val origin = Point.fromLngLat(
            currentLocation.longitude,
            currentLocation.latitude
        )

        val destination = Point.fromLngLat(
            destinationLatLng.longitude,
            destinationLatLng.latitude
        )

        val directions = MapplsDirections.builder()
            .origin(origin)
            .destination(destination)
            .overview("full")
            .geometries("polyline6")
            .steps(true)
            .alternatives(false)
            .build()

        MapplsDirectionManager
            .newInstance(directions)
            .call(object : OnResponseCallback<DirectionsResponse> {

                override fun onSuccess(response: DirectionsResponse?) {

                    val route = response
                        ?.routes()
                        ?.firstOrNull()

                    if (route == null) {
                        Timber.tag("ROUTE").e("No route found")
                        return
                    }

                    val distanceKm = (route.distance() ?: 0.0) / 1000
                    val durationMin = (route.duration() ?: 0.0) / 60

                    currentDistanceKm = distanceKm
                    currentDurationMin = durationMin

                    Timber.tag("ROUTE").d("Live Distance = $distanceKm KM")
                    Timber.tag("ROUTE").d("Live Duration = $durationMin MIN")

                    val geometry = route.geometry()

                    if (!geometry.isNullOrEmpty()) {
                        drawRouteOnMap(geometry)
                    }

                    showDestinationMarker(
                        destinationLatLng,
                        destinationName
                    )

                    routeSteps.clear()

                    route.legs()?.firstOrNull()?.steps()?.forEach { step ->

                        val maneuver = step.maneuver()

                        val type = maneuver?.type() ?: ""
                        val modifier = maneuver?.modifier() ?: ""

                        val instruction =
                            when {
                                type == "depart" -> "Start"
                                type == "arrive" -> "Arrive at destination"
                                modifier.isNotEmpty() -> "${type.replaceFirstChar { it.uppercase() }} $modifier"
                                else -> type.replaceFirstChar { it.uppercase() }
                            }

                        val roadName =
                            if (!step.name().isNullOrEmpty()) {
                                step.name()
                            } else {
                                "Unnamed road"
                            }

                        val distance =
                            String.format("%.0f m", step.distance() ?: 0.0)

                        val duration =
                            String.format("%.0f mins", ((step.duration() ?: 0.0) / 60))

                        routeSteps.add(
                            RouteStepModel(
                                instruction = instruction,
                                roadName = roadName,
                                distance = distance,
                                duration = duration
                            )
                        )
                    }

                    showRouteInfo(
                        destinationName,
                        distanceKm,
                        durationMin
                    )
                    spawnDriver()
                    moveDriverToPickup()
                }

                override fun onError(
                    code: Int,
                    message: String?
                ) {
                    Timber.tag("ROUTE").e("$code : $message")
                }
            })
    }

    private fun moveDriverToPickup() {

        val pickup =
            mapplsMap?.locationComponent?.lastKnownLocation
                ?: return

        val marker =
            driverMarker
                ?: return

        driverHandler.removeCallbacksAndMessages(null)

        val runnable =
            object : Runnable {

                override fun run() {

                    val oldPosition = marker.position

                    val newLat =
                        oldPosition.latitude +
                                (pickup.latitude - oldPosition.latitude) * 0.1

                    val newLng =
                        oldPosition.longitude +
                                (pickup.longitude - oldPosition.longitude) * 0.1

                    val newPosition =
                        LatLng(newLat, newLng)

                    val bearing =
                        getBearing(
                            oldPosition,
                            newPosition
                        )

                    driverCarBitmap?.let { bitmap ->

                        val rotatedBitmap =
                            rotateBitmap(
                                bitmap,
                                bearing
                            )

                        val rotatedIcon =
                            IconFactory
                                .getInstance(this@MainActivity)
                                .fromBitmap(rotatedBitmap)

                        marker.icon = rotatedIcon
                    }

                    marker.position = newPosition

                    val reached =
                        Math.abs(pickup.latitude - newLat) < 0.0001 &&
                                Math.abs(pickup.longitude - newLng) < 0.0001

                    if (!reached) {
                        driverHandler.postDelayed(
                            this,
                            700
                        )
                    } else {
                        Log.d("DRIVER", "Driver reached pickup")
                    }
                }
            }

        driverHandler.post(runnable)
    }
    @SuppressLint("DefaultLocale")
    private fun showRouteInfo(
        destination: String,
        distanceKm: Double,
        durationMin: Double
    ) {
        tvDestination.text = destination

        tvRouteInfo.text =
            String.format(
                "%.1f KM • %.0f mins",
                distanceKm,
                durationMin
            )

        cardRouteInfo.visibility = View.VISIBLE
    }

    private fun showPinDetailsBottomSheet() {

        val dialog =
            BottomSheetDialog(this)

        val view =
            layoutInflater.inflate(
                R.layout.bottom_sheet_pin_details,
                null
            )

        val tvPinAddress =
            view.findViewById<TextView>(R.id.tvPinAddress)

        val tvCoordinates =
            view.findViewById<TextView>(R.id.tvCoordinates)

        val tvDistanceEta =
            view.findViewById<TextView>(R.id.tvDistanceEta)

        val btnNavigate =
            view.findViewById<Button>(R.id.btnNavigate)

        val btnSteps =
            view.findViewById<Button>(R.id.btnSteps)

        tvPinAddress.text = destinationName

        destinationLatLng?.let {

            tvCoordinates.text =
                "Lat : ${it.latitude}\nLng : ${it.longitude}"
        }

        tvDistanceEta.text =
            String.format(
                "%.1f KM • %.0f mins",
                currentDistanceKm,
                currentDurationMin
            )

        btnSteps.setOnClickListener {

            dialog.dismiss()

            showRouteStepsDialog()
        }

        btnNavigate.setOnClickListener {

            /*dialog.dismiss()

            startActivity(
                Intent(
                    this,
                    DirectionActivity::class.java
                )
            )*/
            val dest = destinationLatLng ?: return@setOnClickListener
            val current = mapplsMap?.locationComponent?.lastKnownLocation
                ?: return@setOnClickListener

            val intent = Intent(this, DirectionActivity::class.java).apply {
                putExtra("origin_lat", current.latitude)
                putExtra("origin_lng", current.longitude)
                putExtra("dest_lat", dest.latitude)
                putExtra("dest_lng", dest.longitude)
                putExtra("dest_name", destinationName)
            }

            dialog.dismiss()
            startActivity(intent)
        }

        dialog.setContentView(view)

        dialog.show()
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

    private fun drawRouteOnMap(encodedGeometry: String) {

        val lineString = LineString.fromPolyline(
            encodedGeometry,
            6
        )

        currentRoutePoints =
            lineString.coordinates().map {
                LatLng(
                    it.latitude(),
                    it.longitude()
                )
            }

        mapplsMap?.getStyle { style ->

            try {
                if (style.getLayer("route-layer") != null) {
                    style.removeLayer("route-layer")
                }

                if (style.getSource("route-source") != null) {
                    style.removeSource("route-source")
                }
            } catch (e: Exception) {
                Timber.tag("ROUTE").e("Remove old route failed: ${e.message}")
            }

            Handler(Looper.getMainLooper()).postDelayed({

                style.addSource(
                    GeoJsonSource(
                        "route-source",
                        lineString
                    )
                )

                style.addLayer(
                    LineLayer(
                        "route-layer",
                        "route-source"
                    ).withProperties(
                        lineColor("#1E88E5"),
                        lineWidth(6f)
                    )
                )

                fitRouteToScreen()

            }, 100)
        }
    }

    private fun fitRouteToScreen() {

        if (currentRoutePoints.size < 2) return

        val bounds =
            LatLngBounds.Builder()
                .includes(currentRoutePoints)
                .build()

        mapplsMap?.animateCamera(
            CameraUpdateFactory.newLatLngBounds(
                bounds,
                120
            ),
            1200
        )
    }

    private fun showDestinationMarker(
        latLng: LatLng,
        title: String
    ) {

        mapplsMap?.addMarker(
            MarkerOptions()
                .position(latLng)
                .title(title)
                .snippet("Route destination")
        )

        mapplsMap?.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                latLng,
                15.0
            ),
            1000
        )
    }

    private fun showRouteStepsDialog() {

        if (routeSteps.isEmpty()) return

        val bottomSheetDialog =
            com.google.android.material.bottomsheet.BottomSheetDialog(this)

        val view =
            layoutInflater.inflate(
                R.layout.bottom_sheet_route_steps,
                null
            )

        val rvRouteSteps =
            view.findViewById<RecyclerView>(R.id.rvRouteSteps)

        rvRouteSteps.layoutManager =
            LinearLayoutManager(this)

        rvRouteSteps.adapter =
            RouteStepsAdapter(routeSteps)

        bottomSheetDialog.setContentView(view)
        bottomSheetDialog.show()
    }

    private fun getAddressFromLatLng(
        latLng: LatLng,
        onAddressReady: (String) -> Unit
    ) {
        val reverseGeoCode =
            MapplsReverseGeoCode.builder()
                .setLocation(latLng.latitude, latLng.longitude)
                .build()

        MapplsReverseGeoCodeManager
            .newInstance(reverseGeoCode)
            .call(object : OnResponseCallback<PlaceResponse> {

                override fun onSuccess(response: PlaceResponse?) {

                    val address =
                        response
                            ?.places
                            ?.firstOrNull()
                            ?.formattedAddress
                            ?: "Address unavailable"

                    onAddressReady(address)
                }

                override fun onError(
                    code: Int,
                    message: String?
                ) {
                    Log.e("GEOCODE", "$code : $message")
                    onAddressReady("Address unavailable")
                }
            })
    }

    private fun spawnDriver() {

        val current =
            mapplsMap?.locationComponent?.lastKnownLocation
                ?: return

        val driverLat =
            current.latitude + 0.003

        val driverLng =
            current.longitude + 0.003

        driverMarker?.remove()

        val icon =
            IconFactory.getInstance(this)
                .fromBitmap(
                    bitmapFromVector(R.drawable.ic_driver_car)
                )

        driverCarBitmap =
            bitmapFromVector(R.drawable.ic_driver_car)

        driverMarker =
            mapplsMap?.addMarker(
                MarkerOptions()
                    .position(
                        LatLng(
                            driverLat,
                            driverLng
                        )
                    )
                    .title("Driver")
                    .icon(icon)
            )
    }

    private fun bitmapFromVector(vectorResId: Int): Bitmap {

        val drawable = ContextCompat.getDrawable(this, vectorResId)!!

        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth,
            drawable.intrinsicHeight,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(bitmap)

        drawable.setBounds(
            0,
            0,
            canvas.width,
            canvas.height
        )

        drawable.draw(canvas)

        return bitmap
    }

    private fun getBearing(
        start: LatLng,
        end: LatLng
    ): Float {

        val startLat = Math.toRadians(start.latitude)
        val startLng = Math.toRadians(start.longitude)
        val endLat = Math.toRadians(end.latitude)
        val endLng = Math.toRadians(end.longitude)

        val dLng = endLng - startLng

        val y = Math.sin(dLng) * Math.cos(endLat)
        val x =
            Math.cos(startLat) * Math.sin(endLat) -
                    Math.sin(startLat) *
                    Math.cos(endLat) *
                    Math.cos(dLng)

        var bearing =
            Math.toDegrees(Math.atan2(y, x))

        bearing = (bearing + 360) % 360

        return bearing.toFloat()
    }

    private fun rotateBitmap(
        source: Bitmap,
        angle: Float
    ): Bitmap {

        val matrix = Matrix()
        matrix.postRotate(angle)

        return Bitmap.createBitmap(
            source,
            0,
            0,
            source.width,
            source.height,
            matrix,
            true
        )
    }

    @Deprecated("This method has been deprecated in favor of using the\n      {@link OnBackPressedDispatcher} via {@link #getOnBackPressedDispatcher()}.\n      The OnBackPressedDispatcher controls how back button events are dispatched\n      to one or more {@link OnBackPressedCallback} objects.")
    @SuppressLint("GestureBackNavigation")
    override fun onBackPressed() {
        if (doubleBackToExitPressedOnce) {
            super.onBackPressed()
            return
        }
        this.doubleBackToExitPressedOnce = true
        Toast.makeText(this, "Please click BACK again to exit", Toast.LENGTH_SHORT).show()

        Handler(Looper.getMainLooper()).postDelayed({
            doubleBackToExitPressedOnce = false
        }, 2000)
    }
}