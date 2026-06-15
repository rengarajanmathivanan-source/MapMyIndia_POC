package com.swaas.mapmyindia_poc

import android.app.Application
import com.mappls.sdk.maps.Mappls
//import com.mappls.sdk.services.account.MapplsAccountManager

class MapMyIndiaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
//        MapplsAccountManager.getInstance().restAPIKey = "4daebb88e0110a61102ba0fe29dc8365"
//        MapplsAccountManager.getInstance().mapSDKKey = "4daebb88e0110a61102ba0fe29dc8365"
//        MapplsAccountManager.getInstance().atlasClientId = "96dHZVzsAutGncb9LV-4r5gwcDdqhMjg0pUGIMTZ2lZ_SKtjAZpTwLquHFCDfTiia43A5yML9vPrEpMQ5YVl9w=="
//        MapplsAccountManager.getInstance().atlasClientSecret = "lrFxI-iSEg-Hdj0Gtla_dbgxgFvwDpxjbRQ4t50iDYKRBKmUB_OG1kMAHDx-P11hWmo5pkmnw6PEFdE46SUpcWym-jLE0WDF"
        Mappls.getInstance(applicationContext)
    }
}
