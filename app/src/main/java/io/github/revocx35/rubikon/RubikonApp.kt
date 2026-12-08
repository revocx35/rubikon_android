package io.github.revocx35.rubikon

import android.app.Application
import io.github.revocx35.rubikon.data.AppGraph

class RubikonApp : Application() {
    val graph: AppGraph by lazy { AppGraph(this) }
}
