package br.com.ecodenuncia.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.Gravidade
import br.com.ecodenuncia.data.model.StatusEnvio

/** Denúncia guardada no aparelho até ser enviada à central de dados. */
@Entity(tableName = "denuncias", indices = [Index(value = ["uid"], unique = true)])
data class Denuncia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Identificador único (UUID) usado pela central para não duplicar a denúncia. */
    val uid: String,
    /** Número dado pela central (aparece na planilha e no e-mail). */
    val numeroCentral: Long? = null,
    val deviceId: String,
    // ---- quem denunciou (dados de referência, LGPD)
    val denuncianteNome: String,
    val denuncianteTelefone: String,
    val denuncianteEmail: String,
    val denuncianteCidade: String,
    val denuncianteBairro: String,
    // ---- onde e quando
    val dataHora: Long,
    /** Posição usada no mapa (a foto com melhor precisão de GPS). */
    val latitude: Double,
    val longitude: Double,
    val enderecoRua: String,
    val enderecoBairro: String,
    val enderecoCidade: String,
    val enderecoUf: String,
    // ---- classificação
    val danos: List<DanoAmbiental>,
    val outroDano: String,
    val gravidade: Gravidade,
    val descricao: String,
    val statusEnvio: StatusEnvio = StatusEnvio.PENDENTE,
)

@Entity(
    tableName = "fotos",
    foreignKeys = [
        ForeignKey(
            entity = Denuncia::class,
            parentColumns = ["id"],
            childColumns = ["denunciaId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("denunciaId")],
)
data class Foto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val denunciaId: Long,
    /** Caminho do arquivo PNG no armazenamento interno do app. */
    val caminho: String,
    val latitude: Double,
    val longitude: Double,
    val precisaoMetros: Float,
    val dataHora: Long,
    /** Endereço aproximado (rua, bairro, cidade) no momento da foto. */
    val endereco: String,
)

data class DenunciaComFotos(
    @Embedded val denuncia: Denuncia,
    @Relation(parentColumn = "id", entityColumn = "denunciaId")
    val fotos: List<Foto>,
)

/** Fotos na ordem em que foram tiradas. */
fun DenunciaComFotos.fotosOrdenadas(): List<Foto> = fotos.sortedBy { it.id }
