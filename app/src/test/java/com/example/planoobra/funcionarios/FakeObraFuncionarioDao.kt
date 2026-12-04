package com.example.planoobra.funcionarios

import com.example.planoobra.data.local.dao.ObraFuncionarioDao
import com.example.planoobra.data.local.entity.ObraFuncionarioEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeObraFuncionarioDao : ObraFuncionarioDao {
    private val store = MutableStateFlow<Set<ObraFuncionarioEntity>>(emptySet())

    override fun observarTodos(): Flow<List<ObraFuncionarioEntity>> = store.map { it.toList() }

    override suspend fun listarTodos(): List<ObraFuncionarioEntity> = store.value.toList()

    override suspend fun inserir(vinculo: ObraFuncionarioEntity) {
        store.value = store.value + vinculo
    }

    override suspend fun excluir(obraId: String, funcionarioId: String) {
        store.value = store.value - ObraFuncionarioEntity(obraId, funcionarioId)
    }
}
