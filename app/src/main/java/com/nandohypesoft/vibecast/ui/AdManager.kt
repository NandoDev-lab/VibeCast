package com.nandohypesoft.vibecast.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object AdManager {
    private var interstitialAd: InterstitialAd? = null
    var isAdReady by mutableStateOf(false)
        private set

    private const val TAG = "AdManager"
    private var isLoading = false
    
    // Novos IDs Reais do VibeCast (Teste de Lances a cada 30 dias)
    private const val INTERSTITIAL_ID_1 = "ca-app-pub-7917358217182228/2413898854"
    private const val INTERSTITIAL_ID_2 = "ca-app-pub-7917358217182228/3156134883"
    const val BANNER_ID = "ca-app-pub-7917358217182228/3386921059"

    private const val PREF_NAME = "vibecast_ad_prefs"
    private const val KEY_CYCLE_START_TIME = "interstitial_cycle_start_time"
    private const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L

    private fun getActiveInterstitialId(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        var startTime = prefs.getLong(KEY_CYCLE_START_TIME, 0L)

        val currentTime = System.currentTimeMillis()
        if (startTime == 0L) {
            startTime = currentTime
            prefs.edit().putLong(KEY_CYCLE_START_TIME, startTime).apply()
            Log.d(TAG, "Initialized 30-day interstitial cycle start time: $startTime")
        }

        val elapsedMillis = currentTime - startTime
        val cycleIndex = (elapsedMillis / THIRTY_DAYS_MILLIS).toInt()
        val useFirst = (cycleIndex % 2 == 0)

        val activeId = if (useFirst) INTERSTITIAL_ID_1 else INTERSTITIAL_ID_2
        Log.d(TAG, "30-day cycle index: $cycleIndex, Using Interstitial ID: ${if (useFirst) "1 (2413898854)" else "2 (3156134883)"}")
        return activeId
    }

    fun loadInterstitial(context: Context) {
        if (isLoading || (interstitialAd != null)) {
            if (interstitialAd != null) isAdReady = true
            return
        }
        
        val currentInterstitialId = getActiveInterstitialId(context)

        Log.d(TAG, "Loading interstitial ad from ID: $currentInterstitialId")
        isLoading = true
        isAdReady = false
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(context, currentInterstitialId, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                Log.d(TAG, "Ad failed to load: ${adError.message}")
                interstitialAd = null
                isAdReady = false
                isLoading = false
            }

            override fun onAdLoaded(ad: InterstitialAd) {
                Log.d(TAG, "Ad was loaded successfully.")
                interstitialAd = ad
                isAdReady = true
                isLoading = false
            }
        })
    }

    fun showInterstitial(activity: Activity, onAdDismissed: () -> Unit) {
        if (interstitialAd != null) {
            interstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Ad was dismissed.")
                    interstitialAd = null
                    isAdReady = false
                    loadInterstitial(activity)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.d(TAG, "Ad failed to show: ${adError.message}")
                    interstitialAd = null
                    isAdReady = false
                    loadInterstitial(activity)
                    onAdDismissed()
                }
            }
            interstitialAd?.show(activity)
        } else {
            Log.d(TAG, "The interstitial ad wasn't ready yet.")
            isAdReady = false
            loadInterstitial(activity)
            onAdDismissed()
        }
    }
}
