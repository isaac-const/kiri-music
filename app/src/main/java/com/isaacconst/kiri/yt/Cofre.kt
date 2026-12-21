package com.isaacconst.kiri.yt

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cifra textos sensíveis (o cookie da conta do Google) com uma chave AES guardada no
 * Android Keystore. A chave nunca sai do aparelho, então uma cópia dos arquivos do app
 * não serve para entrar na conta em outro lugar.
 */
object Cofre {
    private const val APELIDO = "kiri_sessao_yt"
    private const val TAG_BITS = 128

    private fun chave(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(APELIDO, null) as? SecretKey)?.let { return it }
        val gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gerador.init(
            KeyGenParameterSpec.Builder(APELIDO, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gerador.generateKey()
    }

    fun cifrar(texto: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, chave()) }
        val dados = c.iv + c.doFinal(texto.toByteArray())
        return Base64.encodeToString(dados, Base64.NO_WRAP)
    }

    /** Devolve null se o texto não puder ser aberto (por exemplo, a chave foi apagada). */
    fun decifrar(cifrado: String): String? = runCatching {
        val dados = Base64.decode(cifrado, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(TAG_BITS, dados, 0, 12))
        String(c.doFinal(dados, 12, dados.size - 12))
    }.getOrNull()
}
