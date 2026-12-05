package com.afaneca.myfin.budgets

import com.afaneca.myfin.testing.captureFlowEffects
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.TestScope

typealias MainDispatcherRule = com.afaneca.myfin.testing.MainDispatcherRule

fun <T> TestScope.captureEffects(flow: Flow<T>): MutableList<T> =
    captureFlowEffects(flow)
