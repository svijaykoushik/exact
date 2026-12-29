package io.github.svijaykoushik.exact.shell

import io.github.svijaykoushik.exact.calccore.session.SessionMode

/** The four modes of the navigation drawer: the three of the calculator session and the unit converter. */
internal enum class AppMode {
    Standard,
    Scientific,
    Programmer,
    Converter,
    ;

    /** The session mode behind this one; null for the converter, which is not part of the session. */
    val session: SessionMode?
        get() = when (this) {
            Standard -> SessionMode.Standard
            Scientific -> SessionMode.Scientific
            Programmer -> SessionMode.Programmer
            Converter -> null
        }

    companion object {
        fun of(mode: SessionMode): AppMode = when (mode) {
            SessionMode.Standard -> Standard
            SessionMode.Scientific -> Scientific
            SessionMode.Programmer -> Programmer
        }
    }
}
