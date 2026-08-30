package com.hendri.callblocker.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import com.hendri.callblocker.CallBlockerApp
import com.hendri.callblocker.domain.BlockDecider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The heart of the app. Once this app holds the "call screening" role, Android binds to
 * this service and calls [onScreenCall] for every incoming call *before it rings*. We then
 * decide whether to silently reject it.
 *
 * This is the officially supported, reflection-free way to block calls on API 24+ and it
 * works identically on both SIM slots.
 */
class CallBlockingService : CallScreeningService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val decider = BlockDecider()

    override fun onScreenCall(callDetails: Call.Details) {
        // We only care about incoming calls; let everything else through untouched.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            callDetails.callDirection != Call.Details.DIRECTION_INCOMING
        ) {
            respondAllow(callDetails)
            return
        }

        val app = application as CallBlockerApp
        val incoming = callDetails.handle?.schemeSpecificPart
        val simLabel = callDetails.accountHandle?.id.orEmpty()

        scope.launch {
            try {
                val settings = app.settings.current()
                if (!settings.blockingEnabled) {
                    respondAllow(callDetails)
                    return@launch
                }

                val rules = app.repository.activeRules()
                val decision = decider.decide(incoming, rules, settings.blockUnknown)

                if (decision.blocked) {
                    respondBlock(callDetails)
                    app.repository.logBlockedCall(
                        number = incoming.orEmpty(),
                        reason = decision.reason,
                        simLabel = simLabel,
                    )
                    if (settings.showNotifications) {
                        app.notifier.notifyBlocked(incoming.orEmpty(), decision.reason)
                    }
                } else {
                    respondAllow(callDetails)
                }
            } catch (t: Throwable) {
                // Never let an exception swallow the call: if anything goes wrong, let it ring.
                Log.e(TAG, "Screening failed, allowing call", t)
                respondAllow(callDetails)
            }
        }
    }

    private fun respondBlock(callDetails: Call.Details) {
        val response = CallResponse.Builder()
            .setDisallowCall(true)      // do not let the call through
            .setRejectCall(true)        // actively reject (caller hears busy/hang-up)
            .setSkipCallLog(false)      // keep a trace in the system call log
            .setSkipNotification(true)  // suppress the OS "missed call" notification
            .build()
        respondToCall(callDetails, response)
    }

    private fun respondAllow(callDetails: Call.Details) {
        respondToCall(callDetails, CallResponse.Builder().build())
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
    }

    companion object {
        private const val TAG = "CallBlockingService"
    }
}
