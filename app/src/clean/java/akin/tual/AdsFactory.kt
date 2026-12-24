package akin.tual

import akin.tual.ads.AdProvider
import akin.tual.ads.NoAds
import android.app.Application

@Suppress("UNUSED_PARAMETER")
fun createAds(app: Application): AdProvider = NoAds
