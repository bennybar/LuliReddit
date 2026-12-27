package com.bennybar.luli_for_reddit.core

import android.app.KeyguardManager
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.bennybar.luli_for_reddit.app

/**
 * Settings › App lock: Ilay asks for the phone's fingerprint, face or PIN when it starts and
 * when it comes back after a minute away (a link opened in the browser and back doesn't ask).
 * [com.bennybar.luli_for_reddit.LockActivity] does the asking.
 */
object AppLock {
    const val AWAY_MS = 60_000L

    private var unlocked = false
    private var leftAt: Long? = null

    /** Whether being away since [leftAt] is long enough to lock again. */
    fun expired(leftAt: Long?, now: Long): Boolean = leftAt != null && now - leftAt >= AWAY_MS

    fun start() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            // After the activity's own onStart, which asks [locked] itself.
            override fun onStart(owner: LifecycleOwner) {
                relockIfAway()
                leftAt = null
            }

            override fun onStop(owner: LifecycleOwner) {
                leftAt = SystemClock.elapsedRealtime()
            }
        })
    }

    private fun relockIfAway() {
        if (expired(leftAt, SystemClock.elapsedRealtime())) unlocked = false
    }

    /** A phone without a screen lock has nothing to ask for: Ilay stays open. */
    val available: Boolean get() = app.context.getSystemService(KeyguardManager::class.java).isDeviceSecure

    val locked: Boolean
        get() {
            relockIfAway()
            return app.settings.value.appLock && !unlocked && available
        }

    /** Unlocked, or just turned on by someone who unlocked for it. */
    fun unlock() {
        unlocked = true
    }
}
