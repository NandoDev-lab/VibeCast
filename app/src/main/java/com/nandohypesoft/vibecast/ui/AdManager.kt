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
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdManager {
    private var interstitialAd: InterstitialAd? = null
    var isAdReady by mutableStateOf(false)
        private set

    // Rewarded Ad states
    private var rewardedAd: RewardedAd? = null
    var isRewardedReady by mutableStateOf(false)
        private set

    private const val TAG = "AdManager"
    private var isLoading = false
    private var isRewardedLoading = false

    // IDs de Teste do Google para Intersticial e Banner (100% preenchimento para testes)
    private const val INTERSTITIAL_ID_1 = "ca-app-pub-3940256099942544/1033173712"
    private const val INTERSTITIAL_ID_2 = "ca-app-pub-3940256099942544/1033173712"
    const val BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    // ID de Recompensado (Test ID do Google, pode ser substituído por ID de produção)
    const val REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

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
        return activeId
    }

    fun loadInterstitial(context: Context) {
        if (isLoading || (interstitialAd != null)) {
            if (interstitialAd != null) isAdReady = true
            return
        }
        
        val currentInterstitialId = getActiveInterstitialId(context)
        isLoading = true
        isAdReady = false
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(context, currentInterstitialId, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                interstitialAd = null
                isAdReady = false
                isLoading = false
            }

            override fun onAdLoaded(ad: InterstitialAd) {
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
                    interstitialAd = null
                    isAdReady = false
                    loadInterstitial(activity)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    interstitialAd = null
                    isAdReady = false
                    loadInterstitial(activity)
                    onAdDismissed()
                }
            }
            interstitialAd?.show(activity)
        } else {
            isAdReady = false
            loadInterstitial(activity)
            onAdDismissed()
        }
    }

    // --- REWARDED ADS ---
    fun loadRewarded(context: Context) {
        if (isRewardedLoading || (rewardedAd != null)) {
            if (rewardedAd != null) isRewardedReady = true
            return
        }

        isRewardedLoading = true
        isRewardedReady = false
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(context, REWARDED_ID, adRequest, object : RewardedAdLoadCallback() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                rewardedAd = null
                isRewardedReady = false
                isRewardedLoading = false
                Log.d(TAG, "Rewarded ad failed to load: ${adError.message}")
            }

            override fun onAdLoaded(ad: RewardedAd) {
                rewardedAd = ad
                isRewardedReady = true
                isRewardedLoading = false
                Log.d(TAG, "Rewarded ad loaded successfully.")
            }
        })
    }

    fun showRewarded(activity: Activity, onUserEarnedReward: () -> Unit, onAdDismissed: () -> Unit) {
        if (rewardedAd != null) {
            rewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    isRewardedReady = false
                    loadRewarded(activity)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    rewardedAd = null
                    isRewardedReady = false
                    loadRewarded(activity)
                    onAdDismissed()
                }
            }
            rewardedAd?.show(activity) { rewardItem ->
                Log.d(TAG, "User earned reward: ${rewardItem.amount} ${rewardItem.type}")
                onUserEarnedReward()
            }
        } else {
            isRewardedReady = false
            loadRewarded(activity)
            onAdDismissed()
        }
    }
}
