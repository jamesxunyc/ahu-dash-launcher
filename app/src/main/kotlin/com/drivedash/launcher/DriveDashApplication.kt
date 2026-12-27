package com.drivedash.launcher

import android.app.Application

class DriveDashApplication : Application() {
  lateinit var container: DriveDashContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = DriveDashContainer(this)
  }
}
