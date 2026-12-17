package com.felipeserver.nous_readitlater.network

import okhttp3.Dns
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.Locale

/** Rejects private, special-use and non-global destinations before an outbound fetch. */
internal object PublicNetworkAddressPolicy {
    fun isPublic(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
            address.isSiteLocalAddress || address.isMulticastAddress) return false
        val bytes = address.address.map { it.toInt() and 255 }
        return when (address) {
            is Inet4Address -> {
                val a = bytes[0]
                val b = bytes[1]
                a in 1..223 && a != 127 && a != 10 &&
                    !(a == 169 && b == 254) &&
                    !(a == 192 && (b == 168 || (b == 0 && bytes[2] in listOf(0, 2)) ||
                        (b == 88 && bytes[2] == 99))) &&
                    !(a == 172 && b in 16..31) && !(a == 100 && b in 64..127) &&
                    !(a == 198 && b in 18..19) &&
                    !(a == 198 && b == 51 && bytes[2] == 100) &&
                    !(a == 203 && b == 0 && bytes[2] == 113)
            }
            // Global unicast only; reject transition, unique-local and documentation ranges.
            is Inet6Address -> bytes[0] in 0x20..0x3f &&
                !(bytes[0] == 0x20 && bytes[1] == 2) &&
                !(bytes[0] == 0x20 && bytes[1] == 1 &&
                    ((bytes[2] == 0 && bytes[3] == 0) ||
                        (bytes[2] == 0x0d && bytes[3] == 0xb8)))
            else -> false
        }
    }
}

/**
 * OkHttp connects to the exact addresses returned here, so DNS is checked and
 * pinned for every new host/redirect rather than checked separately from connect.
 */
internal class PublicNetworkDns(private val upstream: Dns = Dns.SYSTEM) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val normalized = hostname.trimEnd('.').lowercase(Locale.ROOT)
        if (normalized == "localhost" || listOf(".localhost", ".local", ".internal", ".test", ".invalid", ".example")
                .any { suffix -> normalized.endsWith(suffix) }) {
            throw UnknownHostException("Non-public destination")
        }
        val addresses = upstream.lookup(hostname)
        if (addresses.isEmpty() || addresses.any { !PublicNetworkAddressPolicy.isPublic(it) }) {
            throw UnknownHostException("Non-public destination")
        }
        return addresses
    }
}
