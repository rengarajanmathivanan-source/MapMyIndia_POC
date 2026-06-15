package com.swaas.mapmyindia_poc

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.mappls.sdk.direction.ui.DirectionFragment
import com.mappls.sdk.direction.ui.model.DirectionOptions
import com.mappls.sdk.direction.ui.model.DirectionPoint
import com.mappls.sdk.geojson.Point

class DirectionActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_direction)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        loadDirectionFragment()
    }
    private fun loadDirectionFragment() {

        val originLat = intent.getDoubleExtra("origin_lat", 0.0)
        val originLng = intent.getDoubleExtra("origin_lng", 0.0)
        val destLat = intent.getDoubleExtra("dest_lat", 0.0)
        val destLng = intent.getDoubleExtra("dest_lng", 0.0)
        val destName = intent.getStringExtra("dest_name") ?: "Destination"

        val originPoint =
            DirectionPoint.setDirection(
                Point.fromLngLat(originLng, originLat),
                "Current Location",
                "Current Location"
            )

        val destinationPoint =
            DirectionPoint.setDirection(
                Point.fromLngLat(destLng, destLat),
                destName,
                destName
            )

        val directionOptions =
            DirectionOptions.builder()
                .origin(originPoint)
                .destination(destinationPoint)
                .showStartNavigation(true)
                .build()

        val directionFragment =
            DirectionFragment.newInstance(directionOptions)

        supportFragmentManager
            .beginTransaction()
            .replace(R.id.container, directionFragment)
            .commit()
    }
}