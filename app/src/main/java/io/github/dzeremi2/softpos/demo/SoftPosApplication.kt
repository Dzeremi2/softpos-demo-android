package io.github.dzeremi2.softpos.demo

import android.app.Application
import io.github.dzeremi2.softpos.demo.payment.TerminalSession

class SoftPosApplication : Application() {
    val session: TerminalSession by lazy { TerminalSession() }
}
