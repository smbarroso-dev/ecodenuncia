package br.com.ecodenuncia.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import br.com.ecodenuncia.data.model.StatusEnvio
import kotlinx.coroutines.flow.Flow

@Dao
abstract class DenunciaDao {

    @Insert
    abstract suspend fun inserirDenuncia(denuncia: Denuncia): Long

    @Insert
    abstract suspend fun inserirFotos(fotos: List<Foto>)

    /** Grava a denúncia e suas fotos de uma só vez (tudo ou nada). */
    @Transaction
    open suspend fun inserirCompleta(denuncia: Denuncia, fotos: List<Foto>): Long {
        val id = inserirDenuncia(denuncia)
        inserirFotos(fotos.map { it.copy(denunciaId = id) })
        return id
    }

    @Transaction
    @Query("SELECT * FROM denuncias ORDER BY dataHora DESC")
    abstract fun observarTodas(): Flow<List<DenunciaComFotos>>

    @Transaction
    @Query("SELECT * FROM denuncias WHERE id = :id LIMIT 1")
    abstract suspend fun buscarCompleta(id: Long): DenunciaComFotos?

    @Query("UPDATE denuncias SET statusEnvio = :status WHERE id = :id")
    abstract suspend fun atualizarStatus(id: Long, status: StatusEnvio)

    @Query("UPDATE denuncias SET statusEnvio = :status, numeroCentral = :numero WHERE id = :id")
    abstract suspend fun marcarEnviada(id: Long, numero: Long?, status: StatusEnvio)

    @Query("SELECT id FROM denuncias WHERE statusEnvio != 'ENVIADA'")
    abstract suspend fun idsNaoEnviados(): List<Long>

    @Query("SELECT COUNT(*) FROM denuncias")
    abstract fun contarTodas(): Flow<Int>

    @Query("SELECT COUNT(*) FROM denuncias WHERE statusEnvio != 'ENVIADA'")
    abstract fun contarNaoEnviadas(): Flow<Int>

    @Query("DELETE FROM denuncias")
    abstract suspend fun apagarTodas()
}
