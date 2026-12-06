package ru.navigator.android

/** Uses the deterministic Compose map surface in instrumented UI-flow tests. */
class TestMainActivity : MainActivity() {
    override val useNativeMapRenderer: Boolean = false
}
