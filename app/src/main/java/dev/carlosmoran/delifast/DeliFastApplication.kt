package dev.carlosmoran.delifast

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Clase Application: lo primero que crea Android al abrir la app.
 * @HiltAndroidApp arranca Hilt (la inyección de dependencias) para toda la app.
 * Está registrada en AndroidManifest.xml con android:name=".DeliFastApplication".
 */
@HiltAndroidApp
class DeliFastApplication : Application()
