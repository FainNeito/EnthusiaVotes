package net.badgersmc.votes.infrastructure.namemc

import net.badgersmc.votes.infrastructure.persistence.DatabaseFactory
import net.badgersmc.votes.infrastructure.persistence.NameMcAddressSecretTable
import org.jetbrains.exposed.sql.insertIgnore
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.net.InetAddress
import java.security.SecureRandom
import java.util.HexFormat
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class NameMcAddressKey(factory: DatabaseFactory) {
    private val hex = HexFormat.of()
    private val key by lazy {
        val secret = transaction(factory.database) {
            NameMcAddressSecretTable.insertIgnore {
                it[id] = 1
                it[NameMcAddressSecretTable.secret] = hex.formatHex(SecureRandom().generateSeed(32))
            }
            NameMcAddressSecretTable.selectAll().single()[NameMcAddressSecretTable.secret]
        }
        SecretKeySpec(hex.parseHex(secret), "HmacSHA256")
    }

    fun forAddress(address: InetAddress): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        return hex.formatHex(mac.doFinal(address.address))
    }
}
