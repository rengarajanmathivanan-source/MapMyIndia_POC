package com.swaas.mapmyindia_poc

data class RouteStepModel(
    val instruction: String,
    val roadName: String,
    val distance: String,
    val duration: String
)