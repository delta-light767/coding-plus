package com.codingplus.app.ide

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

object PythonRunner {
    @Volatile private var started = false

    @Synchronized
    fun initialize(context: Context) {
        if (!started) {
            if (!Python.isStarted()) Python.start(AndroidPlatform(context.applicationContext))
            started = true
        }
    }

    fun run(source: String): String {
        check(started) { "Python runtime has not been initialized." }
        val module = Python.getInstance().getModule("runner")
        return module.callAttr("run_code", source).toString()
    }
}
