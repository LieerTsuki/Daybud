package com.example.lifemanager

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.lifemanager.data.growth.*
import com.example.lifemanager.domain.growth.*
import com.example.lifemanager.domain.maintenance.*
import com.example.lifemanager.notification.GrowthAlarms
import com.example.lifemanager.ui.growth.GrowthViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Bind the editor to one verified generation. Never replay an old write after restore. */
class GrowthOwner(application: Application) : AndroidViewModel(application) {
    private val app = application as LifeManagerApp
    private val db = app.database
    private val gate = app.maintenance
    private val writes = Mutex()
    private val data = MutableStateFlow<Pair<Long, GrowthViewModel>?>(null)
    val current = data.asStateFlow()
    val pending = MutableStateFlow(0)
    val failure = MutableStateFlow(false)
    val importRequired get() = app.getSharedPreferences("daybud_growth_tools", 0).contains("snapshot")

    init {
        viewModelScope.launch {
            db.maintenanceDao().observeGeneration().filterNotNull().distinctUntilChanged().collectLatest { generation ->
                data.value = null
                val token = DataGeneration(generation)
                val start = try {
                    gate.state.first { it == MaintenanceState.IDLE }
                    gate.run(token) { withContext(Dispatchers.IO) {
                        val prefs = app.getSharedPreferences("daybud_growth_tools", 0)
                        val old = prefs.getString("snapshot", null)
                        if (old != null) {
                            db.withTransaction {
                                if (db.growthDao().read() == null) GrowthStorage.write(db, GrowthJson.decode(old))
                            }
                            prefs.edit().remove("snapshot").commit()
                        }
                        GrowthStorage.read(db)
                    } }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { failure.value = true; return@collectLatest }
                failure.value = false
                val store = object : GrowthStore {
                    override fun load() = start
                    override fun save(snapshot: GrowthSnapshot) {
                        pending.value++
                        viewModelScope.launch {
                            try {
                                writes.withLock {
                                    gate.run(token) { withContext(Dispatchers.IO) {
                                        GrowthStorage.write(db, snapshot)
                                    } }
                                    GrowthAlarms.refresh(app)
                                }
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) {
                                if (data.value?.first == generation) {
                                    failure.value = true
                                    data.value?.second?.writeFailed()
                                }
                            } finally { pending.value-- }
                        }
                    }
                }
                val model = GrowthViewModel(store)
                data.value = generation to model
                GrowthAlarms.refresh(app)
                combine(db.planDao().observeAll(), model.uiState.map { it.snapshot.goals }.distinctUntilChanged(), gate.state) { plans, _, phase ->
                    if (phase == MaintenanceState.IDLE) plans.associate { it.entity.id to it.entity.isCompleted } else null
                }.filterNotNull().collect { plans ->
                    if (gate.isCurrent(token)) model.syncPlans(generation, plans)
                }
            }
        }
    }
}
