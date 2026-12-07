package co.edu.unal.dadm.mova.testutil

import co.edu.unal.dadm.mova.domain.model.ActivityLog
import co.edu.unal.dadm.mova.domain.model.ActivityType
import co.edu.unal.dadm.mova.domain.repository.ActivityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeActivityRepository(logs: List<ActivityLog> = emptyList()) : ActivityRepository {
    val logs = MutableStateFlow(logs)
    override fun observeAll(): Flow<List<ActivityLog>> = logs
    override fun observe(id: String): Flow<ActivityLog?> = logs.map { all -> all.firstOrNull { it.id == id } }
    override fun observeHoursByType(): Flow<Map<ActivityType, Double>> =
        logs.map { all -> all.groupBy { it.type }.mapValues { (_, l) -> l.sumOf { it.hours } } }
    override suspend fun save(log: ActivityLog) { logs.value = logs.value + log }
}
