package com.example.planoobra.firebase

import androidx.compose.runtime.mutableStateListOf
import com.example.planoobra.models.Participante

// Só os nomes de exemplo: a equipe é gravada no banco (ver DemoObras)
object ParticipanteRepository {
    val participantes = mutableStateListOf(
        Participante("João", "Mestre de Obras"),
        Participante("Eng. Carlos Mendes", "Engenheiro"),
        Participante("João Batista", "Pedreiro"),
        Participante("Ricardo Santos", "Armador"),
        Participante("Marcos Lima", "Serralheiro"),
        Participante("Pedro Alves", "Servente")
    )
}
