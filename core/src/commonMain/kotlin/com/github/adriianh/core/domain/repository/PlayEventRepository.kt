package com.github.adriianh.core.domain.repository

import com.github.adriianh.core.domain.model.OpenPlayEvent
import com.github.adriianh.core.domain.model.PlayEvent

interface PlayEventRepository {
    suspend fun upsertOpenEvent(event: OpenPlayEvent)

    suspend fun getOpenEvent(): OpenPlayEvent?

    suspend fun deleteOpenEvent()

    suspend fun finalizeEvent(event: PlayEvent)

    suspend fun clearAllHistory()
}
