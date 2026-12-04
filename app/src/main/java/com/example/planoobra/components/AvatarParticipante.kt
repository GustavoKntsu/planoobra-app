package com.example.planoobra.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.example.planoobra.ui.theme.AzulObra

/** Foto redonda do participante. As iniciais ficam por baixo e aparecem se não houver foto ou se ela não abrir. */
@Composable
fun AvatarParticipante(nome: String, foto: Any?, tamanho: Dp, modifier: Modifier = Modifier) {
    val partes = nome.trim().split(" ").filter { it.isNotEmpty() }
    val iniciais = listOfNotNull(partes.firstOrNull(), partes.drop(1).lastOrNull())
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

    Box(
        modifier = modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(AzulObra.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = iniciais, fontWeight = FontWeight.Bold, color = AzulObra)
        if (foto != null) {
            AsyncImage(
                model = foto,
                contentDescription = "Foto de $nome",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
