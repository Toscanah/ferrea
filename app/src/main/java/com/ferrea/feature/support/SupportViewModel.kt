package com.ferrea.feature.support

import android.app.Activity
import androidx.lifecycle.ViewModel
import com.ferrea.data.billing.BillingManager
import com.ferrea.data.billing.TipOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SupportViewModel @Inject constructor(
    private val billingManager: BillingManager
) : ViewModel() {
    val isSupporter: StateFlow<Boolean> = billingManager.isSupporter
    val ownedTipIds: StateFlow<Set<String>> = billingManager.ownedTipIds
    val availableTips: StateFlow<List<TipOption>> = billingManager.availableTips
    val tipsUnavailable: StateFlow<Boolean> = billingManager.tipsUnavailable

    fun buyTip(activity: Activity, tipId: String) {
        billingManager.launchBillingFlow(activity, tipId)
    }
}
